// Tests of `pnpm check:env`'s checks (FAH-560). Every probe is injected: no real database, browser or SDK is used.
// Run with: node --test scripts/
import assert from 'node:assert/strict';
import { join } from 'node:path';
import { test } from 'node:test';
import {
  DEFAULT_AREAS, areasToRun, formatText, parseAdbDevices, parseArgs, playwrightDefaultChannel, redactUrl,
  runAreas, satisfiesVersion, summarize, toJsonObject,
} from './doctor-lib.mjs';

const ROOT = '/repo';
const at = (...parts) => join(ROOT, ...parts);
const reply = (status, stdout = '', stderr = '', error = undefined) => ({ status, stdout, stderr, error });

/** The files of a prepared clone: manifests, installed dependencies and the Android SDK. */
function baseFiles() {
  return {
    [at('package.json')]: JSON.stringify({ packageManager: 'pnpm@12.8.1', engines: { node: '>=22.12' } }),
    [at('pnpm-lock.yaml')]: 'lockfile',
    [at('node_modules')]: '',
    [at('node_modules/.modules.yaml')]: 'modules',
    [at('apps/web/package.json')]: JSON.stringify({ devDependencies: { '@playwright/test': '^1.63.0' } }),
    [at('apps/web/node_modules/@playwright/test/package.json')]: JSON.stringify({ version: '1.63.2' }),
    [at('apps/web/playwright.config.ts')]: "channel: process.env.PLAYWRIGHT_CHANNEL ?? 'msedge',\n",
    [at('android-sdk')]: '',
    [at('android-sdk/platforms/android-37.0')]: '',
    [at('android-sdk/build-tools/37.0.0')]: '',
  };
}

const filesWith = (overrides) => ({ ...baseFiles(), ...overrides });
function filesWithout(...keys) {
  const files = baseFiles();
  for (const key of keys) delete files[key];
  return files;
}

/** The answers of a prepared machine, unless a test replaces one. */
function defaultExec(command, args = []) {
  if (command === 'git' && args[0] === 'config') return reply(0, '.githooks\n');
  if (command === 'git' && args[0] === 'rev-parse') return reply(0, `${ROOT}/.git\n`);
  if (command === 'pnpm') return reply(0, '12.8.1\n');
  if (command === 'java') return reply(0, '', 'openjdk version "21.0.13.1" 2026-11-17\n');
  if (command === 'adb') return reply(0, 'List of devices attached\nSERIAL\tdevice\n');
  if (command.endsWith('gradlew')) return reply(0, 'Gradle 9.0\n');
  return reply(0, '');
}

function probes(options = {}) {
  const files = options.files ?? baseFiles();
  const mtimes = options.mtimes ?? { [at('pnpm-lock.yaml')]: 1_000, [at('node_modules/.modules.yaml')]: 2_000 };
  return {
    root: ROOT,
    platform: 'linux',
    nodeVersion: options.nodeVersion ?? 'v24.23.0',
    env: options.env ?? { ANDROID_HOME: at('android-sdk'), DIVEHUB_TEST_DATABASE_URL: 'postgres://divehub:secret@db.test:5432/divehub' },
    exists: (path) => Object.hasOwn(files, path),
    readFile: (path) => {
      if (!Object.hasOwn(files, path)) throw new Error(`ENOENT: ${path}`);
      return files[path];
    },
    statMtime: (path) => (Object.hasOwn(mtimes, path) ? mtimes[path] : null),
    processRuns: options.processRuns ?? (() => false),
    exec: options.exec ?? defaultExec,
    db: { inspect: options.inspect ?? (async () => ({ ok: true, version: '18.2', canCreateDatabase: true })) },
    web: {
      present: options.browserPresent ?? (async () => ({ present: true, path: '/browser' })),
      launch: options.launchBrowser ?? (async () => ({ ok: true, version: '153.0' })),
    },
  };
}

const resultFor = async (area, name, options, extra = {}) => (await runAreas([area], probes(options), extra)).find((check) => check.name === name);

test('parseArgs defaults to every area but device; --json and --deep are flags', () => {
  assert.deepEqual(parseArgs([]), { areas: DEFAULT_AREAS, json: false, deep: false });
  assert.deepEqual(parseArgs(['server', '--json', '--deep']), { areas: ['server'], json: true, deep: true });
  assert.deepEqual(parseArgs(['device']).areas, ['device']);
});

test('parseArgs rejects an unknown area or option', () => {
  assert.match(parseArgs(['moon']).error, /unknown area moon/);
  assert.match(parseArgs(['--bogus']).error, /unknown option --bogus/);
});

test('areasToRun always runs core and fixes the order', () => {
  assert.deepEqual(areasToRun(DEFAULT_AREAS), ['core', 'server', 'web', 'android']);
  assert.deepEqual(areasToRun(['web']), ['core', 'web']);
  assert.deepEqual(areasToRun(['device']), ['core', 'device']);
  assert.deepEqual(areasToRun(['android', 'core', 'android']), ['core', 'android']);
});

test('version ranges cover engines and dependency ranges', () => {
  assert.equal(satisfiesVersion('v24.23.0', '>=22.12'), true);
  assert.equal(satisfiesVersion('v22.11.0', '>=22.12'), false);
  assert.equal(satisfiesVersion('1.63.2', '^1.63.0'), true);
  assert.equal(satisfiesVersion('2.0.0', '^1.63.0'), false);
  assert.equal(satisfiesVersion('1.63.9', '~1.63.0'), true);
  assert.equal(satisfiesVersion('1.64.0', '~1.63.0'), false);
  assert.equal(satisfiesVersion('12.8.1', '12.8.1'), true);
  assert.equal(satisfiesVersion('22.9.0', '~22'), true);
  assert.equal(satisfiesVersion('23.0.0', '~22'), false);
  assert.equal(satisfiesVersion('0.2.5', '^0.2'), true);
  assert.equal(satisfiesVersion('0.3.0', '^0.2'), false);
  assert.equal(satisfiesVersion('0.0.3', '^0.0.3'), true);
  assert.equal(satisfiesVersion('0.0.4', '^0.0.3'), false);
});

test('the Playwright channel comes from the config default, or none', () => {
  assert.equal(playwrightDefaultChannel("channel: process.env.PLAYWRIGHT_CHANNEL ?? 'msedge',"), 'msedge');
  assert.equal(playwrightDefaultChannel('channel: process.env.PLAYWRIGHT_CHANNEL ?? "chrome",'), 'chrome');
  assert.equal(playwrightDefaultChannel('use: { channel: "chromium" }'), null);
});

test('adb devices output is read into serials and states', () => {
  assert.deepEqual(parseAdbDevices('List of devices attached\nA\tdevice\nB\tunauthorized\n\n'), [
    { serial: 'A', state: 'device' },
    { serial: 'B', state: 'unauthorized' },
  ]);
  assert.deepEqual(parseAdbDevices('List of devices attached\n'), []);
});

test('redactUrl keeps the address but never the password', () => {
  const safe = redactUrl('postgres://divehub:secret@db.test:5432/divehub');
  assert.equal(safe, 'postgres://divehub:***@db.test:5432/divehub');
  assert.doesNotMatch(safe, /secret/);
});

test('core checks pass on a prepared clone', async () => {
  const results = await runAreas(['core'], probes());
  assert.deepEqual(results.map((check) => check.status), ['ok', 'ok', 'ok', 'ok', 'ok', 'ok']);
  assert.equal(summarize(results).code, 0);
});

test('core finds a Node version below engines', async () => {
  const check = await resultFor('core', 'Node version satisfies engines', { nodeVersion: 'v20.11.0' });
  assert.equal(check.status, 'fail');
  assert.match(check.fix, /docs\/development\.md/);
});

test('core finds a pnpm version that does not match packageManager', async () => {
  const exec = (command, args, options) => (command === 'pnpm' ? reply(0, '12.7.0\n') : defaultExec(command, args, options));
  const check = await resultFor('core', 'pnpm version matches packageManager', { exec });
  assert.equal(check.status, 'fail');
  assert.match(check.detail, /12\.7\.0/);
});

test('core finds dependencies that are not installed', async () => {
  const check = await resultFor('core', 'dependencies installed and match the lockfile', {
    files: filesWithout(at('node_modules/.modules.yaml')),
  });
  assert.equal(check.status, 'fail');
  assert.match(check.fix, /pnpm install/);
});

test('core warns when the lockfile is newer than the installed dependencies', async () => {
  const check = await resultFor('core', 'dependencies installed and match the lockfile', {
    mtimes: { [at('pnpm-lock.yaml')]: 3_000, [at('node_modules/.modules.yaml')]: 2_000 },
  });
  assert.equal(check.status, 'warn');
});

test('core warns when the git hooks are not installed', async () => {
  const exec = (command, args, options) => (command === 'git' && args[0] === 'config' ? reply(0, '') : defaultExec(command, args, options));
  const check = await resultFor('core', 'git hooks installed', { exec });
  assert.equal(check.status, 'warn');
  assert.match(check.fix, /pnpm hooks:install/);
});

test('core fails on NODE_ENV=production', async () => {
  const check = await resultFor('core', 'NODE_ENV is not production', {
    env: { ANDROID_HOME: at('android-sdk'), DIVEHUB_TEST_DATABASE_URL: 'postgres://divehub@db.test:5432/divehub', NODE_ENV: 'production' },
  });
  assert.equal(check.status, 'fail');
});

test('core warns about a stale check lock and accepts a running one', async () => {
  const env = { ANDROID_HOME: at('android-sdk'), DIVEHUB_TEST_DATABASE_URL: 'postgres://divehub@db.test:5432/divehub', CHECK_LOCK_DIR: at('lock-dir') };
  const stale = await resultFor('core', 'no stale pnpm check lock', {
    env,
    files: filesWith({ [at('lock-dir/check.lock')]: '9999' }),
    processRuns: () => false,
  });
  assert.equal(stale.status, 'warn');
  assert.doesNotMatch(stale.fix ?? '', /delete/);

  const running = await resultFor('core', 'no stale pnpm check lock', {
    env,
    files: filesWith({ [at('lock-dir/check.lock')]: '9999' }),
    processRuns: () => true,
  });
  assert.equal(running.status, 'ok');
});

test('server checks pass on a reachable PostgreSQL 18 that may create databases', async () => {
  const results = (await runAreas(['server'], probes())).filter((check) => check.area === 'server');
  assert.deepEqual(results.map((check) => check.status), ['ok', 'ok', 'ok', 'ok']);
  assert.doesNotMatch(results[0].detail, /secret/);
});

test('server reports an unreachable test database', async () => {
  const results = (await runAreas(['server'], probes({ inspect: async () => ({ ok: false, error: 'ECONNREFUSED' }) }))).filter((check) => check.area === 'server');
  assert.equal(results.length, 1);
  assert.equal(results[0].status, 'fail');
});

test('server fails on a PostgreSQL major below 18 and on a role that may not create databases', async () => {
  const old = await resultFor('server', 'PostgreSQL major 18', { inspect: async () => ({ ok: true, version: '17.11', canCreateDatabase: true }) });
  assert.equal(old.status, 'fail');

  const noCreate = await resultFor('server', 'test role may create databases', { inspect: async () => ({ ok: true, version: '18.2', canCreateDatabase: false }) });
  assert.equal(noCreate.status, 'fail');
});

test('server fails when tests and the application share a server, and accepts another one', async () => {
  const same = await resultFor('server', 'test server differs from DATABASE_URL', {
    inspect: async () => ({ ok: true, version: '18.2', canCreateDatabase: true }),
    env: {
      ANDROID_HOME: at('android-sdk'),
      DIVEHUB_TEST_DATABASE_URL: 'postgres://tester@db.test:5432/divehub',
      DATABASE_URL: 'postgres://app@db.test:5432/app',
    },
  });
  assert.equal(same.status, 'fail');

  const other = await resultFor('server', 'test server differs from DATABASE_URL', {
    inspect: async () => ({ ok: true, version: '18.2', canCreateDatabase: true }),
    env: {
      ANDROID_HOME: at('android-sdk'),
      DIVEHUB_TEST_DATABASE_URL: 'postgres://tester@db.test:5432/divehub',
      DATABASE_URL: 'postgres://app@other.test:5433/app',
    },
  });
  assert.equal(other.status, 'ok');

  const loopback = await resultFor('server', 'test server differs from DATABASE_URL', {
    inspect: async () => ({ ok: true, version: '18.2', canCreateDatabase: true }),
    env: {
      ANDROID_HOME: at('android-sdk'),
      DIVEHUB_TEST_DATABASE_URL: 'postgres://tester@127.0.0.1:5432/divehub',
      DATABASE_URL: 'postgres://app@localhost:5432/app',
    },
  });
  assert.equal(loopback.status, 'fail');
});

test('server warns when DATABASE_URL cannot be parsed', async () => {
  const check = await resultFor('server', 'test server differs from DATABASE_URL', {
    inspect: async () => ({ ok: true, version: '18.2', canCreateDatabase: true }),
    env: {
      ANDROID_HOME: at('android-sdk'),
      DIVEHUB_TEST_DATABASE_URL: 'postgres://tester@db.test:5432/divehub',
      DATABASE_URL: 'not a url',
    },
  });
  assert.equal(check.status, 'warn');
});

test('server uses the documented default when no test database URL is set', async () => {
  let seen;
  await runAreas(['server'], probes({
    env: { ANDROID_HOME: at('android-sdk') },
    inspect: async (url) => {
      seen = url;
      return { ok: true, version: '18.2', canCreateDatabase: true };
    },
  }));
  assert.equal(seen, 'postgres://divehub:divehub-dev@127.0.0.1:5432/divehub');
});

test('web checks pass on a prepared clone', async () => {
  const results = (await runAreas(['web'], probes())).filter((check) => check.area === 'web');
  assert.deepEqual(results.map((check) => check.status), ['ok', 'ok', 'ok']);
});

test('web finds a missing Playwright install and a version that does not match', async () => {
  const missing = await resultFor('web', 'Playwright installed', {
    files: filesWithout(at('apps/web/node_modules/@playwright/test/package.json')),
  });
  assert.equal(missing.status, 'fail');

  const mismatch = await resultFor('web', 'Playwright installed', {
    files: filesWith({ [at('apps/web/node_modules/@playwright/test/package.json')]: JSON.stringify({ version: '2.0.0' }) }),
  });
  assert.equal(mismatch.status, 'warn');
});

test('web uses PLAYWRIGHT_CHANNEL, else the config default', async () => {
  const seen = [];
  const browserPresent = async (channel) => {
    seen.push(channel);
    return { present: true };
  };
  await runAreas(['web'], probes({ env: { ANDROID_HOME: at('android-sdk'), PLAYWRIGHT_CHANNEL: 'chromium' }, browserPresent }));
  await runAreas(['web'], probes({ env: { ANDROID_HOME: at('android-sdk') }, browserPresent }));
  assert.deepEqual(seen, ['chromium', 'msedge']);
});

test('web finds a missing browser and one that does not start', async () => {
  const missing = await resultFor('web', 'browser present for configured channel', {
    env: { ANDROID_HOME: at('android-sdk'), PLAYWRIGHT_CHANNEL: 'chromium' },
    browserPresent: async () => ({ present: false, reason: 'Executable does not exist' }),
  });
  assert.equal(missing.status, 'fail');

  const broken = await resultFor('web', 'Chromium launches headless', {
    env: { ANDROID_HOME: at('android-sdk'), PLAYWRIGHT_CHANNEL: 'chromium' },
    launchBrowser: async () => ({ ok: false, error: 'error while loading shared libraries: libglib-2.0.so.0' }),
  });
  assert.equal(broken.status, 'fail');
  assert.match(broken.detail, /libglib/);
  assert.match(broken.fix, /install-deps/);
});

test('android checks pass on a prepared clone', async () => {
  const results = (await runAreas(['android'], probes())).filter((check) => check.area === 'android');
  assert.deepEqual(results.map((check) => check.status), ['ok', 'ok', 'ok', 'ok', 'ok']);
});

test('android finds a missing or too old JDK', async () => {
  const exec = (command, args, options) => (command === 'java' ? reply(0, '', 'openjdk version "11.0.2"\n') : defaultExec(command, args, options));
  const old = await resultFor('android', 'JDK 17 or newer', { exec });
  assert.equal(old.status, 'fail');

  const missing = await resultFor('android', 'JDK 17 or newer', {
    exec: (command, args, options) => (command === 'java' ? reply(null, '', '', new Error('spawn java ENOENT')) : defaultExec(command, args, options)),
  });
  assert.equal(missing.status, 'fail');
});

test('android finds a missing SDK, platform and build-tools', async () => {
  const noSdk = await resultFor('android', 'ANDROID_HOME set and existing', {
    env: { DIVEHUB_TEST_DATABASE_URL: 'postgres://divehub@db.test:5432/divehub' },
  });
  assert.equal(noSdk.status, 'fail');

  const noPlatform = await resultFor('android', 'platforms;android-37.0 installed', { files: filesWithout(at('android-sdk/platforms/android-37.0')) });
  assert.equal(noPlatform.status, 'fail');

  const noBuildTools = await resultFor('android', 'build-tools;37.0.0 installed', { files: filesWithout(at('android-sdk/build-tools/37.0.0')) });
  assert.equal(noBuildTools.status, 'fail');
});

test('android warns below 6 GB of memory and accepts more', async () => {
  const low = await resultFor('android', 'memory limit at least 6 GB', {
    files: filesWith({ '/sys/fs/cgroup/memory.max': String(4 * 1024 ** 3) }),
  });
  assert.equal(low.status, 'warn');

  const high = await resultFor('android', 'memory limit at least 6 GB', {
    files: filesWith({ '/sys/fs/cgroup/memory.max': String(12 * 1024 ** 3) }),
  });
  assert.equal(high.status, 'ok');
});

test('android runs the Gradle wrapper only with --deep', async () => {
  const withoutDeep = await runAreas(['android'], probes());
  assert.equal(withoutDeep.some((check) => check.name.includes('Gradle')), false);

  const ok = await resultFor('android', 'Gradle wrapper runs', {}, { deep: true });
  assert.equal(ok.status, 'ok');

  const broken = await resultFor('android', 'Gradle wrapper runs', {
    exec: (command, args, options) => (command.endsWith('gradlew') ? reply(1, '', 'Could not determine java version') : defaultExec(command, args, options)),
  }, { deep: true });
  assert.equal(broken.status, 'fail');
});

test('device checks pass with an authorized phone', async () => {
  const results = (await runAreas(['device'], probes())).filter((check) => check.area === 'device');
  assert.deepEqual(results.map((check) => check.status), ['ok', 'ok']);
});

test('device reports a missing adb, no device and an unauthorized one', async () => {
  const noAdb = await resultFor('device', 'adb on PATH', {
    exec: (command, args, options) => (command === 'adb' ? reply(null, '', '', new Error('spawn adb ENOENT')) : defaultExec(command, args, options)),
  });
  assert.equal(noAdb.status, 'fail');

  const none = await resultFor('device', 'device in state device', {
    exec: (command, args, options) => (command === 'adb' ? reply(0, 'List of devices attached\n') : defaultExec(command, args, options)),
  });
  assert.equal(none.status, 'fail');

  const unauthorized = await resultFor('device', 'device in state device', {
    exec: (command, args, options) => (command === 'adb' ? reply(0, 'List of devices attached\nSERIAL\tunauthorized\n') : defaultExec(command, args, options)),
  });
  assert.equal(unauthorized.status, 'fail');
  assert.match(unauthorized.detail, /unauthorized/);
});

test('text output marks each check and explains only failures and warnings', () => {
  const results = [
    { area: 'core', name: 'a', status: 'ok' },
    { area: 'core', name: 'b', status: 'warn', detail: 'be careful', fix: 'fix b' },
    { area: 'server', name: 'c', status: 'fail', detail: 'broken', fix: 'fix c' },
  ];
  const text = formatText(results);
  assert.match(text, /✓ a/);
  assert.match(text, /! b \(be careful\)/);
  assert.match(text, /✗ c \(broken\)/);
  assert.equal((text.match(/fix:/g) ?? []).length, 2);
  assert.match(text, /1 check\(s\) failed, 1 warning\(s\)/);
});

test('JSON output carries the same information', () => {
  const results = [
    { area: 'core', name: 'a', status: 'ok' },
    { area: 'core', name: 'b', status: 'fail', detail: 'broken', fix: 'fix b' },
  ];
  const json = toJsonObject(['core'], false, results);
  assert.deepEqual([json.ok, json.failed, json.warnings, json.checks.length], [false, 1, 0, 2]);
  assert.equal(json.areas[0], 'core');
});

test('every default area is green on a prepared machine', async () => {
  const results = await runAreas(DEFAULT_AREAS, probes());
  assert.deepEqual(results.filter((check) => check.status !== 'ok'), []);
  assert.equal(summarize(results).code, 0);
});
