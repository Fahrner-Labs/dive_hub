#!/usr/bin/env node
// The Android lane of `pnpm check` (ADR 0073): the committed API models must match the OpenAPI document, then the
// shared JVM tests, the debug APK build and the Compose screenshot tests. CI installs a JDK and the Android SDK; a
// laptop needs both too. `--review` runs no build: it collects the committed Roborazzi goldens for the design
// critique gate (FAH-359, docs/development.md).
import { spawnSync } from 'node:child_process';
import { copyFileSync, existsSync, mkdirSync, readdirSync, readFileSync, rmSync } from 'node:fs';
import { dirname, join, posix, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { baselineGrowth, baselineRef, fileAtRef, renamesSince } from './check-lib.mjs';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const APP = join(ROOT, 'apps/android');
const GOLDENS = 'apps/android/app/src/test/screenshots';
const REVIEW_OUTPUT = 'apps/android/review-output';

export const GATE_REGISTRY = 'apps/android/gate/kit-registry.json';
export const GATE_BASELINE = 'apps/android/gate/baseline.json';

export function readKitRegistry(root = ROOT) {
  return JSON.parse(readFileSync(join(root, GATE_REGISTRY), 'utf8'));
}

const escapeRegExp = (text) => text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

/** The lines of `lines` where `regex` occurs (one entry per occurrence). */
function hitLines(lines, regex) {
  const hits = [];
  lines.forEach((line, index) => {
    regex.lastIndex = 0;
    let match;
    while ((match = regex.exec(line)) !== null) {
      hits.push(index + 1);
      if (match[0].length === 0) regex.lastIndex += 1;
    }
  });
  return hits;
}

/**
 * The lines of one file that violate a registry rule: literal patterns match the source text; a forbidden Material
 * import matches its import line (and the calls that use it, aliased or fully qualified), never a kit component of the
 * same name. A forbidden import without a call still counts once, on the import line.
 */
function ruleHits(lines, rule) {
  if (rule.match) return hitLines(lines, new RegExp(rule.match, 'g'));
  const name = rule.import.split('.').pop();
  const pkg = rule.import.slice(0, rule.import.length - name.length - 1);
  const imported = new RegExp(`^\\s*import\\s+(?:${escapeRegExp(rule.import)}(?:\\s+as\\s+(\\w+))?|${escapeRegExp(pkg)}\\.\\*)\\s*$`);
  let local = null;
  let importLine = null;
  for (const [index, line] of lines.entries()) {
    const match = imported.exec(line);
    if (match && local === null) {
      local = match[1] ?? name;
      importLine = index + 1;
    }
  }
  const names = [...new Set([local, rule.import].filter(Boolean))].map(escapeRegExp).join('|');
  const uses = hitLines(lines, new RegExp(`(?<![\\w.])(?:${names})\\s*\\(`, 'g'));
  if (local === null) return uses;
  return uses.length > 0 ? uses : [importLine];
}

export function scanKitGate({ root = ROOT, registry = readKitRegistry(root) } = {}) {
  const dir = join(root, registry.root);
  const files = existsSync(dir)
    ? readdirSync(dir, { recursive: true, encoding: 'utf8' }).map((path) => path.replace(/\\/g, '/')).filter((path) => path.endsWith('.kt')).sort()
    : [];
  const counts = {};
  const violations = [];
  for (const file of files) {
    const excluded = (registry.exclude ?? []).some((entry) => (entry.endsWith('/') ? file.startsWith(entry) : file === entry));
    if (excluded) continue;
    const lines = readFileSync(join(dir, file), 'utf8').split(/\r?\n/);
    const path = posix.join(registry.root, file);
    for (const rule of registry.rules) {
      if ((rule.allow ?? []).includes(file)) continue;
      const hits = ruleHits(lines, rule);
      if (hits.length === 0) continue;
      counts[path] ??= {};
      counts[path][rule.id] = hits.length;
      for (const line of hits) violations.push({ path, line, rule });
    }
  }
  return { counts, violations };
}

/** The kit gate's problems as text (empty when none): new violations, stale baseline entries and a grown baseline. */
export function gateProblems({ root = ROOT, registry = readKitRegistry(root), baselineText = '{}', beforeText = null, renames = new Map() } = {}) {
  const { counts, violations } = scanKitGate({ root, registry });
  const baseline = JSON.parse(baselineText);
  const grouped = new Map();
  for (const { path, line, rule } of violations) {
    const key = `${path}\0${rule.id}`;
    if (!grouped.has(key)) grouped.set(key, { path, rule, lines: [] });
    grouped.get(key).lines.push(line);
  }
  const problems = [];
  const fresh = [];
  for (const { path, rule, lines } of grouped.values()) {
    const allowed = baseline[path]?.[rule.id]?.count ?? 0;
    if (lines.length > allowed) {
      fresh.push(`${path}: ${rule.id} (${lines.length}, baseline allows ${allowed}); use ${rule.kit}: line(s) ${lines.join(', ')}`);
    }
  }
  if (fresh.length > 0) {
    problems.push(`Android kit gate: new violations of raw Material components or literals (${GATE_REGISTRY}):\n${fresh.map((line) => `  ${line}`).join('\n')}`);
  }
  const stale = [];
  for (const [path, rules] of Object.entries(baseline)) {
    for (const [id, entry] of Object.entries(rules)) {
      const now = counts[path]?.[id] ?? 0;
      if (now < entry.count) stale.push(`${path} (${id}): ${entry.count} → ${now}`);
    }
  }
  if (stale.length > 0) {
    problems.push(`Android kit gate: ${GATE_BASELINE} has stale entries; lower it to the current counts (it may only shrink):\n${stale.map((line) => `  ${line}`).join('\n')}`);
  }
  problems.push(...baselineGrowth([[GATE_BASELINE, beforeText, baselineText]], renames));
  return problems.join('\n\n');
}

export function checkKitGate({ root = ROOT, ref, renames } = {}) {
  let registry;
  try {
    registry = readKitRegistry(root);
  } catch (error) {
    return `Android kit gate: cannot read ${GATE_REGISTRY}: ${error.message}`;
  }
  const file = join(root, GATE_BASELINE);
  if (!existsSync(file)) return `Android kit gate: missing baseline ${GATE_BASELINE}`;
  const baselineText = readFileSync(file, 'utf8');
  const base = ref ?? baselineRef(root);
  try {
    return gateProblems({ root, registry, baselineText, beforeText: fileAtRef(root, GATE_BASELINE, base), renames: renames ?? renamesSince(root, base) });
  } catch (error) {
    return `Android kit gate: ${error.message}`;
  }
}

/**
 * The screenshots for the design critique gate: the committed goldens, which a green `verifyRoborazziDebug` proves
 * equal to the current UI for the states the screenshot tests capture — so the critique never re-records them.
 * Copies the PNGs whose name contains `filter` (all without one) into `review-output/`, which is cleared first: a
 * stale screenshot must never be critiqued as current. Returns `{ outDir, copied }`, repo-relative.
 */
export function reviewGoldens({ root = ROOT, filter } = {}) {
  const dir = join(root, GOLDENS);
  const names = existsSync(dir) ? readdirSync(dir).filter((name) => name.endsWith('.png') && (!filter || name.includes(filter))).sort() : [];
  rmSync(join(root, REVIEW_OUTPUT), { recursive: true, force: true });
  if (names.length > 0) mkdirSync(join(root, REVIEW_OUTPUT), { recursive: true });
  for (const name of names) copyFileSync(join(dir, name), join(root, REVIEW_OUTPUT, name));
  return { outDir: REVIEW_OUTPUT, copied: names.map((name) => `${REVIEW_OUTPUT}/${name}`) };
}

/**
 * The `--review` arguments: nothing, or `--filter <part of the file name>`. Anything else — an unknown argument, a
 * missing, empty or `--`-prefixed filter value, a leftover — is an error, so a typo never silently reviews the wrong set.
 */
export function parseReviewArgs(args) {
  const [first, ...rest] = args;
  if (first === undefined) return { filter: undefined };
  if (first !== '--filter') return { error: `unknown --review argument ${first} (the only one is --filter <part of the file name>)` };
  const [value, ...leftover] = rest;
  if (value === undefined || value.startsWith('--') || value.trim() === '') return { error: `--filter needs a part of the file name${value ? `, not ${value}` : ''}` };
  if (leftover.length > 0) return { error: `unknown --review argument ${leftover[0]} (the only one is --filter <part of the file name>)` };
  return { filter: value };
}

function review(args) {
  const parsed = parseReviewArgs(args);
  if (parsed.error) {
    console.error(`android: ${parsed.error}`);
    process.exit(1);
  }
  const { outDir, copied } = reviewGoldens({ filter: parsed.filter });
  if (copied.length === 0) {
    // A filter that matches nothing is a typo; no goldens at all is a broken checkout (the docs order --review
    // after a green Android lane). Neither may hand an empty bundle to the critique.
    console.error(`android: no goldens${parsed.filter ? ` matching "${parsed.filter}"` : ''} in ${GOLDENS}`);
    process.exit(1);
  }
  console.log([`android: ${copied.length} screenshot(s) for the design critique in ${outDir}:`, ...copied.map((path) => `  ${path}`), 'Attach them to the Design Consultant review (docs/development.md: Android UI review).'].join('\n'));
}

function lane() {
  const gate = checkKitGate();
  if (gate) {
    console.error(gate);
    process.exit(1);
  }

  const generated = spawnSync(process.execPath, ['scripts/generate-android-api.mjs', '--check'], {
    cwd: ROOT,
    stdio: 'inherit',
  });
  if (generated.status !== 0) process.exit(generated.status ?? 1);

  const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT;
  if (!sdk || !existsSync(sdk)) {
    console.error('android: set ANDROID_HOME (or ANDROID_SDK_ROOT) to an Android SDK with platform 37 and build-tools 37.0.0 (run pnpm check:env android)');
    process.exit(1);
  }
  const javaBinary = process.platform === 'win32' ? 'java.exe' : 'java';
  const java = process.env.JAVA_HOME ? join(process.env.JAVA_HOME, 'bin', javaBinary) : javaBinary;
  if (!existsSync(java) && process.env.JAVA_HOME) {
    console.error(`android: JAVA_HOME points at no JDK (${process.env.JAVA_HOME}); run pnpm check:env android`);
    process.exit(1);
  }
  const javaVersion = spawnSync(java, ['-version'], { stdio: 'ignore' });
  if (javaVersion.error) {
    console.error('android: no java on PATH and no JAVA_HOME; install a JDK 17 or newer and run pnpm check:env android');
    process.exit(1);
  }

  const gradlew = process.platform === 'win32' ? 'gradlew.bat' : './gradlew';
  const build = spawnSync(
    gradlew,
    ['--no-daemon', '--console=plain', ':shared:jvmTest', ':app:assembleDebug', ':app:verifyRoborazziDebug'],
    {
      cwd: APP,
      stdio: 'inherit',
      env: { ...process.env, ANDROID_HOME: sdk, ANDROID_SDK_ROOT: sdk },
      shell: process.platform === 'win32',
    },
  );
  if (build.error) {
    console.error(`android: could not start Gradle: ${build.error.message}`);
    process.exit(1);
  }
  process.exit(build.status ?? 1);
}

function main(args) {
  if (args[0] === '--review') return review(args.slice(1));
  if (args.length > 0) {
    console.error(`android: unknown argument ${args[0]} (the only one is --review)`);
    process.exit(1);
  }
  lane();
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) main(process.argv.slice(2));
