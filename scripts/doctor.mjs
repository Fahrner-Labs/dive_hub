#!/usr/bin/env node
// `pnpm check:env [area…] [--json] [--deep]` (FAH-560): checks the development environment per area and says how to
// fix what it finds. Read-only: it installs nothing, writes no configuration and creates no database. The checks
// live in doctor-lib.mjs; the probes here are the real host's, replaced by fakes in the unit tests. pnpm 12 has its
// own `pnpm doctor` command, so the package script is named check:env.
//   pnpm check:env                 core, server, web and android
//   pnpm check:env web --json      one area, machine-readable
//   pnpm check:env android --deep  also runs ./gradlew --version
//   pnpm check:env device          core and the connected phone (opt-in)
import { spawnSync } from 'node:child_process';
import { existsSync, readFileSync, statSync } from 'node:fs';
import { createRequire } from 'node:module';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { processRuns } from './check-run.mjs';
import { areasToRun, firstLine, formatText, parseArgs, runAreas, summarize, toJsonObject } from './doctor-lib.mjs';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');

/** Commands a check runs may hang (adb may start its daemon); the Gradle wrapper may legitimately take longer. */
const EXEC_TIMEOUT_MS = 15_000;
const GRADLE_TIMEOUT_MS = 120_000;

/** Resolves a package from an app's dependencies (pnpm keeps them there, not at the root). */
function loadFrom(app, name) {
  return createRequire(join(ROOT, app, 'package.json'))(name);
}

function run(command, args = [], options = {}) {
  const isGradle = /gradlew(\.bat)?$/.test(String(command));
  const timeout = options.timeout ?? (isGradle ? GRADLE_TIMEOUT_MS : EXEC_TIMEOUT_MS);
  const result = spawnSync(command, args, { encoding: 'utf8', shell: process.platform === 'win32', timeout, ...options });
  return { status: result.status, stdout: result.stdout ?? '', stderr: result.stderr ?? '', error: result.error };
}

/** The test server's answers, from one connection that creates nothing: reachable, major version, CREATEDB. */
async function inspectDatabase(url) {
  let Client;
  try {
    ({ Client } = loadFrom('apps/server', 'pg'));
  } catch (error) {
    return { ok: false, error: `cannot load pg: ${firstLine(error)}` };
  }
  const client = new Client({ connectionString: url, connectionTimeoutMillis: 5_000, query_timeout: 5_000 });
  try {
    await client.connect();
    const version = await client.query('show server_version');
    const role = await client.query('select rolcreatedb from pg_roles where rolname = current_user');
    return {
      ok: true,
      version: String(version.rows[0]?.server_version ?? ''),
      canCreateDatabase: role.rows[0]?.rolcreatedb === true,
    };
  } catch (error) {
    return { ok: false, error: error.message };
  } finally {
    await client.end().catch(() => {});
  }
}

function playwright() {
  return loadFrom('apps/web', '@playwright/test');
}

/** Whether the configured channel's browser is installed; a channel browser is a system install, probed by launching. */
async function browserPresent(channel) {
  const { chromium } = playwright();
  if (channel === 'chromium') {
    try {
      const path = chromium.executablePath();
      return existsSync(path) ? { present: true, path } : { present: false, reason: `${path} does not exist` };
    } catch (error) {
      return { present: false, reason: firstLine(error) };
    }
  }
  try {
    const browser = await chromium.launch({ channel, headless: true, timeout: 20_000 });
    await browser.close();
    return { present: true };
  } catch (error) {
    return { present: false, reason: firstLine(error) };
  }
}

/** Starts Chromium once, headless, to catch missing system libraries that a version check cannot see. */
async function launchBrowser(channel) {
  const { chromium } = playwright();
  try {
    const browser = await chromium.launch({ channel, headless: true, timeout: 30_000 });
    const version = browser.version();
    await browser.close();
    return { ok: true, version };
  } catch (error) {
    return { ok: false, error: firstLine(error) };
  }
}

function realProbes() {
  return {
    root: ROOT,
    env: process.env,
    platform: process.platform,
    nodeVersion: process.version,
    exists: (path) => existsSync(path),
    readFile: (path) => readFileSync(path, 'utf8'),
    statMtime: (path) => {
      try {
        return statSync(path).mtimeMs;
      } catch {
        return null;
      }
    },
    processRuns,
    exec: run,
    db: { inspect: inspectDatabase },
    web: { present: browserPresent, launch: launchBrowser },
  };
}

async function main(argv) {
  const args = parseArgs(argv);
  if (args.error) {
    console.error(`check:env: ${args.error}`);
    process.exitCode = 1;
    return;
  }
  const areas = areasToRun(args.areas);
  const results = await runAreas(areas, realProbes(), { deep: args.deep });
  console.log(args.json ? JSON.stringify(toJsonObject(areas, args.deep, results), null, 2) : formatText(results));
  process.exitCode = summarize(results).code;
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) main(process.argv.slice(2));
