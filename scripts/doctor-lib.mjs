// `pnpm check:env` (FAH-560): checks the development environment per area (core, server, web, android, device) and
// says how to fix what it finds. Read-only: it installs nothing, writes no configuration and creates no database.
// Every probe comes in from `doctor.mjs`, so these checks run in unit tests without a real database, browser or SDK.
import { join, resolve } from 'node:path';

/** The areas a person can ask for, in output order. */
export const AREAS = ['core', 'server', 'web', 'android', 'device'];
/** No area means every area the lanes need; the device is opt-in (only the QA Engineer uses it). */
export const DEFAULT_AREAS = ['core', 'server', 'web', 'android'];
/** The test server when neither DIVEHUB_TEST_DATABASE_URL nor TEST_DATABASE_URL is set (docs/development.md). */
export const DEFAULT_TEST_DATABASE_URL = 'postgres://divehub:divehub-dev@127.0.0.1:5432/divehub';

const DOCS = 'docs/development.md';
const ANDROID_PLATFORM = 'android-37.0';
const ANDROID_BUILD_TOOLS = '37.0.0';
const GRADLE_MEMORY_BYTES = 6 * 1024 ** 3;
const MARKS = { ok: '✓', warn: '!', fail: '✗' };

const ok = (area, name, detail) => ({ area, name, status: 'ok', detail });
const warn = (area, name, detail, fix) => ({ area, name, status: 'warn', detail, fix });
const fail = (area, name, detail, fix) => ({ area, name, status: 'fail', detail, fix });

/**
 * The areas to run and the flags. Positional arguments are areas; no area means DEFAULT_AREAS. `--json` selects the
 * machine-readable result, `--deep` the slower Android check. An unknown area or option is an error, so a typo never
 * silently checks less.
 */
export function parseArgs(argv) {
  const areas = [];
  let json = false;
  let deep = false;
  let error;
  for (const arg of argv) {
    if (arg === '--json') json = true;
    else if (arg === '--deep') deep = true;
    else if (arg.startsWith('-')) error ??= `unknown option ${arg} (areas: ${AREAS.join(', ')}; options: --json, --deep)`;
    else if (!AREAS.includes(arg)) error ??= `unknown area ${arg} (known: ${AREAS.join(', ')})`;
    else areas.push(arg);
  }
  return { areas: areas.length > 0 ? areas : DEFAULT_AREAS, json, deep, ...(error ? { error } : {}) };
}

/** The areas to run in output order, with core always first and duplicates dropped. */
export function areasToRun(areas) {
  const wanted = new Set(['core', ...areas]);
  return AREAS.filter((area) => wanted.has(area));
}

/** A version as `[major, minor, patch]`, or null when it does not start with one. */
function parseVersion(version) {
  const match = /^v?(\d+)(?:\.(\d+))?(?:\.(\d+))?/.exec(String(version).trim());
  return match ? [Number(match[1]), Number(match[2] ?? 0), Number(match[3] ?? 0)] : null;
}

const compareVersion = (a, b) => a[0] - b[0] || a[1] - b[1] || a[2] - b[2];

/** One range term such as `>=22.12`, `^1.63.0`, `~1.63` or `12.8.1` against a parsed version. */
function satisfiesTerm(version, term) {
  const match = /^(>=|<=|>|<|=|\^|~)?(\d+(?:\.\d+){0,2})$/.exec(term);
  if (!match) return false;
  const wanted = parseVersion(match[2]);
  const parts = match[2].split('.').length;
  const order = compareVersion(version, wanted);
  switch (match[1]) {
    case '>=': return order >= 0;
    case '>': return order > 0;
    case '<=': return order <= 0;
    case '<': return order < 0;
    case '^':
      if (wanted[0] > 0 || parts === 1) return version[0] === wanted[0] && order >= 0;
      if (wanted[1] > 0 || parts === 2) return version[0] === 0 && version[1] === wanted[1] && order >= 0;
      return version[0] === 0 && version[1] === 0 && version[2] === wanted[2] && order >= 0;
    case '~':
      if (parts === 1) return version[0] === wanted[0] && order >= 0;
      return version[0] === wanted[0] && version[1] === wanted[1] && order >= 0;
    default:
      return order === 0;
  }
}

/** Whether `version` satisfies a range: `||` alternatives of whitespace-separated terms. */
export function satisfiesVersion(version, range) {
  const parsed = parseVersion(version);
  if (!parsed) return false;
  return String(range).split('||').some((group) => {
    const terms = group.trim().replace(/(>=|<=|>|<|=|\^|~)\s+/g, '$1').split(/\s+/).filter(Boolean);
    return terms.length > 0 && terms.every((term) => satisfiesTerm(parsed, term));
  });
}

/** The default Playwright channel in its config (`process.env.PLAYWRIGHT_CHANNEL ?? 'msedge'`), or null. */
export function playwrightDefaultChannel(config) {
  const match = /PLAYWRIGHT_CHANNEL\s*\?\?\s*['"]([\w-]+)['"]/.exec(config ?? '');
  return match ? match[1] : null;
}

/** `adb devices` output into serials and states; lines of the daemon's banner are not devices. */
export function parseAdbDevices(output) {
  return String(output ?? '')
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line !== '' && !line.startsWith('List of devices') && !line.startsWith('*'))
    .map((line) => {
      const [serial, state] = line.split(/\s+/);
      return { serial, state };
    })
    .filter((device) => device.serial);
}

/** A database URL without its password, safe to print. */
export function redactUrl(url) {
  try {
    const parsed = new URL(url);
    if (parsed.password) parsed.password = '***';
    return parsed.toString();
  } catch {
    return '(unparseable database URL)';
  }
}

/** Hosts that name the same loopback machine, so `localhost` and `127.0.0.1` never pass as separate servers. */
const LOOPBACK_HOSTS = new Set(['localhost', '127.0.0.1', '::1', '[::1]']);

/** The server a database URL names (host and port), or null when it cannot be parsed. */
function serverKey(url) {
  try {
    const parsed = new URL(url);
    const host = parsed.hostname.toLowerCase();
    return `${LOOPBACK_HOSTS.has(host) ? 'localhost' : host}:${parsed.port || '5432'}`;
  } catch {
    return null;
  }
}

/** The first line of an error, for a one-line check detail. */
export function firstLine(error) {
  const text = typeof error === 'string' ? error : error?.message ?? String(error ?? '');
  return text.split('\n').map((line) => line.trim()).filter(Boolean)[0] ?? 'unknown error';
}

function packageJson(probes) {
  try {
    return JSON.parse(probes.readFile(join(probes.root, 'package.json')));
  } catch {
    return null;
  }
}

function coreNode(probes, pkg) {
  const range = pkg?.engines?.node;
  if (!range) return warn('core', 'Node version satisfies engines', 'package.json has no engines.node', `add engines.node to package.json (${DOCS})`);
  if (satisfiesVersion(probes.nodeVersion, range)) return ok('core', 'Node version satisfies engines', `${probes.nodeVersion} matches ${range}`);
  return fail('core', 'Node version satisfies engines', `${probes.nodeVersion} does not match ${range}`, `install Node ${range} (${DOCS}#prerequisites)`);
}

function corePnpm(probes, pkg) {
  const declared = /^pnpm@(.+)$/.exec(pkg?.packageManager ?? '');
  if (!declared) return fail('core', 'pnpm version matches packageManager', 'packageManager is not pnpm@<version>', `set packageManager in package.json (${DOCS}#prerequisites)`);
  const run = probes.exec('pnpm', ['--version'], { cwd: probes.root });
  const actual = run.status === 0 ? run.stdout.trim() : '';
  if (!actual) return fail('core', 'pnpm version matches packageManager', `pnpm --version failed: ${firstLine(run.error ?? run.stderr)}`, `install pnpm ${declared[1]} (${DOCS}#prerequisites)`);
  if (actual === declared[1]) return ok('core', 'pnpm version matches packageManager', `${actual} matches ${pkg.packageManager}`);
  return fail('core', 'pnpm version matches packageManager', `${actual} does not match ${pkg.packageManager}`, `use pnpm ${declared[1]} (${DOCS}#prerequisites)`);
}

function coreDependencies(probes) {
  const modules = join(probes.root, 'node_modules', '.modules.yaml');
  if (!probes.exists(join(probes.root, 'node_modules')) || !probes.exists(modules)) {
    return fail('core', 'dependencies installed and match the lockfile', 'node_modules is missing', `run pnpm install (${DOCS}#first-run)`);
  }
  const lockAt = probes.statMtime(join(probes.root, 'pnpm-lock.yaml'));
  const modulesAt = probes.statMtime(modules);
  // mtime is only a hint: a git checkout or pull touches the lockfile without changing its content, and a no-op
  // install may not rewrite .modules.yaml, so a newer lockfile is a warning, not a failure.
  if (lockAt !== null && modulesAt !== null && lockAt > modulesAt) {
    return warn('core', 'dependencies installed and match the lockfile', 'pnpm-lock.yaml is newer than node_modules', `run pnpm install if dependencies changed (${DOCS}#first-run)`);
  }
  return ok('core', 'dependencies installed and match the lockfile', 'installed and up to date with pnpm-lock.yaml');
}

function coreHooks(probes) {
  const run = probes.exec('git', ['config', 'core.hooksPath'], { cwd: probes.root });
  const value = run.status === 0 ? run.stdout.trim() : '';
  if (value === '.githooks') return ok('core', 'git hooks installed', 'core.hooksPath is .githooks');
  const detail = value ? `core.hooksPath is ${value}` : 'core.hooksPath is not set';
  return warn('core', 'git hooks installed', detail, `run pnpm hooks:install (${DOCS}#common-tasks)`);
}

function coreNodeEnv(probes) {
  if (probes.env.NODE_ENV === 'production') {
    return fail('core', 'NODE_ENV is not production', 'NODE_ENV=production breaks the server and web tests', `unset NODE_ENV; pnpm check unsets it for its steps (${DOCS}#tooling-notes)`);
  }
  return ok('core', 'NODE_ENV is not production', probes.env.NODE_ENV ?? 'not set');
}

function coreCheckLock(probes) {
  const run = probes.exec('git', ['rev-parse', '--git-common-dir'], { cwd: probes.root });
  if (run.status !== 0) return warn('core', 'no stale pnpm check lock', 'could not locate the git directory', `run this inside the repository (${DOCS})`);
  const lockPath = join(resolve(probes.root, run.stdout.trim()), 'check.lock');
  if (!probes.exists(lockPath)) return ok('core', 'no stale pnpm check lock', 'no lock');
  let pid = Number.NaN;
  try {
    pid = Number.parseInt(probes.readFile(lockPath), 10);
  } catch {
    // An unreadable lock is stale too.
  }
  if (Number.isInteger(pid) && probes.processRuns(pid)) return ok('core', 'no stale pnpm check lock', `a pnpm check is running (pid ${pid})`);
  // A dead check's lock is harmless: pnpm check takes such a lock over itself (scripts/check-run.mjs), so this is a
  // warning and there is nothing to fix.
  return warn('core', 'no stale pnpm check lock', 'stale lock; pnpm check takes it over');
}

function runCore(probes) {
  const pkg = packageJson(probes);
  return [coreNode, corePnpm, coreDependencies, coreHooks, coreNodeEnv, coreCheckLock].map((check) => check(probes, pkg));
}

function serverSeparation(probes, testUrl) {
  const appUrl = probes.env.DATABASE_URL;
  if (!appUrl) return ok('server', 'test server differs from DATABASE_URL', 'DATABASE_URL is not set');
  const test = serverKey(testUrl);
  const app = serverKey(appUrl);
  if (!test || !app) return warn('server', 'test server differs from DATABASE_URL', 'could not parse a database URL', `use postgres:// URLs (${DOCS}#test-databases)`);
  if (test === app) return fail('server', 'test server differs from DATABASE_URL', `both point at ${test}`, `point the tests at another server; they create and drop databases (${DOCS}#test-databases)`);
  return ok('server', 'test server differs from DATABASE_URL', `${test} is not ${app}`);
}

async function runServer(probes) {
  const url = probes.env.DIVEHUB_TEST_DATABASE_URL || probes.env.TEST_DATABASE_URL || DEFAULT_TEST_DATABASE_URL;
  let info;
  try {
    info = await probes.db.inspect(url);
  } catch (error) {
    info = { ok: false, error: firstLine(error) };
  }
  if (!info?.ok) {
    return [fail('server', 'test database reachable', `${redactUrl(url)}: ${firstLine(info?.error ?? 'unreachable')}`, `start PostgreSQL 18 and set DIVEHUB_TEST_DATABASE_URL (${DOCS}#test-databases)`)];
  }
  const major = Number.parseInt(String(info.version ?? ''), 10);
  return [
    ok('server', 'test database reachable', redactUrl(url)),
    Number.isInteger(major) && major === 18
      ? ok('server', 'PostgreSQL major 18', `server reports ${info.version}`)
      : fail('server', 'PostgreSQL major 18', `server reports ${info.version ?? 'an unknown version'}`, `use the PostgreSQL 18 from compose.dev.yaml (${DOCS}#prerequisites)`),
    info.canCreateDatabase === true
      ? ok('server', 'test role may create databases', 'the role may create databases')
      : fail('server', 'test role may create databases', 'the role may not create databases', `use a role with CREATEDB, such as the compose.dev.yaml role (${DOCS}#test-databases)`),
    serverSeparation(probes, url),
  ];
}

function playwrightConfig(probes) {
  try {
    return probes.readFile(join(probes.root, 'apps/web/playwright.config.ts'));
  } catch {
    return '';
  }
}

function webPlaywright(probes) {
  let declared = null;
  try {
    declared = JSON.parse(probes.readFile(join(probes.root, 'apps/web/package.json'))).devDependencies?.['@playwright/test'];
  } catch {
    // A missing manifest is reported as a missing install below.
  }
  let installed = null;
  try {
    installed = JSON.parse(probes.readFile(join(probes.root, 'apps/web/node_modules/@playwright/test/package.json'))).version;
  } catch {
    // Reported as a missing install.
  }
  if (!installed) return fail('web', 'Playwright installed', '@playwright/test is not installed', `run pnpm install (${DOCS}#first-run)`);
  if (declared && !satisfiesVersion(installed, declared)) return warn('web', 'Playwright installed', `${installed} does not match ${declared}`, `run pnpm install (${DOCS}#first-run)`);
  return ok('web', 'Playwright installed', `@playwright/test ${installed}`);
}

function browserFix(channel) {
  const install = channel === 'chromium' ? 'npx playwright install chromium' : `npx playwright install ${channel}`;
  return `install the ${channel} browser for Playwright (${install}) (${DOCS}#common-tasks)`;
}

async function runWeb(probes) {
  const results = [webPlaywright(probes)];
  const channel = probes.env.PLAYWRIGHT_CHANNEL || playwrightDefaultChannel(playwrightConfig(probes)) || 'msedge';
  let present;
  try {
    present = await probes.web.present(channel);
  } catch (error) {
    present = { present: false, reason: firstLine(error) };
  }
  results.push(present?.present
    ? ok('web', 'browser present for configured channel', channel)
    : fail('web', 'browser present for configured channel', `${channel}: ${firstLine(present?.reason ?? 'not found')}`, browserFix(channel)));
  let launch;
  try {
    launch = await probes.web.launch(channel);
  } catch (error) {
    launch = { ok: false, error: firstLine(error) };
  }
  results.push(launch?.ok
    ? ok('web', 'Chromium launches headless', `${channel}${launch.version ? ` ${launch.version}` : ''} started`)
    : fail('web', 'Chromium launches headless', firstLine(launch?.error ?? 'did not start'), `install the browser's system libraries (npx playwright install-deps chromium) (${DOCS}#common-tasks)`));
  return results;
}

function androidJava(probes) {
  const home = probes.env.JAVA_HOME;
  const binary = probes.platform === 'win32' ? 'java.exe' : 'java';
  const java = home ? join(home, 'bin', binary) : binary;
  if (home && !probes.exists(java)) return fail('android', 'JDK 17 or newer', `JAVA_HOME points at no JDK (${home})`, `install a JDK 17 or newer or fix JAVA_HOME (${DOCS}#prerequisites)`);
  const run = probes.exec(java, ['-version'], { cwd: probes.root });
  const text = `${run.stderr ?? ''}\n${run.stdout ?? ''}`;
  if (run.error || run.status !== 0 || text.trim() === '') {
    return fail('android', 'JDK 17 or newer', 'no JDK found on PATH or in JAVA_HOME', `install a JDK 17 or newer and put java on PATH or set JAVA_HOME (${DOCS}#prerequisites)`);
  }
  const major = /version "(\d+)/.exec(text);
  if (!major) return warn('android', 'JDK 17 or newer', 'could not read the Java version', `check which java runs (${DOCS}#prerequisites)`);
  const version = Number(major[1]);
  return version >= 17
    ? ok('android', 'JDK 17 or newer', `Java ${version}`)
    : fail('android', 'JDK 17 or newer', `Java ${version}`, `install a JDK 17 or newer (${DOCS}#prerequisites)`);
}

function androidSdk(probes) {
  const sdk = probes.env.ANDROID_HOME || probes.env.ANDROID_SDK_ROOT;
  if (!sdk) return { result: fail('android', 'ANDROID_HOME set and existing', 'neither ANDROID_HOME nor ANDROID_SDK_ROOT is set', `set ANDROID_HOME to the Android SDK (${DOCS}#prerequisites)`), sdk: null };
  if (!probes.exists(sdk)) return { result: fail('android', 'ANDROID_HOME set and existing', `${sdk} does not exist`, `set ANDROID_HOME to an existing Android SDK (${DOCS}#prerequisites)`), sdk: null };
  return { result: ok('android', 'ANDROID_HOME set and existing', sdk), sdk };
}

function androidPart(probes, sdk, name, path, fix) {
  return probes.exists(join(sdk, path))
    ? ok('android', name, path)
    : fail('android', name, `missing ${path}`, `${fix} (${DOCS}#prerequisites)`);
}

function androidMemory(probes) {
  for (const file of ['/sys/fs/cgroup/memory.max', '/sys/fs/cgroup/memory/memory.limit_in_bytes']) {
    let raw;
    try {
      raw = probes.readFile(file).trim();
    } catch {
      continue;
    }
    if (raw === 'max') return ok('android', 'memory limit at least 6 GB', 'unlimited');
    const bytes = Number(raw);
    if (!Number.isFinite(bytes)) return warn('android', 'memory limit at least 6 GB', `cgroup limit is ${raw}`, `check the container's memory limit (${DOCS}#prerequisites)`);
    const gigabytes = `${(bytes / 1024 ** 3).toFixed(1)} GB`;
    return bytes >= GRADLE_MEMORY_BYTES
      ? ok('android', 'memory limit at least 6 GB', gigabytes)
      : warn('android', 'memory limit at least 6 GB', gigabytes, `raise the container's memory limit to at least 6 GB for Gradle (${DOCS}#prerequisites)`);
  }
  return ok('android', 'memory limit at least 6 GB', 'no cgroup limit found');
}

function androidGradle(probes) {
  const gradlew = probes.platform === 'win32' ? 'gradlew.bat' : './gradlew';
  const run = probes.exec(gradlew, ['--version'], { cwd: join(probes.root, 'apps/android') });
  if (run.error || run.status !== 0) {
    return fail('android', 'Gradle wrapper runs', firstLine(run.error ?? run.stderr ?? 'gradlew --version failed'), `check the JDK and the Gradle wrapper (${DOCS}#prerequisites)`);
  }
  return ok('android', 'Gradle wrapper runs', 'gradlew --version succeeded');
}

function runAndroid(probes, { deep }) {
  const { result, sdk } = androidSdk(probes);
  const results = [androidJava(probes), result];
  if (sdk) {
    results.push(androidPart(probes, sdk, 'platforms;android-37.0 installed', join('platforms', ANDROID_PLATFORM), `install it with sdkmanager 'platforms;${ANDROID_PLATFORM}'`));
    results.push(androidPart(probes, sdk, 'build-tools;37.0.0 installed', join('build-tools', ANDROID_BUILD_TOOLS), `install it with sdkmanager 'build-tools;${ANDROID_BUILD_TOOLS}'`));
  }
  results.push(androidMemory(probes));
  if (deep) results.push(androidGradle(probes));
  return results;
}

function runDevice(probes) {
  const run = probes.exec('adb', ['devices'], { cwd: probes.root });
  if (run.error || run.status !== 0) {
    return [fail('device', 'adb on PATH', 'adb is not installed or not on PATH', `install Android platform-tools or put adb on PATH (${DOCS}#prerequisites)`)];
  }
  const devices = parseAdbDevices(run.stdout);
  const usable = devices.filter((device) => device.state === 'device');
  if (usable.length > 0) {
    return [ok('device', 'adb on PATH', 'adb'), ok('device', 'device in state device', usable.map((device) => device.serial).join(', '))];
  }
  const unauthorized = devices.filter((device) => device.state === 'unauthorized');
  const detail = unauthorized.length > 0
    ? `${unauthorized.map((device) => device.serial).join(', ')} unauthorized; accept the USB debugging prompt on the phone`
    : 'no device attached';
  return [ok('device', 'adb on PATH', 'adb'), fail('device', 'device in state device', detail, `connect an Android phone with USB debugging and authorize this computer (${DOCS}#common-tasks)`)];
}

/** Runs the checks of `areas` (core always included) in output order; `--deep` adds the slower Android check. */
export async function runAreas(areas, probes, { deep = false } = {}) {
  const runners = {
    core: (p) => runCore(p),
    server: (p) => runServer(p),
    web: (p) => runWeb(p),
    android: (p) => runAndroid(p, { deep }),
    device: (p) => runDevice(p),
  };
  const results = [];
  for (const area of areasToRun(areas)) results.push(...await runners[area](probes));
  return results;
}

/** How many checks failed and warned, and the exit code: 1 when a check failed, warnings never fail. */
export function summarize(results) {
  const failed = results.filter((check) => check.status === 'fail').length;
  const warnings = results.filter((check) => check.status === 'warn').length;
  return { failed, warnings, code: failed > 0 ? 1 : 0 };
}

/** The human-readable output: an area heading, ✓ / ! / ✗ per check and a fix line for ! and ✗. */
export function formatText(results) {
  const lines = [];
  let area = null;
  for (const check of results) {
    if (check.area !== area) {
      area = check.area;
      lines.push(area);
    }
    const detail = check.detail ? ` (${check.detail})` : '';
    lines.push(`  ${MARKS[check.status]} ${check.name}${detail}`);
    if (check.status !== 'ok' && check.fix) lines.push(`    fix: ${check.fix}`);
  }
  const { failed, warnings } = summarize(results);
  lines.push('');
  if (failed > 0) lines.push(`${failed} check(s) failed${warnings > 0 ? `, ${warnings} warning(s)` : ''}`);
  else lines.push(warnings > 0 ? `all checks passed, ${warnings} warning(s)` : 'all checks passed');
  return lines.join('\n');
}

/** The same result as JSON (`--json`). */
export function toJsonObject(areas, deep, results) {
  const { failed, warnings, code } = summarize(results);
  return { ok: code === 0, areas, deep, failed, warnings, checks: results };
}
