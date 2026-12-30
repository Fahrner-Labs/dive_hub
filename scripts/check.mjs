#!/usr/bin/env node
// The checks for what changed (ADR 0023): typecheck, lint and module boundaries of the changed files (amendment of
// 2026-10-22), the unit tests whose imports changed, and the browser tests of the areas touched. `pnpm check` while working and before a commit; `pnpm check:full`
// everything, which CI runs nightly, before a release and on demand (ADR 0023, amendment 2026-12-12).
//   pnpm check                 changes since each step's last green run or since main (where this branch left it),
//                              whichever leaves fewer files; since the last commit when neither exists
//   pnpm check --base main     changes since another commit or branch (--base HEAD: all uncommitted changes)
//   pnpm check:full            everything
//   pnpm check --dry           only say what would run and from which base (with --files a,b: for these paths)
//   pnpm check --failed        only the browser tests that failed in the last browser run; when they pass on the
//                              files the failed pnpm check ran on, the browser tests count as green there
//   pnpm check --tests <filter>   only the given browser tests (files, file:line, --grep); those that pass are recorded on these files, and pnpm check leaves them out until a change reaches them
//                              (a --grep-invert in the filter replaces the default leave-out)
//   pnpm check --smoke         add the @smoke browser tests to a selected plan (the pull-request tier always does)
//   pnpm check --only a,b      run only these steps, for a CI job that splits the work; records nothing
//   pnpm check --shard 2/4     pass Playwright's --shard through to the browser tests (with --only e2e)
//   pnpm check --plan-json     print the plan as one JSON line and exit (a CI job gates on its android/e2e)
// A step that passes records the state it passed on (a local git ref per worktree, refs/worktree/check/green-<step>); a failed browser
// step keeps its state and failed tests (refs/worktree/check/failed-e2e) for --failed. A run with --base or --files records
// nothing. Unknown paths count as "everything": when in doubt, run more.
// The browser tests run in one lane, the other steps in another beside it (in CI one after another), and every
// step runs to its end; each step's output goes to node_modules/.cache/check/logs, printed when it fails
// (ADR 0023, amendment of 2026-10-26).
import { spawnSync } from 'node:child_process';
import { existsSync, mkdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { relative, resolve } from 'node:path';
import { QUIET, STEPS, addSmoke, browserGrepInvert, browserTestList, listedTests, changedSince, variantsRun, clearFailed, countingBase, doctorArea, e2eServerLoads, failedRerunRenews, failedRun, forBrowserTests, keptFailures, failedTestsFromReport, REPORT, carryPassed, clearPassed, passedSince, passedToRecord, recordPassed, shellArgs, testsFilter, textsRunUi, fullPlan, lintTargets, onlySteps, planSteps, recordFailed, recordGreen, shardArg, snapshot, withoutRepoEnv, repoMapBlocks, unsetProductionNodeEnv, checkLockDir, checkLockPath } from './check-lib.mjs';
import { appendRun, browserStats, logPath } from './check-log.mjs';
import { runLanes, waitForLock } from './check-run.mjs';

const args = process.argv.slice(2);
// The pre-commit hook runs no browser tests and no Android lane: typecheck, lint of the changed files and the
// unit tests that import them (vitest related) only (ADR 0023, amendment of 2026-12-11).
const hook = Boolean(process.env.CHECK_FROM_HOOK);
// Every step inherits this environment: NODE_ENV=production from the host would break the tests (unsetProductionNodeEnv).
// `--plan-json` prints only its JSON line, so a CI job can parse it.
if (unsetProductionNodeEnv() && !args.includes('--plan-json')) console.log('check: NODE_ENV=production unset for the tests, as in CI');
// ui-quality runs axe once per test, on the page the test ends on (ADR 0023); E2E_AXE=every runs it at every page state.
const full = args.includes('--full');
// CI runs one group of steps per job (`--only`), each browser shard with Playwright's `--shard`, and the pull-request
// tier always adds `@smoke` (ADR 0023, amendment of 2026-12-12). `--plan-json` prints the plan for a CI job to gate on.
const onlyParsed = onlySteps(args);
const shardParsed = shardArg(args);
if (onlyParsed.error) {
  console.error(`check: ${onlyParsed.error}`);
  process.exit(1);
}
if (shardParsed.error) {
  console.error(`check: ${shardParsed.error}`);
  process.exit(1);
}
const only = onlyParsed.only;
const shard = shardParsed.shard;
const shardFlag = shard ? ` --shard ${shard.text}` : '';
const planJson = args.includes('--plan-json');
const smoke = args.includes('--smoke');
const dry = args.includes('--dry') || planJson;

/**
 * One check with test lanes at a time on a machine (a second would fight the first over the ports, the browsers and
 * the database and cache): the lock is `check.lock` in a host-wide directory (`CHECK_LOCK_DIR`, default the user's
 * state directory), so checks of different clones and worktrees wait for each other, not only one clone's
 * (ADR 0023, amendment 2026-12-12). A second check waits for it, 20 minutes at most (CHECK_LOCK_WAIT_MIN). Released
 * on every way out: the normal end, a failure, Ctrl-C, an uncaught error.
 */
let lanesRunning = false;
let waitedSeconds = 0; // waiting for the lock is not check time: the run log leaves it out of `wall`
if (!dry) {
  const lockDir = checkLockDir();
  const lockPath = checkLockPath();
  mkdirSync(lockDir, { recursive: true });
  const asked = Number(process.env.CHECK_LOCK_WAIT_MIN ?? 20);
  const waitMinutes = Number.isFinite(asked) && asked >= 0 ? asked : 20;
  const lock = await waitForLock(lockPath, {
    timeoutMs: waitMinutes * 60_000,
    onWait: (pid) => console.log(`check: another pnpm check is running (pid ${pid}); waiting up to ${waitMinutes} min (CHECK_LOCK_WAIT_MIN)`),
  });
  waitedSeconds = process.uptime();
  if (lock.heldBy !== undefined) {
    // A closed console window skips the exit handlers and leaves the lock: the path lets a person remove it.
    console.error(`check: another pnpm check is still running (pid ${lock.heldBy}); if none is, delete ${lockPath}`);
    process.exit(1);
  }
  process.on('exit', lock.release);
  // The steps' own Ctrl-C handling (runLanes) ends the run; anywhere else the default would skip the exit handlers.
  process.on('SIGINT', () => { if (!lanesRunning) process.exit(130); });
}

const git = (cmd) => spawnSync(`git ${cmd}`, { encoding: 'utf8', shell: true }).stdout.trim();

/**
 * Appends this run to the local run log (`check-runs.jsonl`, read by `pnpm check:log`), for a run that ran steps; never in
 * CI. The check's result is unchanged when the log cannot be written: one line says so.
 */
function logRun({ steps, results, browserSince }) {
  if (process.env.CI) return;
  const statuses = results.map(({ status }) => status);
  const result = statuses.includes(null) ? 'interrupted' : statuses.some((status) => status !== 0) ? 'failed' : 'passed';
  const entry = {
    at: new Date().toISOString(), branch: git('symbolic-ref --short -q HEAD') || null, head: git('rev-parse --short HEAD'),
    by: process.env.CHECK_FROM_HOOK ? 'hook' : 'person', args, wall: Math.round(process.uptime() - waitedSeconds), result, steps,
  };
  if (browserSince !== undefined) {
    try {
      // Only a report written during the browser step; an older one is not this run's.
      if (statSync(REPORT).mtimeMs >= browserSince) entry.browser = browserStats(JSON.parse(readFileSync(REPORT, 'utf8')));
    } catch { /* no report */ }
  }
  if (!appendRun(entry, logPath())) console.log('check: run log skipped (could not write check-runs.jsonl)');
}

const LAST_RUN = 'apps/web/test-results/.last-run.json';
/** The ids of the browser tests that failed in Playwright's last run. */
function lastFailed() {
  try {
    return JSON.parse(readFileSync(LAST_RUN, 'utf8')).failedTests ?? [];
  } catch {
    return []; // no browser run yet
  }
}

/**
 * The failed tests a browser step that started at `startedAt` may keep (`keptFailures`): Playwright's report only
 * when it was written during the step. The config sets no maxFailures today; if it ever does, nothing is kept.
 */
function failuresSince(startedAt) {
  let lastRun = null;
  let writtenAt = null;
  try {
    lastRun = JSON.parse(readFileSync(LAST_RUN, 'utf8'));
    writtenAt = statSync(LAST_RUN).mtimeMs;
  } catch { /* no report */ }
  const stopsEarly = /maxFailures/.test(readFileSync('apps/web/playwright.config.ts', 'utf8'));
  return keptFailures({ lastRun, writtenAt, startedAt, stopsEarly });
}

/** The failed tests' `--test-list` lines from Playwright's JSON report, only when it was written after `startedAt`; else none. */
function failedTitlesSince(startedAt) {
  try {
    if (statSync(REPORT).mtimeMs < startedAt) return [];
    return failedTestsFromReport(JSON.parse(readFileSync(REPORT, 'utf8')));
  } catch {
    return []; // no report
  }
}

// --tests: only the given browser tests (everything after it is Playwright's). Those that pass count as passed on
// these files until a change reaches them (ADR 0023, amendment of 2026-10-26 (no second run)).
if (args.includes('--tests')) {
  const given = testsFilter(args);
  if (given.error) {
    console.error(`check: ${given.error}`);
    process.exit(1);
  }
  const { filter } = given;
  const tree = snapshot();
  const variants = variantsRun(countingBase('e2e', tree).changed);
  const invert = filter.some((arg) => arg === '--grep-invert' || arg.startsWith('--grep-invert=')) ? [] : ['--grep-invert', browserGrepInvert({ full: false, variants: variants.run })];
  console.log(`check: browser tests by hand (${filter.join(' ')}); those that pass count as passed on these files`);
  console.log(`check: ${variants.why ?? 'browser tests in English, light, desktop only; the other ui-quality variants run in CI (pnpm check:full)'}`);
  if (process.env.E2E_AXE !== 'every') console.log('check: axe once per ui-quality test, on its final state (E2E_AXE=every for every page state)');
  const startedAt = Date.now();
  // Under pnpm the arguments go through as an array, unchanged; else through a shell, quoted for it.
  let ran;
  const pnpmPath = process.env.npm_execpath;
  if (pnpmPath) {
    // pnpm's path is a script (run with node) or, in the native builds, an executable.
    const script = /\.[cm]?js$/.test(pnpmPath);
    ran = spawnSync(script ? process.execPath : pnpmPath, [...(script ? [pnpmPath] : []), '--filter', '@dive-hub/web', 'test:e2e', ...filter, ...invert], { stdio: 'inherit' });
  } else {
    const line = shellArgs([...filter, ...invert]);
    if (line.error) {
      console.error(`check: ${line.error}`);
      process.exit(1);
    }
    ran = spawnSync(`pnpm --filter @dive-hub/web test:e2e ${line.command}`, { stdio: 'inherit', shell: true });
  }
  const seconds = Math.round((Date.now() - startedAt) / 1000);
  let report = null;
  let writtenAt = null;
  try {
    writtenAt = statSync(REPORT).mtimeMs;
    report = JSON.parse(readFileSync(REPORT, 'utf8'));
  } catch { /* no report */ }
  const { reported, why } = passedToRecord({ report, writtenAt, startedAt });
  if (reported === null) console.log(`check: nothing recorded: ${why}`);
  else {
    recordPassed(tree, carryPassed(passedSince(tree)?.tests ?? [], reported));
    console.log(`check: ${reported.filter((test) => test.status === 'passed').length} browser test(s) passed and recorded on these files; pnpm check leaves them out until a change reaches them`);
  }
  logRun({ steps: [{ step: 'e2e', from: '--tests', changed: 0, plan: filter.join(' '), seconds, status: ran.status }], results: [{ status: ran.status }], browserSince: startedAt });
  process.exit(ran.status ?? 1);
}

// --failed: after a failing browser run, only the tests that failed (Playwright's record of its last run). When
// they pass on the same files as the failed browser step of `pnpm check`, every test that step planned has passed
// on them, so the browser step counts as green there (ADR 0023, amendment of 2026-10-24); otherwise it records
// nothing and `pnpm check` afterwards runs the browser plan whole.
if (args.includes('--failed')) {
  const failed = lastFailed();
  if (failed.length === 0) {
    console.log('check: no browser test failed in the last browser run; nothing to run');
    process.exit(0);
  }
  const tree = snapshot();
  const kept = failedRun('e2e');
  const verdict = failedRerunRenews(kept, tree, failed);
  const outcome = verdict.renews ? `${verdict.why}, so if they pass the browser tests count as green on these files` : `nothing is recorded: ${verdict.why}`;
  console.log(`check: the ${failed.length} browser test(s) that failed in the last browser run; ${outcome}`);
  const startedAt = Date.now();
  const ran = spawnSync('pnpm --filter @dive-hub/web test:e2e --last-failed', { stdio: 'inherit', shell: true });
  const status = ran.status ?? 1;
  const changed = kept ? changedSince(kept.tree, tree).length : 0; // files changed since the failed run
  logRun({ steps: [{ step: 'e2e', from: '--failed', changed, plan: `${failed.length} failed test(s)`, seconds: Math.round((Date.now() - startedAt) / 1000), status: ran.status }], results: [{ status: ran.status }], browserSince: startedAt });
  if (verdict.renews && status === 0) {
    recordGreen('e2e', tree);
    clearFailed('e2e');
    clearPassed();
    console.log('check: browser tests recorded green on these files; the next pnpm check counts from here');
  } else if (verdict.renews) {
    // Some failed again: a later --failed reruns those, still on the same files; without a fresh report, nothing.
    const again = failuresSince(startedAt);
    if (again.failedTests) recordFailed('e2e', tree, { ids: again.failedTests, tests: failedTitlesSince(startedAt) });
    else clearFailed('e2e');
  }
  process.exit(status);
}
// The committed repo map must match the source (ADR 0067); stale whenever source moved without regenerating it.
// A push to main is the exception: its repo-map workflow rebuilds and commits the map after this check runs.
if (!dry) {
  const map = spawnSync(process.execPath, ['scripts/repomap.mjs', '--check'], { encoding: 'utf8' });
  if (map.status !== 0) {
    console.error(`check: ${(map.stderr || map.stdout).trim()}`);
    if (repoMapBlocks(map.status)) process.exit(1);
    console.error('check: the repo-map workflow rebuilds it on main');
  }
}
const givenBase = args.includes('--base') ? args[args.indexOf('--base') + 1] : null;
// --files a,b: pretend these changed (to see what a change would run, with --dry).
const given = args.includes('--files') ? args[args.indexOf('--files') + 1].split(',') : null;
// Only a run that started from the recorded state can say that the state it passed on is green. A split or a
// sharded CI run covers only part of a step, so it records nothing.
const records = !dry && !given && !givenBase && !only && !shard;

// The state this run checks. Taken before anything runs: an edit made during the run counts as changed next time.
const tree = given ? null : snapshot();
/** Per step: where its changed files are counted from, and the files. */
const since = Object.fromEntries(STEPS.map((step) => {
  if (given) return [step, { from: '--files', base: null, changed: given }];
  if (givenBase) return [step, { from: givenBase, base: givenBase, changed: changedSince(givenBase, tree) }];
  return [step, countingBase(step, tree)];
}));
// Changed texts count, for the browser tests, as the source files that use them.
const browser = forBrowserTests(since.e2e.changed, since.e2e.base, tree);
const plan = full ? fullPlan() : planSteps({ ...Object.fromEntries(STEPS.map((step) => [step, since[step].changed])), e2e: browser.changed }, { e2eServerLoads: e2eServerLoads(), hook });
if (!full && smoke) addSmoke(plan);
const textsUi = !full && textsRunUi(plan, since.e2e.changed);
if (!planJson) {
  if (textsUi) console.log('check: texts changed, so ui-quality\'s page checks and the @smoke tests run too');
  if (!full) for (const note of [browser.note, ...plan.notes]) if (note) console.log(`check: ${note}`);
}

// The plan a CI job gates on (ADR 0023, amendment of 2026-12-12): its steps and whether the Android lane or any
// browser test runs. Printed as one JSON line on stdout; nothing else runs.
if (planJson) {
  console.log(JSON.stringify({
    mode: full ? 'full' : 'selected', typecheck: plan.typecheck, lint: plan.lint, scripts: plan.scripts,
    server: plan.server, web: plan.web, android: plan.android, e2e: plan.e2e,
    areas: [...plan.areas], specs: [...plan.specs],
  }));
  process.exit(0);
}

// Browser tests passed by hand (pnpm check --tests) that no change since reaches (ADR 0023, amendment of 2026-10-26
// (no second run)). Not with --files, --base or --full: those pretend a state, or want everything.
const credit = (records || (dry && !given && !givenBase)) && !full ? passedSince(tree) : null;
const credited = credit?.tests.map(({ line }) => line) ?? [];
const byHand = (count) => `check: ${count} browser test(s) passed by hand on ${credit.at} (pnpm check --tests) and not reached since`;
if (dry && credited.length > 0) console.log(`${byHand(credited.length)}; left out where planned`);

const pnpm = (cmd) => `pnpm ${cmd}`;
const CACHE = resolve('node_modules/.cache/check');
/** Writes `lines` to a file in the check's cache (long lists stay off the command line); returns its path. */
function listFile(name, lines) {
  const file = resolve(CACHE, name);
  mkdirSync(CACHE, { recursive: true });
  writeFileSync(file, `${lines.join('\n')}\n`);
  return file;
}

/**
 * The unit tests of one app: all of them, or those that import a changed file (`vitest related`, which is what
 * `vitest --changed` runs, but from our list of files: vitest's own list can only start at a commit).
 */
function unitTests(app, level) {
  const run = `--filter @dive-hub/${app} exec vitest`;
  if (level === 'all') return pnpm(`${run} run --passWithNoTests`);
  const files = since[app].changed.filter((path) => !QUIET.test(path) && existsSync(path)).map((path) => relative(`apps/${app}`, path).replace(/\\/g, '/'));
  if (app === 'web') for (const test of plan.webTests) if (!files.includes(test)) files.push(test);
  const related = pnpm(`${run} related --run --passWithNoTests ${files.map((file) => `"${file}"`).join(' ')}`);
  // Windows takes about 8000 characters in one command.
  return related.length < 7000 ? related : pnpm(`${run} run --passWithNoTests`);
}

/** The lane beside the browser tests: typecheck, lint, the check script's tests and the unit tests. */
function otherSteps() {
  const lane = [];
  // Git exports the variables that locate a repository (GIT_DIR, GIT_WORK_TREE, …) to hooks. The test steps build
  // fixture repositories in temp directories; inherited, those variables would make the fixtures write to the real
  // repository (FAH-51). Strip them for the test child processes; `cwd` alone pins a fixture.
  const testEnv = withoutRepoEnv();
  const wanted = (step) => !only || only.has(step);
  if (plan.typecheck && wanted('typecheck')) lane.push({ name: 'typecheck', command: pnpm('typecheck'), step: 'typecheck' });
  // ESLint and dependency-cruiser against their baselines; only problems are printed (ADR 0039).
  const lintFiles = since.lint.changed;
  const targets = lintTargets(lintFiles);
  const count = new Set([...targets.eslint, ...targets.deps]).size;
  if (plan.lint === 'all' && wanted('lint')) lane.push({ name: 'lint and module boundaries (all)', command: 'node scripts/check-lint.mjs --all', step: 'lint' });
  else if (plan.lint === 'changed' && count > 0 && wanted('lint')) {
    const file = dry ? resolve(CACHE, 'lint-files.txt') : listFile('lint-files.txt', lintFiles);
    lane.push({ name: `lint and module boundaries (${count} changed file(s))`, command: `node scripts/check-lint.mjs --files-from "${file}"`, step: 'lint' });
  }
  // The repo map's, code graph's and Android lane's tests run after the check scripts': a fourth concurrent test
  // process made the timing-sensitive texts test flake on a 2-vCPU runner.
  if (plan.scripts && wanted('scripts')) lane.push({ name: 'check script tests and the license scan', command: 'node --test scripts/check-lib.test.mjs scripts/check-run.test.mjs scripts/check-log.test.mjs scripts/doctor-lib.test.mjs scripts/generate-android-api.test.mjs && node --test scripts/repomap.test.mjs scripts/code-graph.test.mjs scripts/release-tag.test.mjs scripts/android-version-code.test.mjs scripts/check-android.test.mjs scripts/license-scan.test.mjs && node scripts/license-scan.mjs', step: 'scripts', env: testEnv });
  if (plan.server !== 'none' && wanted('server')) lane.push({ name: `server tests (${plan.server})`, command: unitTests('server', plan.server), step: 'server', env: testEnv });
  if (plan.web !== 'none' && wanted('web')) lane.push({ name: `web unit tests (${plan.web})`, command: unitTests('web', plan.web), step: 'web', env: testEnv });
  if (plan.android && wanted('android')) lane.push({ name: 'Android build and shared tests', command: 'node scripts/check-android.mjs', step: 'android' });
  return lane;
}

/** The `playwright test --list` lines (as `--test-list` lines) of the browser tests narrowed by `filters`; null when the listing failed. */
function listBrowserTests(filters) {
  const { stdout, stderr, status } = spawnSync(`pnpm --filter @dive-hub/web exec playwright test --project=e2e --list --pass-with-no-tests${filters}`, { encoding: 'utf8', shell: true });
  if (status === 0) return listedTests(stdout ?? '');
  console.log(`${stdout ?? ''}${stderr ?? ''}`);
  return null;
}

/** The browser step that failed before it ran, its tests not listable; the failed run's record stays as it is. */
let unlisted = null;

/**
 * The owed (failed) tests plus the planned ones, without those passed by hand, through one `--test-list` file
 * (ADR 0023, amendments of 2026-10-26), listed before the lanes start. `name(left)` names the step, `left` being
 * how many passed-by-hand tests it leaves out. Owed tests that no longer exist are dropped, said so. Null when
 * there is nothing to run (then green) or the tests could not be listed (then failed).
 */
function browserListStep(name, { owed, filters, planned: plannedNone, credited }) {
  const file = resolve(CACHE, 'e2e-tests.txt');
  const step = { name: name(0), command: pnpm(`--filter @dive-hub/web test:e2e --test-list "${file}"${shardFlag}`), step: 'e2e' };
  if (dry) return step;
  const all = listBrowserTests('');
  const planned = plannedNone || !all ? [] : listBrowserTests(filters);
  if (!all?.length || !planned) {
    console.log(`✗ ${step.name} failed\ncheck: could not list the browser tests${owed?.length > 0 ? '; the failed run stays owed' : ''}`);
    unlisted = { name: step.name, step: 'e2e', status: 1, seconds: 0, log: null };
    return null;
  }
  const { lines, dropped, left } = browserTestList({ all, planned, owed, credited });
  for (const line of dropped) console.log(`check: ${line} no longer exists; dropped from the owed tests`);
  if (left > 0) console.log(`${byHand(left)}; not run again`);
  if (lines.length === 0) {
    console.log('check: no browser test is left to run; nothing to run');
    if (records) clearFailed('e2e'); // and, as a step not planned, green below
    return null;
  }
  step.name = name(left);
  listFile('e2e-tests.txt', lines);
  console.log(`check: ${lines.length} browser test(s) in ${file}`);
  return step;
}

/** The browser lane: the area tags check, then the browser tests. The hook runs neither. */
function browserSteps() {
  if (hook && !full) return [];
  if (only && !only.has('e2e')) return [];
  const owedTests = full ? [] : since.e2e.owed ?? []; // none with --files, --base or --full
  if (plan.e2e === 'none' && owedTests.length === 0) return [];
  // The tags check is about every test, not this shard: only the first shard of a matrix runs it.
  const lane = plan.e2e === 'none' || (shard && shard.current !== 1) ? [] : [{ name: 'browser test tags', command: 'node scripts/check-tags.mjs', step: null }];
  const grep = [...plan.areas, ...[...plan.specs].map((s) => s.replace(/\./g, '\\.'))].join('|');
  const which = plan.e2e === 'all' ? 'all' : grep || 'none';
  // The variants of ui-quality that only the full check runs, and the German, dark, phone one unless texts, shared
  // styles or shared UI changed (ADR 0023, amendment of 2026-10-24). Counted from the files before texts were narrowed.
  const variants = variantsRun(since.e2e.changed);
  if (!full) {
    console.log(`check: ${variants.why ?? 'browser tests in English, light, desktop only; the other ui-quality variants run in CI (pnpm check:full)'}`);
    if (process.env.E2E_AXE !== 'every') console.log('check: axe once per ui-quality test, on its final state (E2E_AXE=every for every page state)');
  }
  const uiQuality = plan.e2e === 'all' || plan.specs.has('ui-quality.spec.ts');
  const leftOut = browserGrepInvert({ full, variants: variants.run, uiQuality });
  const without = leftOut ? ` --grep-invert "${leftOut}"` : '';
  const filters = `${plan.e2e === 'all' ? '' : ` --grep "${grep}"`}${without}`;
  const shardNote = shard ? `, shard ${shard.text}` : '';
  if (owedTests.length === 0 && !(records && credited.length > 0 && plan.e2e !== 'none')) return [...lane, { name: `browser tests (${which}${leftOut ? `, without ${leftOut}` : ''}${shardNote})`, command: pnpm(`--filter @dive-hub/web test:e2e${filters}${shardFlag}`), step: 'e2e' }];
  const owedPart = owedTests.length > 0 ? `${owedTests.length} failed test(s) owed + ` : '';
  const name = (left) => `browser tests (${owedPart}${which}${left > 0 ? `, ${left} passed by hand left out` : ''})`;
  const listStep = browserListStep(name, { owed: owedTests, filters, planned: plan.e2e === 'none', credited });
  return listStep ? [...lane, listStep] : lane;
}

// In CI one after another (its runner has fewer cores), the quick lane first so a type error shows first; here the
// lanes side by side.
const sequential = Boolean(process.env.CI);
const lanes = (sequential ? [otherSteps(), browserSteps()] : [browserSteps(), otherSteps()]).filter((lane) => lane.length > 0);
const steps = lanes.flat();

// A step with nothing to run is as green on this state as on the one it last passed on.
const planned = new Set([...steps.map(({ step }) => step), ...(unlisted ? ['e2e'] : [])]);
if (records) {
  // The hook skips the browser tests and the Android lane on purpose: that is not a green run of them.
  for (const step of STEPS) if (!planned.has(step) && !(hook && !full && (step === 'e2e' || step === 'android'))) recordGreen(step, tree);
  if (!planned.has('e2e') && !(hook && !full)) clearPassed(); // the browser tests are green on this state, whole
}

/** "3 changed file(s) since …": one line when every step counts from the same base, else a line per base. */
function bases() {
  const names = { typecheck: 'typecheck', lint: 'lint', scripts: 'check script tests', server: 'server tests', web: 'web unit tests', android: 'Android build and shared tests', e2e: 'browser tests' };
  const byBase = new Map();
  for (const step of STEPS) {
    const text = `${since[step].changed.length} changed file(s) since ${since[step].from}`;
    byBase.set(text, [...(byBase.get(text) ?? []), names[step]]);
  }
  if (byBase.size === 1) return `check: ${[...byBase.keys()][0].replace(' its ', ' the ')}`;
  return `check: each step counts from its own last green run or from main\n${[...byBase].map(([text, stepNames]) => `  ${stepNames.join(', ')}: ${text}`).join('\n')}`;
}

console.log(full ? 'check: everything' : bases());
if (steps.length === 0 && !unlisted) {
  console.log(STEPS.every((step) => since[step].changed.length === 0) ? 'check: nothing changed, nothing to run' : 'check: only documentation and other quiet files changed; nothing to run');
  process.exit(0);
}
console.log(`check: ${lanes.length > 1 ? (sequential ? 'one step after another' : 'two lanes side by side') : 'one lane'}, every step to its end\n${lanes.map((lane) => `  - ${lane.map(({ name }) => name).join(' → ')}`).join('\n')}`);

if (dry) process.exit(0);

/** A failed browser step keeps its files and failed tests: `pnpm check --failed` can then make it green. */
function browserFailed(result) {
  if (!records) return;
  const started = Date.now() - result.seconds * 1000;
  const kept = failuresSince(started);
  if (kept.failedTests) {
    recordFailed('e2e', tree, { ids: kept.failedTests, tests: failedTitlesSince(started) });
    console.log('check: pnpm check --failed reruns the failed browser tests; if they pass on these files, the browser tests count as green');
    return;
  }
  clearFailed('e2e');
  if (kept.why) console.log(`check: nothing kept for pnpm check --failed: ${kept.why}`);
}

/** As each step ends: one line when it passed (and its green record), its log when it failed. */
function stepEnded(result) {
  if (result.status === 0) {
    console.log(`✓ ${result.name} (${Math.round(result.seconds)} s)`);
    if (records && result.step) recordGreen(result.step, tree);
    if (records && result.step === 'e2e') {
      clearFailed('e2e');
      clearPassed();
    }
    return;
  }
  const log = readFileSync(result.log, 'utf8');
  console.log(`\n✗ ${result.name} failed\n${log.trimEnd()}\n`);
  // A browser that cannot start is an environment problem, not a test result: name the check that finds it (FAH-560).
  const area = result.step === 'e2e' ? doctorArea(log) : null;
  if (area) console.log(`check: this looks like an environment problem; run pnpm check:env ${area}`);
  if (result.step === 'e2e') browserFailed(result);
}

/** Every step's time and the failures; the exit code: 1 when a step failed, 130 when interrupted. */
function summary(results) {
  const all = unlisted ? [unlisted, ...results] : results;
  const times = all.map(({ name, status, seconds }) => `${name}: ${status === null ? 'not finished' : `${Math.round(seconds)} s`}`).join('\n');
  const failed = all.filter(({ status }) => status !== 0 && status !== null);
  if (all.some(({ status }) => status === null)) {
    const before = failed.length > 0 ? `\n✗ failed before the interrupt: ${failed.map(({ name }) => name).join(', ')}` : '';
    console.log(`\ncheck: interrupted${before}\n${times}`);
    return 130;
  }
  if (failed.length > 0) {
    console.log(`\n✗ ${failed.length} step(s) failed: ${failed.map(({ name }) => name).join(', ')}\n${times}`);
    return 1;
  }
  console.log(`\n✓ all checks passed\n${times}`);
  return 0;
}

lanesRunning = true;
const lanesStartedAt = Date.now();
const results = await runLanes(lanes, { sequential, outDir: resolve(CACHE, 'logs'), onEnd: stepEnded });
const code = summary(results);
const all = unlisted ? [unlisted, ...results] : results;
logRun({
  steps: all.filter(({ step }) => step).map(({ step, seconds, status }) => ({ step, from: since[step].from, changed: since[step].changed.length, plan: plan[step], seconds: Math.round(seconds), status })),
  results: all,
  browserSince: all.some(({ step, seconds }) => step === 'e2e' && seconds > 0) ? lanesStartedAt : undefined,
});
process.exit(code);
