// Tests of the check script's planning and of its record of green runs (ADR 0023, amendment of 2026-10-08).
// Run with: node --test scripts/
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { test } from 'node:test';
import { FULL_ONLY, SMOKE, VARIANTS, browserGrepInvert, textsRunUi, variantsRun } from './check-lib.mjs';
import { testsFilter, shellArgs, passedToRecord, browserTestList, baseCandidates, baselineGrowth, BASELINE_NEW_RULES, baselineSize, baselineRef, fileAtRef, renamesSince, changedSince, chooseBase, clearFailed, clearPassed, checkLockDir, checkLockPath, carryPassed, passedRun, passedSince, recordPassed, reportedTests, stillPassed, countingBase, doctorArea, e2eServerLoads, failedRerunRenews, failedRun, failedTestsFromReport, flakyTestsFromReport, forBrowserTests, greenRun, keptFailures, lintTargets, listedTests, planFor, planSteps, recordFailed, recordGreen, snapshot, REPO_LOCATING_GIT_VARS, withoutRepoEnv, unsetProductionNodeEnv, REPO_MAP_STALE, repoMapBlocks, addSmoke, onlySteps, shardArg, fullPlan } from './check-lib.mjs';

// The pre-commit hook exports GIT_DIR/GIT_WORK_TREE; inherited by this test process they would make the fixture
// `git` commands, and the check helpers these tests call, write to the real repository instead of a temp directory.
// Drop them once here, and again in `repository` for each child process (FAH-51).
for (const name of REPO_LOCATING_GIT_VARS) delete process.env[name];

/** A git repository with one commit holding `files`. */
function repository(files) {
  const cwd = mkdtempSync(join(tmpdir(), 'check-test-'));
  const git = (...args) => execFileSync('git', args, { cwd, env: withoutRepoEnv(), stdio: 'pipe' });
  git('init', '--quiet');
  git('config', 'user.name', 'Test');
  git('config', 'user.email', 'test@example.com');
  git('config', 'core.autocrlf', 'false');
  const write = (path, text) => {
    mkdirSync(dirname(join(cwd, path)), { recursive: true });
    writeFileSync(join(cwd, path), text);
  };
  for (const [path, text] of Object.entries(files)) write(path, text);
  git('add', '-A');
  git('commit', '--quiet', '-m', 'first');
  return { cwd, git, write, remove: (path) => rmSync(join(cwd, path)), drop: () => rmSync(cwd, { recursive: true, force: true }) };
}

/** A repository's refs, branch, local config and object store: what a fixture command must never change in the enclosing repository. */
function repoState(cwd) {
  const git = (...args) => execFileSync('git', args, { cwd, env: withoutRepoEnv(), encoding: 'utf8' });
  return [git('for-each-ref', '--format=%(refname) %(objectname)'), git('symbolic-ref', '--short', 'HEAD'), git('config', '--local', '--list'), git('count-objects', '-v')].join('\n');
}

test('a fixture repository ignores GIT_DIR/GIT_WORK_TREE and never writes to the enclosing repository', (t) => {
  const decoy = repository({ 'real.ts': 'real' });
  t.after(decoy.drop);
  const before = repoState(decoy.cwd);
  const saved = Object.fromEntries(REPO_LOCATING_GIT_VARS.map((name) => [name, process.env[name]]));
  // As the pre-commit hook runs `pnpm check` from a linked worktree: the exported variables point at a real repo.
  process.env.GIT_DIR = join(decoy.cwd, '.git');
  process.env.GIT_WORK_TREE = decoy.cwd;
  try {
    const fixture = repository({ 'a.ts': 'a' });
    t.after(fixture.drop);
    fixture.git('branch', '-M', 'renamed');
    fixture.write('b.ts', 'b');
    fixture.git('add', '-A');
    fixture.git('commit', '--quiet', '-m', 'fixture commit');
    // The fixture commands, and the check helpers they use, ran in the temp directory: its branch is the one
    // renamed, and its snapshot is its own HEAD.
    assert.equal(fixture.git('branch', '--show-current').toString().trim(), 'renamed');
    assert.equal(snapshot(fixture.cwd), fixture.git('rev-parse', 'HEAD^{tree}').toString().trim());
  } finally {
    for (const [name, value] of Object.entries(saved)) {
      if (value === undefined) delete process.env[name];
      else process.env[name] = value;
    }
  }
  assert.equal(repoState(decoy.cwd), before, 'the fixture wrote to the repository under GIT_DIR');
});

test('the fixture environment drops only the repository-locating Git variables', () => {
  assert.deepEqual(withoutRepoEnv({ GIT_DIR: '/real/.git', GIT_WORK_TREE: '/real', GIT_INDEX_FILE: '/real/index', GIT_AUTHOR_NAME: 'A', GIT_COMMITTER_EMAIL: 'c@example.com', PATH: '/bin' }), { GIT_AUTHOR_NAME: 'A', GIT_COMMITTER_EMAIL: 'c@example.com', PATH: '/bin' });
});

test('without a green run, the changes are those since the last commit: edited, new and deleted files', (t) => {
  const repo = repository({ 'a.ts': 'a', 'b.ts': 'b', 'c.ts': 'c', '.gitignore': 'ignored/\n' });
  t.after(repo.drop);
  repo.write('a.ts', 'a2');
  repo.write('new/d.ts', 'd');
  repo.write('ignored/e.ts', 'e');
  repo.remove('c.ts');

  assert.equal(greenRun('server', repo.cwd), null);
  assert.deepEqual(changedSince('HEAD', snapshot(repo.cwd), repo.cwd).sort(), ['a.ts', 'c.ts', 'new/d.ts']);
});

test('after a green run, only the files changed since then count, committed or not', (t) => {
  const repo = repository({ 'a.ts': 'a', 'b.ts': 'b' });
  t.after(repo.drop);
  repo.write('a.ts', 'a2');
  repo.write('new.ts', 'n');
  recordGreen('server', snapshot(repo.cwd), repo.cwd);

  const green = greenRun('server', repo.cwd);
  assert.match(green.at, /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/);
  assert.deepEqual(changedSince(green.base, snapshot(repo.cwd), repo.cwd), []);

  // The commit of the state that passed changes nothing; a later edit does.
  repo.git('add', '-A');
  repo.git('commit', '--quiet', '-m', 'second');
  assert.deepEqual(changedSince(green.base, snapshot(repo.cwd), repo.cwd), []);
  repo.write('b.ts', 'b2');
  assert.deepEqual(changedSince(green.base, snapshot(repo.cwd), repo.cwd), ['b.ts']);
});

test('a file changed back to what passed no longer counts', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  recordGreen('web', snapshot(repo.cwd), repo.cwd);
  repo.write('a.ts', 'a2');
  repo.write('a.ts', 'a');
  assert.deepEqual(changedSince(greenRun('web', repo.cwd).base, snapshot(repo.cwd), repo.cwd), []);
});

test('each step has its own green run, and taking a snapshot leaves the index alone', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  repo.write('staged.ts', 's');
  repo.git('add', 'staged.ts');
  repo.write('untracked.ts', 'u');
  recordGreen('server', snapshot(repo.cwd), repo.cwd);

  assert.equal(greenRun('e2e', repo.cwd), null);
  assert.notEqual(greenRun('server', repo.cwd), null);
  assert.equal(repo.git('status', '--short').toString(), 'A  staged.ts\n?? untracked.ts\n');
});

test('each worktree keeps its own records: a check in one worktree does not overwrite another worktree’s', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  const other = mkdtempSync(join(tmpdir(), 'check-test-worktree-'));
  t.after(() => {
    rmSync(other, { recursive: true, force: true });
    repo.drop();
  });
  rmSync(other, { recursive: true, force: true });
  repo.git('worktree', 'add', '--quiet', '-b', 'other', other);
  writeFileSync(join(other, 'b.ts'), 'b');

  recordGreen('server', snapshot(repo.cwd), repo.cwd);
  assert.equal(greenRun('server', other), null);

  const otherTree = snapshot(other);
  recordGreen('server', otherTree, other);
  recordFailed('e2e', otherTree, { ids: ['x'], tests: ['x.spec.ts › x'] }, other);
  recordPassed(otherTree, [{ line: 'x.spec.ts › x', file: 'x.spec.ts', tags: [] }], other);
  assert.deepEqual(changedSince(greenRun('server', repo.cwd).base, snapshot(repo.cwd), repo.cwd), []);
  assert.equal(failedRun('e2e', repo.cwd), null);
  assert.equal(passedRun(repo.cwd), null);
  assert.deepEqual(changedSince(greenRun('server', other).base, otherTree, other), []);
});

test('a page runs the typecheck, the web tests related to it and its areas with the layout checks', () => {
  const plan = planFor(['apps/web/src/SitesPage.tsx', 'docs/index.md']);
  assert.equal(plan.typecheck, true);
  assert.equal(plan.server, 'none');
  assert.equal(plan.web, 'changed');
  assert.equal(plan.e2e, 'some');
  assert.deepEqual([...plan.areas].sort(), ['@layout', '@sites']);
});

test('the palette files and the contrast script select the parity test, which reads them by path (FAH-1077)', () => {
  for (const path of ['docs/design/web-contrast.mjs', 'apps/web/src/design/tokens.css', 'apps/android/app/src/main/kotlin/dev/divehub/android/ui/Theme.kt']) {
    const plan = planFor([path]);
    assert.notEqual(plan.web, 'none', path);
    assert.deepEqual([...plan.webTests], ['test/palette-parity.test.ts'], path);
    assert.ok(plan.notes.some((note) => note.text.includes(path) && note.steps.includes('web')), path);
  }
});

test('documentation runs nothing; shared code of an app runs the tests that import it and the @smoke browser tests; an unknown path everything', () => {
  assert.deepEqual(planFor(['docs/index.md', 'README.md', 'SECURITY.md', 'CONTRIBUTING.md']), { typecheck: false, lint: 'none', scripts: false, server: 'none', web: 'none', android: false, e2e: 'none', areas: new Set(), specs: new Set(), webTests: new Set(), notes: [] });

  const shared = planFor(['apps/web/src/api.ts']);
  assert.deepEqual([shared.server, shared.web, shared.e2e], ['none', 'changed', 'some']);
  assert.deepEqual([...shared.areas], [SMOKE]);
  assert.equal(shared.specs.size, 0);

  const unknown = planFor(['pnpm-lock.yaml']);
  assert.deepEqual([unknown.typecheck, unknown.lint, unknown.scripts, unknown.server, unknown.web, unknown.android, unknown.e2e], [true, 'all', true, 'all', 'all', false, 'all']);
});

test('shared UI code runs the tests that import it, ui-quality and the @smoke tests; a server-only shared file runs no ui-quality', () => {
  const app = planFor(['apps/web/src/App.tsx']);
  assert.deepEqual([app.web, app.e2e], ['changed', 'some']);
  assert.deepEqual([...app.areas], [SMOKE]);
  assert.deepEqual([...app.specs], ['ui-quality.spec.ts']);
  assert.match(app.notes.map((note) => note.text).join('\n'), /shared web code[\s\S]*@smoke/);

  const server = planFor(['apps/server/src/app.ts']);
  assert.deepEqual([server.server, server.web, server.e2e], ['changed', 'none', 'some']);
  assert.deepEqual([...server.areas], [SMOKE]);
  assert.equal(server.specs.size, 0);
});

test('a server migration runs all server tests, which read it by path, and the @smoke tests', () => {
  const plan = planFor(['apps/server/drizzle/0099_new_column.sql']);
  assert.deepEqual([plan.server, plan.web, plan.e2e], ['all', 'none', 'some']);
  assert.deepEqual([...plan.areas], [SMOKE]);
  assert.match(plan.notes.map((note) => note.text).join('\n'), /read by path[\s\S]*@smoke/);
});

test('the hook runs no browser tests and no Android lane; shared code falls back to the related unit tests', () => {
  const changed = { typecheck: ['apps/web/src/App.tsx'], lint: ['apps/web/src/App.tsx'], scripts: [], server: [], web: ['apps/web/src/App.tsx'], android: [], e2e: ['apps/web/src/App.tsx'] };
  const plan = planSteps(changed, { hook: true });
  assert.deepEqual([plan.typecheck, plan.lint, plan.scripts, plan.server, plan.web, plan.android, plan.e2e], [true, 'changed', false, 'none', 'changed', false, 'none']);
  assert.deepEqual([...plan.areas], []);
  assert.deepEqual([...plan.specs], []);
  assert.deepEqual(plan.notes, []);

  // Without the hook, the same shared UI change runs ui-quality and the @smoke tests.
  const normal = planSteps(changed);
  assert.deepEqual([normal.web, normal.e2e, [...normal.specs]], ['changed', 'some', ['ui-quality.spec.ts']]);
});

test('a web unit or component test runs itself, without browser tests', () => {
  for (const path of ['apps/web/test/units.test.ts', 'apps/web/test/dialogs.test.tsx']) {
    const plan = planFor([path]);
    assert.deepEqual([plan.web, plan.server, plan.e2e], ['changed', 'none', 'none'], path);
  }
  // No test imports the component tests' set-up, so all web tests run.
  const setup = planFor(['apps/web/test/dom-setup.ts']);
  assert.deepEqual([setup.web, setup.server, setup.e2e], ['all', 'none', 'none']);
});

test('a changed source file is linted itself; the CI workflow and the git hooks run nothing', () => {
  assert.equal(planFor(['apps/web/src/SitesPage.tsx']).lint, 'changed');
  assert.equal(planFor(['apps/server/test/dive-list.test.ts']).lint, 'changed');
  assert.deepEqual(planFor(['.github/workflows/check.yml', '.githooks/pre-commit']), planFor([]));
});

test('the lint configuration and its baselines lint everything and run no tests', () => {
  for (const path of ['eslint.config.mjs', 'eslint-suppressions.json', '.dependency-cruiser.cjs', '.dependency-cruiser-known-violations.json']) {
    const plan = planFor([path]);
    assert.deepEqual([plan.lint, plan.typecheck, plan.server, plan.web, plan.e2e], ['all', false, 'none', 'none', 'none'], path);
  }
});

test('ESLint gets the TypeScript files it covers; dependency-cruiser the sources of both apps', () => {
  const targets = lintTargets(['apps/web/src/SitesPage.tsx', 'apps/server/src/routes.ts', 'apps/server/test/dive-list.test.ts',
    'apps/web/e2e/sites.spec.ts', 'apps/web/src/pages.css', 'apps/web/src/i18n/locales/en.json', 'scripts/check.mjs', 'docs/index.md', 'packages/api-client/src/index.ts']);
  assert.deepEqual(targets.eslint, ['apps/web/src/SitesPage.tsx', 'apps/server/src/routes.ts', 'apps/server/test/dive-list.test.ts', 'apps/web/e2e/sites.spec.ts', 'packages/api-client/src/index.ts']);
  assert.deepEqual(targets.deps, ['apps/web/src/SitesPage.tsx', 'apps/server/src/routes.ts']);
});

test('a baseline entry for a rule with none before fails unless the rule is on the allow-list (FAH-1100)', () => {
  const suppressions = (list) => JSON.stringify(Object.fromEntries(list.map(([file, rule, count]) => [file, { [rule]: { count } }])));
  const base = suppressions([['a.ts', 'r', 1]]);
  // A rule that never had an entry.
  assert.equal(baselineGrowth([['eslint-suppressions.json', base, suppressions([['a.ts', 'r', 1], ['b.ts', 'eqeqeq', 2]])]]).length, 1);
  // A rule whose entries were all cleared and regrow.
  assert.equal(baselineGrowth([['eslint-suppressions.json', '{}', suppressions([['b.ts', 'r', 1]])]]).length, 1);
  // A known rule.
  assert.equal(baselineGrowth([['eslint-suppressions.json', base, suppressions([['a.ts', 'r', 1], ['b.ts', 'r', 1]])]]).length, 1);
  // A rule on the allow-list may bring entries; others still fail.
  const now = suppressions([['a.ts', 'r', 1], ['b.ts', 'eqeqeq', 2]]);
  assert.deepEqual(baselineGrowth([['eslint-suppressions.json', base, now]], new Map(), ['eqeqeq']), []);
  assert.equal(baselineGrowth([['eslint-suppressions.json', base, now]], new Map(), ['other']).length, 1);
  // The list is empty on main (a PR that turns a rule on edits this line too), and dependency-cruiser's baseline is not affected by it.
  assert.deepEqual(BASELINE_NEW_RULES, []);
  const known = (n) => JSON.stringify(Array.from({ length: n }, (_, i) => ({ type: 'module', from: `a${i}`, to: 'b', rule: { name: 'eqeqeq' } })));
  assert.equal(baselineGrowth([['known.json', known(1), known(2)]], new Map(), ['eqeqeq']).length, 1);
});

test('a baseline may only shrink: more suppressions or known violations than before fail', () => {
  const suppressions = (count) => JSON.stringify({ 'apps/a.ts': { 'sonarjs/cognitive-complexity': { count } } });
  const known = (n) => JSON.stringify(Array.from({ length: n }, () => ({ type: 'module', from: 'a', to: 'b', rule: { name: 'no-cycles' } })));
  assert.equal(baselineSize(suppressions(3)), 3);
  assert.equal(baselineSize(known(2)), 2);
  assert.equal(baselineSize(null), 0);

  assert.deepEqual(baselineGrowth([['eslint-suppressions.json', suppressions(3), suppressions(2)]]), []);
  assert.deepEqual(baselineGrowth([['eslint-suppressions.json', suppressions(3), suppressions(4)], ['known.json', known(2), known(2)]]),
    ['eslint-suppressions.json has new entries: apps/a.ts (sonarjs/cognitive-complexity): fix the new problems instead of adding them to the baseline']);
  // A baseline that didn't exist before has nothing to grow from.
  assert.deepEqual(baselineGrowth([['known.json', null, known(5)]]), []);
});

test('a baseline may not swap a fixed problem for a new one, even at the same size', () => {
  const suppressions = (entries) => JSON.stringify(Object.fromEntries(entries.map(([file, rule, count]) => [file, { [rule]: { count } }])));
  const known = (pairs) => JSON.stringify(pairs.map(([from, to]) => ({ type: 'module', from, to, rule: { severity: 'error', name: 'no-cycles' } })));

  assert.deepEqual(baselineGrowth([['eslint-suppressions.json', suppressions([['a.ts', 'r', 1]]), suppressions([['b.ts', 'r', 1]])]]),
    ['eslint-suppressions.json has new entries: b.ts (r): fix the new problems instead of adding them to the baseline']);
  assert.deepEqual(baselineGrowth([['known.json', known([['a', 'b']]), known([['c', 'd']])]]),
    ['known.json has new entries: no-cycles: c → d: fix the new problems instead of adding them to the baseline']);
  // Fewer of the same problem is a shrink.
  assert.deepEqual(baselineGrowth([['eslint-suppressions.json', suppressions([['a.ts', 'r', 3]]), suppressions([['a.ts', 'r', 2]])]]), []);
});

test('a renamed file keeps its suppressions, and only those it had', () => {
  const suppressions = (entries) => JSON.stringify(Object.fromEntries(entries.map(([file, rule, count]) => [file, { [rule]: { count } }])));
  const renames = new Map([['a.ts', 'dir/a.ts']]);

  assert.deepEqual(baselineGrowth([['eslint-suppressions.json', suppressions([['a.ts', 'r', 2]]), suppressions([['dir/a.ts', 'r', 2]])]], renames), []);
  assert.deepEqual(baselineGrowth([['eslint-suppressions.json', suppressions([['a.ts', 'r', 2]]), suppressions([['dir/a.ts', 'r', 3]])]], renames),
    ['eslint-suppressions.json has new entries: dir/a.ts (r): fix the new problems instead of adding them to the baseline']);
  // Without the rename the moved entry is new.
  assert.equal(baselineGrowth([['eslint-suppressions.json', suppressions([['a.ts', 'r', 2]]), suppressions([['dir/a.ts', 'r', 2]])]]).length, 1);
});

test('the baseline ref falls back to HEAD or the commit before it, and git gives a file at the ref and renames since', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  repo.git('branch', '-M', 'main');
  assert.equal(baselineRef(repo.cwd, {}), 'HEAD');
  assert.equal(baselineRef(repo.cwd, { BASELINE_REF: 'HEAD' }), 'HEAD');
  assert.equal(baselineRef(repo.cwd, { BASELINE_REF: '0'.repeat(40) }), 'HEAD');
  assert.equal(baselineRef(repo.cwd, { BASELINE_REF: 'missing' }), 'HEAD^');

  repo.git('mv', 'a.ts', 'b.ts');
  repo.git('commit', '--quiet', '-m', 'rename');
  assert.equal(fileAtRef(repo.cwd, 'a.ts', 'HEAD~1'), 'a');
  assert.equal(fileAtRef(repo.cwd, 'nope.ts', 'HEAD~1'), null);
  assert.equal(fileAtRef(repo.cwd, 'a.ts', 'missing'), null);
  assert.deepEqual(renamesSince(repo.cwd, 'HEAD~1'), new Map([['a.ts', 'b.ts']]));
});

test('a change to the edit hook runs the check script tests and lints everything', () => {
  const plan = planFor(['.claude/hooks/lint-file.mjs']);
  assert.deepEqual([plan.scripts, plan.lint, plan.server, plan.e2e], [true, 'all', 'none', 'none']);
});

test('a changed check script runs its own tests', () => {
  assert.equal(planFor(['scripts/check-lib.mjs']).scripts, true);
  assert.equal(planFor(['apps/web/src/SitesPage.tsx']).scripts, false);
});

test('the Android app has its own lane, and the generated models follow the OpenAPI document', () => {
  const plan = planFor(['apps/android/shared/src/commonMain/kotlin/dev/divehub/shared/ApiClient.kt']);
  assert.deepEqual([plan.android, plan.typecheck, plan.lint, plan.server, plan.web, plan.e2e], [true, false, 'none', 'none', 'none', 'none']);

  const generator = planFor(['scripts/generate-android-api.mjs']);
  assert.deepEqual([generator.android, generator.scripts], [false, true]);

  const lane = planFor(['scripts/check-android.mjs']);
  assert.deepEqual([lane.android, lane.scripts], [false, true]);

  const document = planFor(['packages/api-client/openapi.json']);
  assert.equal(document.android, true);
  assert.equal(document.web, 'all');
});

test('the Android lane runs only for the app, its API document and the golden vectors', () => {
  assert.equal(planFor(['apps/android/app/src/main/kotlin/dev/divehub/android/MainActivity.kt']).android, true);
  assert.equal(planFor(['packages/api-client/openapi.json']).android, true);
  assert.equal(planFor(['packages/test-vectors/planning/ndl.json']).android, true);
  for (const path of ['pnpm-lock.yaml', 'apps/web/src/App.tsx', 'apps/server/src/app.ts', 'packages/api-client/src/index.ts',
    'scripts/generate-android-api.mjs', 'scripts/check-android.mjs']) {
    assert.equal(planFor([path]).android, false, path);
  }
});

test('an Android UI change names the design critique gate; other Android changes stay silent', () => {
  const ui = planFor(['apps/android/app/src/main/kotlin/dev/divehub/android/ui/logbook/LogbookScreen.kt']);
  assert.equal(ui.android, true);
  assert.match(ui.notes.map((note) => note.text).join('\n'), /Design Consultant[\s\S]*Roborazzi/);
  assert.deepEqual(ui.notes.map((note) => note.steps).flat(), ['android']);

  // The note surfaces in the summary only when the Android lane counts the file as changed (steps: ['android']);
  // under another step's file list it stays silent.
  const file = 'apps/android/app/src/main/kotlin/dev/divehub/android/ui/logbook/LogbookScreen.kt';
  const none = Object.fromEntries(['typecheck', 'lint', 'scripts', 'server', 'web', 'android', 'e2e'].map((step) => [step, []]));
  const planned = planSteps({ ...none, android: [file] });
  assert.equal(planned.notes.length, 1);
  assert.match(planned.notes[0], /Design Consultant/);
  assert.deepEqual(planSteps({ ...none, web: [file] }).notes, []);

  for (const path of ['apps/android/shared/src/commonMain/kotlin/dev/divehub/shared/ApiClient.kt',
    'apps/android/app/src/test/kotlin/dev/divehub/android/ui/logbook/LogbookScreenshotTest.kt',
    'apps/android/app/src/test/screenshots/logbook_light.png']) {
    const plan = planFor([path]);
    assert.equal(plan.android, true, path);
    assert.deepEqual(plan.notes, [], path);
  }
});

test('each step is planned from the files changed since its own green run', () => {
  // The server tests passed after the server change; the browser tests have not passed since before it.
  const plan = planSteps({
    typecheck: ['apps/web/src/DiversPage.tsx'],
    lint: [],
    scripts: [],
    server: [],
    web: ['apps/web/src/DiversPage.tsx'],
    android: [],
    e2e: ['apps/server/src/sites/routes.ts', 'apps/web/src/DiversPage.tsx', 'apps/web/e2e/sites.spec.ts'],
  });
  assert.equal(plan.typecheck, true);
  assert.equal(plan.lint, 'none');
  assert.equal(plan.scripts, false);
  assert.equal(plan.server, 'none');
  assert.equal(plan.web, 'changed');
  assert.equal(plan.e2e, 'some');
  assert.deepEqual([...plan.areas].sort(), ['@divers', '@dives', '@layout', '@sites']);
  assert.deepEqual([...plan.specs], ['sites.spec.ts']);
});

test('a note about running more is given only for the steps it widened', () => {
  const plan = planSteps({ typecheck: [], lint: [], scripts: [], server: ['apps/web/src/api.ts'], web: [], android: [], e2e: [] });
  assert.equal(plan.e2e, 'none');
  assert.deepEqual(plan.notes, []);

  const widened = planSteps({ typecheck: [], lint: [], scripts: [], server: [], web: [], android: [], e2e: ['apps/web/src/api.ts'] });
  assert.equal(widened.e2e, 'some');
  assert.deepEqual(widened.notes, ['apps/web/src/api.ts is shared web code, so the web tests that import it (vitest related) and the @smoke browser tests run']);
});

test('the shared page styles run the page checks and the @smoke tests, not every browser test', () => {
  const plan = planFor(['apps/web/src/pages.css']);
  assert.deepEqual([plan.server, plan.web, plan.e2e], ['none', 'changed', 'some']);
  assert.deepEqual([...plan.specs], ['ui-quality.spec.ts']);
  assert.deepEqual([...plan.areas], [SMOKE]);
});

const EN = 'apps/web/src/i18n/locales/en.json';
const DE = 'apps/web/src/i18n/locales/de.json';
const texts = (groups) => JSON.stringify(groups, null, 2);

test('changed texts count, for the browser tests, as the source files that use their groups', (t) => {
  const repo = repository({
    [EN]: texts({ sites: { title: 'Dive sites' }, divers: { title: 'Divers' }, common: { save: 'Save' } }),
    [DE]: texts({ sites: { title: 'Tauchplätze' }, divers: { title: 'Taucher' }, common: { save: 'Speichern' } }),
    'apps/web/src/SitesPage.tsx': "t('sites.title')",
    'apps/web/src/SitePicker.tsx': 't(`sites.${key}`)',
    'apps/web/src/DiversPage.tsx': "t('divers.title'); t('common.save')",
    // The group's name alone, as in a route or a query key, is not a text.
    'apps/web/src/api.ts': "['sites'] as const; '/sites/'",
  });
  t.after(repo.drop);
  repo.write(DE, texts({ sites: { title: 'Tauchgebiete' }, divers: { title: 'Taucher' }, common: { save: 'Speichern' } }));
  repo.write('apps/web/src/Admin.tsx', 'x');

  const narrowed = forBrowserTests([DE, 'apps/web/src/Admin.tsx'], 'HEAD', snapshot(repo.cwd), repo.cwd);
  assert.deepEqual(narrowed.changed.sort(), ['apps/web/src/Admin.tsx', 'apps/web/src/SitePicker.tsx', 'apps/web/src/SitesPage.tsx']);
  assert.match(narrowed.note, /sites/);
});

test('texts of a group that no source file names stay a change of the texts: ui-quality’s page checks and the @smoke tests', (t) => {
  const repo = repository({ [EN]: texts({ errors: { gone: 'Gone' } }), 'apps/web/src/api.ts': 't(problem.key)' });
  t.after(repo.drop);
  repo.write(EN, texts({ errors: { gone: 'No longer there' } }));

  assert.deepEqual(forBrowserTests([EN], 'HEAD', snapshot(repo.cwd), repo.cwd), { changed: [EN], note: null });
  const plan = planFor([EN]);
  assert.deepEqual([plan.web, plan.e2e, [...plan.specs], [...plan.areas]], ['changed', 'some', ['ui-quality.spec.ts'], [SMOKE]]);
});

test('changed texts add ui-quality and @smoke even when they narrow to a page without UI code; the hook stays quiet', () => {
  const plan = planFor(['apps/web/src/SitesPage.tsx']);
  assert.deepEqual([plan.e2e, [...plan.specs], [...plan.areas].sort()], ['some', [], ['@layout', '@sites']]);
  assert.equal(textsRunUi(plan, [EN, 'apps/web/src/SitesPage.tsx']), true);
  assert.deepEqual([plan.e2e, [...plan.specs], [...plan.areas].sort()], ['some', ['ui-quality.spec.ts'], ['@layout', '@sites', SMOKE]]);

  // Texts beside an unknown path keep the whole browser suite: the text plan never narrows "everything".
  const everything = planFor(['pnpm-lock.yaml']);
  assert.equal(everything.e2e, 'all');
  assert.equal(textsRunUi(everything, [EN]), true);
  assert.equal(everything.e2e, 'all');

  const hookPlan = planFor(['apps/web/src/SitesPage.tsx'], { hook: true });
  assert.equal(textsRunUi(hookPlan, [EN]), false);
  assert.equal(hookPlan.e2e, 'none');
});

test('without changed texts, or without a base to compare them with, the files stay as they are', (t) => {
  const repo = repository({ [EN]: texts({ sites: { title: 'Dive sites' } }), 'apps/web/src/SitesPage.tsx': "t('sites.title')" });
  t.after(repo.drop);
  assert.deepEqual(forBrowserTests(['apps/web/src/Admin.tsx'], 'HEAD', snapshot(repo.cwd), repo.cwd).changed, ['apps/web/src/Admin.tsx']);
  assert.deepEqual(forBrowserTests([EN], null, null, repo.cwd).changed, [EN]);
});

test('the counting base is the candidate with the fewest changed files; a tie keeps the earlier one', () => {
  const green = { from: 'its green run', base: 'g', changed: ['a', 'b'] };
  const main = { from: 'main', base: 'm', changed: ['a'] };
  assert.equal(chooseBase([green, main]), main);
  assert.equal(chooseBase([green, { ...main, changed: ['x', 'y'] }]), green);
  assert.equal(chooseBase([main]), main);
  assert.equal(chooseBase([]), null);
});

test('a branch counts from main when that leaves fewer files than a stale green run', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  repo.git('branch', '-M', 'main');
  assert.match(countingBase('server', snapshot(repo.cwd), repo.cwd).from, /^main \(/, 'on main without a green run: main itself');
  recordGreen('server', snapshot(repo.cwd), repo.cwd);
  assert.match(countingBase('server', snapshot(repo.cwd), repo.cwd).from, /^its green run of /);
  // Main moves on without a green run; a branch leaves it and adds one file.
  repo.write('b.ts', 'b');
  repo.write('c.ts', 'c');
  repo.git('add', '-A');
  repo.git('commit', '--quiet', '-m', 'main moves on');
  repo.git('checkout', '--quiet', '-b', 'topic');
  repo.write('d.ts', 'd');
  const chosen = countingBase('server', snapshot(repo.cwd), repo.cwd);
  assert.match(chosen.from, /^main \(where this branch left it, [0-9a-f]{7,}\)$/);
  assert.deepEqual(chosen.changed, ['d.ts']);
  assert.equal(chosen.base, repo.git('merge-base', 'HEAD', 'main').toString().trim());
});

// Amendment of 2026-10-26: a failed browser run is a base for counting, its failed tests owed.

test('after a failed browser run and a fix, the browser step counts from the failed run with its failed tests owed', (t) => {
  const repo = repository({ 'a.ts': 'a', 'b.ts': 'b' });
  t.after(repo.drop);
  recordGreen('e2e', snapshot(repo.cwd), repo.cwd);
  repo.write('a.ts', 'a2');
  recordFailed('e2e', snapshot(repo.cwd), { ids: ['x'], tests: ['t › one'] }, repo.cwd);
  repo.write('b.ts', 'b2');
  const chosen = countingBase('e2e', snapshot(repo.cwd), repo.cwd);
  assert.deepEqual(chosen.changed, ['b.ts']);
  assert.deepEqual(chosen.owed, ['t › one']);
  assert.match(chosen.from, /^the failed run of .+ \(1 failed test\(s\) owed\)$/);
});

test('only the browser step counts from a failed run', (t) => {
  const repo = repository({ 'a.ts': 'a', 'b.ts': 'b' });
  t.after(repo.drop);
  recordGreen('server', snapshot(repo.cwd), repo.cwd);
  repo.write('a.ts', 'a2');
  recordFailed('e2e', snapshot(repo.cwd), { ids: ['x'], tests: ['t › one'] }, repo.cwd);
  repo.write('b.ts', 'b2');
  const chosen = countingBase('server', snapshot(repo.cwd), repo.cwd);
  assert.deepEqual(chosen.owed, []);
  assert.match(chosen.from, /^its green run of /);
});

test('a failed run loses to a base with fewer changed files and owed tests together', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  recordGreen('e2e', snapshot(repo.cwd), repo.cwd);
  repo.write('a.ts', 'a2');
  recordFailed('e2e', snapshot(repo.cwd), { ids: ['x'], tests: ['t › one', 't › two', 't › three'] }, repo.cwd);
  repo.write('a.ts', 'a');
  const chosen = countingBase('e2e', snapshot(repo.cwd), repo.cwd);
  assert.match(chosen.from, /^its green run of /);
  assert.deepEqual([chosen.changed, chosen.owed], [[], []]);
});

test('a failed run owing several tests wins a tie with the green run: its owed tests count as one unit', (t) => {
  const repo = repository({ 'h.ts': 'h', 'f.ts': 'f' });
  t.after(repo.drop);
  recordGreen('e2e', snapshot(repo.cwd), repo.cwd);
  repo.write('h.ts', 'h2');
  recordFailed('e2e', snapshot(repo.cwd), { ids: ['x'], tests: ['t › one', 't › two', 't › three'] }, repo.cwd);
  repo.write('f.ts', 'f2');
  const chosen = countingBase('e2e', snapshot(repo.cwd), repo.cwd);
  assert.match(chosen.from, /^the failed run of .+ \(3 failed test\(s\) owed\)$/);
  assert.deepEqual([chosen.changed, chosen.owed.length], [['f.ts'], 3]);
});

// Amendment of 2026-10-24: unknown files don't run everything.

test('a one-off script under the server fixtures runs only the server tests that import it, no browser test', () => {
  const plan = planFor(['apps/server/test/fixtures/ssi/site-checks.ts'], { e2eServerLoads: new Set(['apps/server/test/e2e-server.ts']) });
  assert.deepEqual([plan.typecheck, plan.lint, plan.server, plan.web, plan.e2e], [true, 'changed', 'changed', 'none', 'none']);
  assert.deepEqual(plan.notes, []);
});

test('a server test helper the e2e server loads runs the server tests that import it and every browser test', () => {
  const loads = new Set(['apps/server/test/e2e-server.ts', 'apps/server/test/fake-ssi.ts', 'apps/server/test/fixtures/synthetic-dive.ts']);
  for (const path of loads) {
    const plan = planFor([path], { e2eServerLoads: loads });
    assert.deepEqual([plan.server, plan.web, plan.e2e, plan.lint], ['changed', 'none', 'all', 'changed'], path);
  }
  // A fake only the server tests use.
  const fake = planFor(['apps/server/test/fake-ledger-provider.ts'], { e2eServerLoads: loads });
  assert.deepEqual([fake.server, fake.web, fake.e2e], ['changed', 'none', 'none']);
  // Without knowing what the e2e server loads, a helper counts as loaded: when in doubt, run more.
  assert.equal(planFor(['apps/server/test/fixtures/ssi/site-checks.ts']).e2e, 'all');
});

test('the server test setup and fixture data run all server tests; neither runs the web tests', () => {
  const none = { e2eServerLoads: new Set() };
  for (const path of ['apps/server/test/support.ts', 'apps/server/test/global-setup.ts', 'apps/server/test/fixtures/synthetic-dive.fit']) {
    const plan = planFor([path], none);
    assert.deepEqual([plan.server, plan.web], ['all', 'none'], path);
  }
  assert.equal(planFor(['apps/server/test/support.ts'], none).e2e, 'none');
});

test('browser test setup, helpers and fixtures run no browser tests; typecheck and lint run; the review capture runs none', () => {
  for (const path of ['apps/web/e2e/support.ts', 'apps/web/e2e/global-setup.ts', 'apps/web/e2e/prepare.ts',
    'apps/web/e2e/fixtures/main-computer.fit', 'apps/web/e2e/fixtures/mergeable-main.fit', 'apps/web/e2e/fixtures/suunto-d5.json']) {
    const plan = planFor([path]);
    assert.deepEqual([plan.typecheck, plan.lint, plan.server, plan.web, plan.e2e, plan.areas.size], [true, 'changed', 'none', 'none', 'none', 0], path);
    assert.match(plan.notes.map((note) => note.text).join('\n'), /no browser tests run for it; run the tests it is for with pnpm check --tests/, path);
  }
  const capture = planFor(['apps/web/e2e/review-material.capture.ts']);
  assert.deepEqual([capture.typecheck, capture.server, capture.web, capture.e2e], [true, 'none', 'none', 'none']);
  // A spec changed beside a helper still runs itself.
  const both = planFor(['apps/web/e2e/support.ts', 'apps/web/e2e/sites.spec.ts']);
  assert.deepEqual([both.e2e, [...both.specs]], ['some', ['sites.spec.ts']]);
});

test('PR #5 replayed: a change to e2e/support.ts alone plans no browser tests in pnpm check', () => {
  const changed = ['apps/web/e2e/support.ts'];
  const plan = planSteps(Object.fromEntries(['typecheck', 'lint', 'scripts', 'server', 'web', 'android', 'e2e'].map((step) => [step, changed])));
  assert.deepEqual([plan.typecheck, plan.lint, plan.e2e], [true, 'changed', 'none']);
  assert.ok(plan.notes.some((note) => note.includes('apps/web/e2e/support.ts is browser test setup or data')));
});

test('the check scripts run their own tests only; the lint script also lints everything; one-off scripts and licences are quiet', () => {
  for (const path of ['scripts/check.mjs', 'scripts/check-lib.mjs', 'scripts/check-lib.test.mjs', 'scripts/check-run.mjs', 'scripts/check-log.mjs', 'scripts/check-tags.mjs', 'scripts/repomap.mjs', 'scripts/repomap.test.mjs', 'scripts/code-graph.mjs', 'scripts/code-graph.test.mjs', 'scripts/release-tag.mjs', 'scripts/release-tag.test.mjs', 'scripts/android-version-code.mjs', 'scripts/android-version-code.test.mjs', 'scripts/generate-android-api.test.mjs', 'scripts/license-scan.mjs', 'scripts/license-scan.test.mjs', 'scripts/doctor.mjs', 'scripts/doctor-lib.mjs', 'scripts/doctor-lib.test.mjs']) {
    const plan = planFor([path]);
    assert.deepEqual([plan.scripts, plan.typecheck, plan.lint, plan.server, plan.web, plan.e2e], [true, false, 'none', 'none', 'none', 'none'], path);
  }
  const lintScript = planFor(['scripts/check-lint.mjs']);
  assert.deepEqual([lintScript.scripts, lintScript.lint, lintScript.server, lintScript.e2e], [true, 'all', 'none', 'none']);
  assert.deepEqual(planFor(['scripts/fit-compressibility.mjs', 'LICENSE', 'NOTICE', '.gitattributes']), planFor([]));
});

test('a failed browser step that looks like the environment names pnpm check:env web', () => {
  assert.equal(doctorArea("browserType.launch: Executable doesn't exist at /ms-playwright/chromium-1243/chrome"), 'web');
  assert.equal(doctorArea('Host system is missing dependencies to run browsers.'), 'web');
  assert.equal(doctorArea('error while loading shared libraries: libglib-2.0.so.0'), 'web');
  assert.equal(doctorArea('page.goto: Timeout 30000ms exceeded'), null);
});

test('a stale repo map stops the check except on a CI push to main, whose repo-map workflow rebuilds it', () => {
  assert.equal(repoMapBlocks(REPO_MAP_STALE, {}), true);
  assert.equal(repoMapBlocks(REPO_MAP_STALE, { CI: 'true', GITHUB_REF: 'refs/pull/7/merge' }), true);
  assert.equal(repoMapBlocks(REPO_MAP_STALE, { CI: 'true', GITHUB_REF: 'refs/heads/main' }), false);
  // A crash or a missing dependency is never excused, not even on main.
  assert.equal(repoMapBlocks(1, { CI: 'true', GITHUB_REF: 'refs/heads/main' }), true);
  assert.equal(repoMapBlocks(1, {}), true);
  assert.equal(repoMapBlocks(0, { CI: 'true', GITHUB_REF: 'refs/heads/main' }), false);
  assert.equal(repoMapBlocks(0, {}), false);
});

test('the check lock is host-wide: one directory per user and machine, not per clone', () => {
  const home = join('home', 'someone');
  assert.equal(checkLockDir({}, home), join(home, '.divehub', 'check'));
  assert.equal(checkLockPath({}, home), join(home, '.divehub', 'check', 'check.lock'));
  // CHECK_LOCK_DIR overrides the default, for a machine that wants the lock elsewhere.
  assert.equal(checkLockDir({ CHECK_LOCK_DIR: join('var', 'locks') }, home), resolve(join('var', 'locks')));
  assert.equal(checkLockPath({ CHECK_LOCK_DIR: join('var', 'locks') }, home), join(resolve(join('var', 'locks')), 'check.lock'));
  // The path never looks at a repository: every clone and worktree of the user takes the same lock.
  assert.equal(checkLockPath({ GIT_DIR: join('some', 'clone', '.git') }, home), checkLockPath({ GIT_DIR: join('other', 'clone', '.git') }, home));
});

test('the dive number pages run the areas that show them', () => {
  for (const path of ['apps/web/src/NumberChain.tsx', 'apps/web/src/ProviderDiveNumbers.tsx']) {
    const plan = planFor([path]);
    assert.deepEqual([plan.web, plan.e2e, [...plan.areas].sort()], ['changed', 'some', ['@account', '@dives', '@layout']], path);
  }
});

test('golden vectors run both the server kernels and the Android port', () => {
  const plan = planFor(['packages/test-vectors/planning/ndl.json']);
  assert.deepEqual([plan.server, plan.android, plan.web, plan.e2e], ['all', true, 'none', 'none']);
  assert.deepEqual(plan.notes.map((note) => note.steps).flat(), ['server', 'android']);
});

test('packages, the lockfile and configuration still run everything, but only their own Android triggers run the Android lane', () => {
  for (const path of ['package.json', 'pnpm-lock.yaml', 'apps/web/vite.config.ts', 'apps/server/tsconfig.json', 'packages/api-client/src/index.ts']) {
    const plan = planFor([path]);
    assert.deepEqual([plan.server, plan.web, plan.android, plan.e2e], ['all', 'all', false, 'all'], path);
  }
});

test('planSteps passes on what the e2e server loads', () => {
  const plan = planSteps({ typecheck: [], lint: [], scripts: [], server: [], web: [], android: [], e2e: ['apps/server/test/fixtures/ssi/site-checks.ts'] }, { e2eServerLoads: new Set() });
  assert.equal(plan.e2e, 'none');
});

test('what the e2e server loads: its own file and the test files it imports, followed through their imports', (t) => {
  const repo = repository({
    'apps/server/test/e2e-server.ts': "import { a } from '../src/app.js';\nimport { createFakeSsi } from './fake-ssi.js';\nimport { makeSyntheticDive } from './fixtures/synthetic-dive.js';",
    'apps/server/test/fake-ssi.ts': "import type { X } from './fixtures/ssi-shapes.js';",
    'apps/server/test/fixtures/ssi-shapes.ts': 'export type X = 1;',
    'apps/server/test/fixtures/synthetic-dive.ts': "import { y } from '@garmin/fitsdk';",
    'apps/server/test/fake-ledger-provider.ts': "import { z } from './fixtures/other.js';",
    'apps/server/test/fixtures/other.ts': '',
  });
  t.after(repo.drop);
  assert.deepEqual([...e2eServerLoads(repo.cwd)].sort(), ['apps/server/test/e2e-server.ts', 'apps/server/test/fake-ssi.ts', 'apps/server/test/fixtures/ssi-shapes.ts', 'apps/server/test/fixtures/synthetic-dive.ts']);
});

// Amendment of 2026-10-24: one ui-quality variant in pnpm check.

test('the other ui-quality variants run in pnpm check only when texts, shared styles or shared UI changed', () => {
  assert.deepEqual(variantsRun(['apps/web/src/SitesPage.tsx', 'apps/server/src/sites/routes.ts', 'apps/web/e2e/sites.spec.ts']), { run: false, why: null });
  for (const path of ['apps/web/src/i18n/locales/de.json', 'apps/web/src/i18n/index.ts', 'apps/web/src/ui/Button.tsx', 'apps/web/src/design/tokens.css',
    'apps/web/src/App.tsx', 'apps/web/src/pages.css', 'apps/web/src/main.tsx']) {
    const verdict = variantsRun(['apps/web/src/SitesPage.tsx', path]);
    assert.equal(verdict.run, true, path);
    assert.match(verdict.why, new RegExp(path.replace(/[./]/g, '\\$&')));
  }
});

test('what the browser tests leave out: in pnpm check the full-only tests, the other variants and ui-quality unless it is planned', () => {
  assert.equal(browserGrepInvert({ full: true, variants: false }), null);
  assert.equal(browserGrepInvert({ full: false, variants: true }), FULL_ONLY);
  assert.equal(browserGrepInvert({ full: false, variants: false }), `${FULL_ONLY}|${VARIANTS}`);
  assert.equal(browserGrepInvert({ full: false, variants: false, uiQuality: false }), `${FULL_ONLY}|${VARIANTS}|ui-quality\\.spec\\.ts`);
  assert.equal(browserGrepInvert({ full: false, variants: true, uiQuality: false }), `${FULL_ONLY}|ui-quality\\.spec\\.ts`);
});

test('a server domain or a page change plans no ui-quality; shared UI, styles and texts do', () => {
  for (const path of ['apps/server/src/dives/dive-service.ts', 'apps/web/src/SitesPage.tsx']) {
    assert.equal(planFor([path]).specs.has('ui-quality.spec.ts'), false, path);
  }
  for (const path of ['apps/web/src/App.tsx', 'apps/web/src/pages.css', 'apps/web/src/i18n/locales/en.json']) {
    assert.equal(planFor([path]).specs.has('ui-quality.spec.ts'), true, path);
  }
});

// Leftovers of the review of the amendment "main counts as green".

test('main and origin/main at the same merge base are one candidate', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  repo.git('branch', '-M', 'main');
  repo.git('update-ref', 'refs/remotes/origin/main', 'HEAD');
  assert.equal(baseCandidates('server', repo.cwd).length, 1);
});

test('on main itself the base is named "main (<sha>)", not where a branch left it', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  repo.git('branch', '-M', 'main');
  assert.match(countingBase('server', snapshot(repo.cwd), repo.cwd).from, /^main \([0-9a-f]{7}\)$/);
});

test('without main and without a green run the base is the last commit', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  repo.git('branch', '-M', 'trunk');
  repo.write('b.ts', 'b');
  const chosen = countingBase('server', snapshot(repo.cwd), repo.cwd);
  assert.deepEqual([chosen.base, chosen.changed], ['HEAD', ['b.ts']]);
  assert.match(chosen.from, /last commit/);
});

test('a main without common history is skipped, not a crash', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  repo.git('branch', '-M', 'trunk');
  repo.git('checkout', '--quiet', '--orphan', 'main');
  repo.git('commit', '--quiet', '-m', 'unrelated');
  repo.git('checkout', '--quiet', 'trunk');
  assert.deepEqual(baseCandidates('server', repo.cwd), []);
  assert.equal(countingBase('server', snapshot(repo.cwd), repo.cwd).base, 'HEAD');
});

// Amendment of 2026-10-24: a passing --failed renews the browser record.

test('a failed browser run is kept with its snapshot and its failed tests, and can be cleared', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  assert.equal(failedRun('e2e', repo.cwd), null);
  const tree = snapshot(repo.cwd);
  recordFailed('e2e', tree, { ids: ['b-id', 'a-id'], tests: [] }, repo.cwd);
  const { base, at, ...rest } = failedRun('e2e', repo.cwd);
  assert.deepEqual(rest, { tree, failedTests: ['a-id', 'b-id'], owed: [] });
  assert.match(base, /^[0-9a-f]{40}$/);
  assert.match(at, /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/);
  clearFailed('e2e', repo.cwd);
  assert.equal(failedRun('e2e', repo.cwd), null);
  clearFailed('e2e', repo.cwd); // clearing twice is fine
});

test('a failed browser run keeps its failed tests by id and by title, and an old record still reads', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  const tree = snapshot(repo.cwd);
  const line = 'ui-quality.spec.ts › English, light, desktop › Divers, a diver’s certifications';
  const odd = "tools.spec.ts › 16 % of the “Shark’s” sites: it's \"quoted\"";
  recordFailed('e2e', tree, { ids: ['b-id', 'a-id'], tests: [odd, line] }, repo.cwd);
  const { base, at, ...rest } = failedRun('e2e', repo.cwd);
  assert.deepEqual(rest, { tree, failedTests: ['a-id', 'b-id'], owed: [line, odd].sort() });
  assert.match(base, /^[0-9a-f]{40}$/);
  assert.match(at, /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/);
  // A record from before the titles: a bare list of ids.
  const old = repo.git('-c', 'user.name=x', '-c', 'user.email=x@x', 'commit-tree', tree, '-m', 'e2e: failed\n\n["a-id"]').toString().trim();
  repo.git('update-ref', 'refs/worktree/check/failed-e2e', old);
  assert.deepEqual(failedRun('e2e', repo.cwd)?.failedTests, ['a-id']);
  assert.deepEqual(failedRun('e2e', repo.cwd)?.owed, []);
});

test('the failed tests of a report are named as test-list lines, curly quotes and all', () => {
  const result = (status) => ({ tests: [{ results: [{ status }] }] });
  const report = {
    suites: [{
      title: 'ui-quality.spec.ts',
      file: 'ui-quality.spec.ts',
      suites: [{
        title: 'English, light, desktop',
        specs: [
          { file: 'ui-quality.spec.ts', title: 'Divers, a diver’s certifications', ...result('passed') },
          { file: 'ui-quality.spec.ts', title: 'Dive 100% of the “Shark’s” sites', ...result('failed') },
          { file: 'ui-quality.spec.ts', title: 'Equipment: the \'list\'', ...result('timedOut') },
        ],
      }],
    }],
  };
  assert.deepEqual(failedTestsFromReport(report), [
    'ui-quality.spec.ts › English, light, desktop › Dive 100% of the “Shark’s” sites',
    "ui-quality.spec.ts › English, light, desktop › Equipment: the 'list'",
  ]);
});

test('the flaky tests of a report passed on a retry, with the attempts before it', () => {
  const attempt = (status, retry, message) => ({ status, retry, duration: 100, error: message ? { message } : undefined });
  const test = (status, results) => ({ status, results });
  const report = {
    stats: { expected: 2, unexpected: 0, flaky: 2, skipped: 0 },
    suites: [{
      title: 'ui-quality.spec.ts',
      file: 'ui-quality.spec.ts',
      suites: [{
        title: 'English, light, desktop',
        specs: [
          { file: 'ui-quality.spec.ts', title: 'Divers, a diver’s certifications', tests: [test('flaky', [attempt('failed', 0, 'expect(locator).toBeVisible()\n\nLocator: …'), attempt('passed', 1)])] },
          { file: 'ui-quality.spec.ts', title: 'Sites', tests: [test('expected', [attempt('passed', 0)])] },
          { file: 'ui-quality.spec.ts', title: 'Equipment', tests: [test('flaky', [attempt('timedOut', 0), attempt('failed', 1, 'expect(page).toHaveTitle()\n\nExpected: …'), attempt('passed', 2)])] },
        ],
      }],
    }],
  };
  assert.deepEqual(flakyTestsFromReport(report), [
    { line: 'ui-quality.spec.ts › English, light, desktop › Divers, a diver’s certifications', passedOnAttempt: 2, failures: ['failed: expect(locator).toBeVisible()'] },
    { line: 'ui-quality.spec.ts › English, light, desktop › Equipment', passedOnAttempt: 3, failures: ['timedOut', 'failed: expect(page).toHaveTitle()'] },
  ]);
});

test('a failed browser step keeps only failures Playwright wrote during it, and none when it may have stopped early', () => {
  const lastRun = { status: 'failed', failedTests: ['a'] };
  assert.deepEqual(keptFailures({ lastRun, writtenAt: 2000, startedAt: 1000, stopsEarly: false }), { failedTests: ['a'], why: null });
  // The server didn't start or the setup crashed: the file is from an earlier run.
  assert.equal(keptFailures({ lastRun, writtenAt: 500, startedAt: 1000, stopsEarly: false }).failedTests, null);
  assert.match(keptFailures({ lastRun, writtenAt: 500, startedAt: 1000, stopsEarly: false }).why, /earlier/);
  assert.equal(keptFailures({ lastRun: null, writtenAt: null, startedAt: 1000, stopsEarly: false }).failedTests, null);
  assert.equal(keptFailures({ lastRun: { status: 'interrupted', failedTests: ['a'] }, writtenAt: 2000, startedAt: 1000, stopsEarly: false }).failedTests, null);
  assert.equal(keptFailures({ lastRun: { status: 'failed', failedTests: [] }, writtenAt: 2000, startedAt: 1000, stopsEarly: false }).failedTests, null);
  // With maxFailures Playwright stops early: the tests it never ran are in no list.
  assert.equal(keptFailures({ lastRun, writtenAt: 2000, startedAt: 1000, stopsEarly: true }).failedTests, null);
});

test('data files under the server tests run every browser test (the e2e server reads some by path)', () => {
  const plan = planFor(['apps/server/test/fixtures/synthetic-dive.fit'], { e2eServerLoads: new Set() });
  assert.deepEqual([plan.server, plan.e2e], ['all', 'all']);
});

test('what the e2e server loads follows imports without an extension and of a folder index', (t) => {
  const repo = repository({
    'apps/server/test/e2e-server.ts': "import { a } from './helpers';\nimport { b } from './seeds';",
    'apps/server/test/helpers.ts': '',
    'apps/server/test/seeds/index.ts': '',
  });
  t.after(repo.drop);
  assert.deepEqual([...e2eServerLoads(repo.cwd)].sort(), ['apps/server/test/e2e-server.ts', 'apps/server/test/helpers.ts', 'apps/server/test/seeds/index.ts']);
});

test('a passing --failed records the browser step green only on the same snapshot and the same failed tests', () => {
  const kept = { tree: 't1', failedTests: ['a', 'b'] };
  assert.equal(failedRerunRenews(kept, 't1', ['b', 'a']).renews, true);
  assert.equal(failedRerunRenews(kept, 't2', ['a', 'b']).renews, false);
  assert.match(failedRerunRenews(kept, 't2', ['a', 'b']).why, /changed/);
  // Playwright ran by hand in between: its last run is not the check's.
  assert.equal(failedRerunRenews(kept, 't1', ['c']).renews, false);
  assert.equal(failedRerunRenews(null, 't1', ['a']).renews, false);
});

test('a Playwright listing becomes test-list lines', () => {
  const stdout = [
    'Listing tests:',
    '  [e2e] › ui-quality.spec.ts:91:5 › English, light, desktop › logbook @dives',
    '  [e2e] › weighting.spec.ts:12:1 › adds suit, lead and how it felt’s 100% “x” @a @b',
    'Total: 2 tests in 1 file',
    '',
  ].join('\n');
  assert.deepEqual(listedTests(stdout), [
    'ui-quality.spec.ts › English, light, desktop › logbook',
    'weighting.spec.ts › adds suit, lead and how it felt’s 100% “x”',
  ]);
});

test('the test list is the planned tests plus the owed ones that still exist', () => {
  const all = ['a', 'b', 'c', 'd'];
  assert.deepEqual(browserTestList({ all, planned: ['b'], owed: ['d', 'gone'] }), { lines: ['b', 'd'], dropped: ['gone'], left: 0 });
  assert.deepEqual(browserTestList({ all, planned: ['b', 'd'], owed: ['d'] }), { lines: ['b', 'd'], dropped: [], left: 0 });
});

// Amendment of 2026-10-26 (no second run): tests run by hand count.

const spec = (file, title, tags, ...statuses) => ({ file, title, tags, tests: statuses.map((status) => ({ results: [{ status }] })) });

test('a report names each test with its line, file, tags and whether it passed', () => {
  const report = { suites: [{ title: 'sites.spec.ts', file: 'sites.spec.ts', suites: [{ title: 'Sites', specs: [
    spec('sites.spec.ts', 'adds a “Shark’s” site', ['sites'], 'passed'),
    spec('sites.spec.ts', 'fails', ['sites', 'layout'], 'failed'),
    spec('sites.spec.ts', 'times out', ['sites'], 'timedOut'),
    spec('sites.spec.ts', 'is skipped', ['sites'], 'skipped'),
    spec('sites.spec.ts', 'has no tags', undefined, 'passed'),
  ] }] }] };
  assert.deepEqual(reportedTests(report), [
    { line: 'sites.spec.ts › Sites › adds a “Shark’s” site', file: 'sites.spec.ts', tags: ['@sites'], status: 'passed' },
    { line: 'sites.spec.ts › Sites › fails', file: 'sites.spec.ts', tags: ['@sites', '@layout'], status: 'failed' },
    { line: 'sites.spec.ts › Sites › times out', file: 'sites.spec.ts', tags: ['@sites'], status: 'failed' },
    { line: 'sites.spec.ts › Sites › is skipped', file: 'sites.spec.ts', tags: ['@sites'], status: 'skipped' },
    { line: 'sites.spec.ts › Sites › has no tags', file: 'sites.spec.ts', tags: [], status: 'passed' },
  ]);
});

test('the passed-tests record keeps its snapshot and tests, odd titles and all, and can be cleared', (t) => {
  const repo = repository({ 'a.ts': 'a' });
  t.after(repo.drop);
  assert.equal(passedRun(repo.cwd), null);
  const tree = snapshot(repo.cwd);
  const odd = { line: "tools.spec.ts › 16 % of the “Shark’s” sites: it's \"quoted\"", file: 'tools.spec.ts', tags: ['@tools'] };
  const plain = { line: 'a.spec.ts › one', file: 'a.spec.ts', tags: [] };
  recordPassed(tree, [odd, plain], repo.cwd);
  const { base, at, ...rest } = passedRun(repo.cwd);
  assert.deepEqual(rest, { tree, tests: [plain, odd] });
  assert.match(at, /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/);
  clearPassed(repo.cwd);
  assert.equal(passedRun(repo.cwd), null);
  clearPassed(repo.cwd);
});

test('a recorded test stays passed until the map reaches it: every test, its spec or one of its areas', () => {
  const sites = { line: 'sites.spec.ts › adds', file: 'sites.spec.ts', tags: ['@sites'] };
  const tools = { line: 'tools.spec.ts › plans', file: 'tools.spec.ts', tags: ['@tools'] };
  const untagged = { line: 'misc.spec.ts › x', file: 'misc.spec.ts', tags: [] };
  const all = [sites, tools, untagged];
  assert.deepEqual(stillPassed(all, planFor([])), all);
  assert.deepEqual(stillPassed(all, planFor(['apps/web/e2e/support.ts'])), all);
  assert.deepEqual(stillPassed(all, planFor(['apps/web/src/SitesPage.tsx'])), [tools, untagged]);
  assert.deepEqual(stillPassed(all, planFor(['apps/web/e2e/tools.spec.ts'])), [sites, untagged]);
  assert.deepEqual(stillPassed(all, planFor(['package.json'])), []);
});

test('passes recorded on an earlier snapshot carry over unless a change reaches them', (t) => {
  const repo = repository({ 'apps/web/src/SitesPage.tsx': 'a', 'apps/web/src/ToolsPage.tsx': 't' });
  t.after(repo.drop);
  const sites = { line: 'sites.spec.ts › adds', file: 'sites.spec.ts', tags: ['@sites'] };
  const tools = { line: 'tools.spec.ts › plans', file: 'tools.spec.ts', tags: ['@tools'] };
  recordPassed(snapshot(repo.cwd), [sites, tools], repo.cwd);
  repo.write('apps/web/src/SitesPage.tsx', 'b');
  const now = passedSince(snapshot(repo.cwd), repo.cwd);
  assert.deepEqual(now.tests, [tools]);
  const reported = [{ ...sites, status: 'passed' }, { line: 'tools.spec.ts › plans', file: 'tools.spec.ts', tags: ['@tools'], status: 'failed' }];
  assert.deepEqual(carryPassed(now.tests, reported), [sites]);
  const empty = repository({ 'x': 'x' });
  t.after(empty.drop);
  assert.equal(passedSince(snapshot(empty.cwd), empty.cwd), null);
});

test('a changed text reaches hand-passed @smoke and ui-quality tests, which the texts plan adds', (t) => {
  const repo = repository({
    [EN]: texts({ sites: { title: 'Dive sites' } }),
    'apps/web/src/SitesPage.tsx': "t('sites.title')",
  });
  t.after(repo.drop);
  const sitesTest = { line: 'sites.spec.ts › adds', file: 'sites.spec.ts', tags: ['@sites'] };
  const smokeTest = { line: 'auth.spec.ts › signs up', file: 'auth.spec.ts', tags: ['@account', SMOKE] };
  const uiQualityTest = { line: 'ui-quality.spec.ts › logbook', file: 'ui-quality.spec.ts', tags: ['@dives'] };
  recordPassed(snapshot(repo.cwd), [sitesTest, smokeTest, uiQualityTest], repo.cwd);
  repo.write(EN, texts({ sites: { title: 'Dive Sites Now' } }));
  const now = passedSince(snapshot(repo.cwd), repo.cwd);
  assert.deepEqual(now.tests, []);
});

test('the browser test list leaves out credited tests, and a credited test is never added by itself', () => {
  const all = ['a › 1', 'a › 2', 'b › 1', 'c › 1'];
  assert.deepEqual(browserTestList({ all, planned: ['a › 1', 'a › 2'], owed: ['b › 1', 'gone › 1'], credited: ['a › 2', 'b › 1', 'c › 1', 'gone › 2'] }),
    { lines: ['a › 1'], dropped: ['gone › 1'], left: 2 });
  assert.deepEqual(browserTestList({ all, planned: ['a › 1'], owed: [] }), { lines: ['a › 1'], dropped: [], left: 0 });
});

test('--tests takes everything after it as the filter, and refuses other modes or an empty filter', () => {
  assert.deepEqual(testsFilter(['--tests', 'sites.spec.ts:12', '--grep', '@sites|@layout']), { filter: ['sites.spec.ts:12', '--grep', '@sites|@layout'] });
  assert.match(testsFilter(['--tests']).error, /name the browser tests to run/);
  assert.match(testsFilter(['--dry', '--tests', 'a.spec.ts']).error, /--tests can't be combined with --dry/);
  assert.match(testsFilter(['--failed', '--tests', 'a.spec.ts']).error, /--failed/);
});

test('a filter reaches the fallback shell quoted for the platform, or is refused where cmd.exe would change it', () => {
  const filter = ['sites.spec.ts:12', '--grep', '@sites|@layout', 'a b', ''];
  assert.deepEqual(shellArgs(filter, 'win32'), { command: 'sites.spec.ts:12 --grep "@sites|@layout" "a b" ""' });
  assert.match(shellArgs(['--grep', 'a "b|c"'], 'win32').error, /can't be passed through cmd\.exe/);
  assert.match(shellArgs(['--grep', '100%'], 'win32').error, /can't be passed through cmd\.exe/);
  assert.deepEqual(shellArgs(filter, 'linux'), { command: "'sites.spec.ts:12' '--grep' '@sites|@layout' 'a b' ''" });
  assert.deepEqual(shellArgs(['--grep', "it's (a|b);$x*"], 'linux'), { command: "'--grep' 'it'\\''s (a|b);$x*'" });
});

test('--tests records only from a report written during its run', () => {
  const report = { suites: [{ title: 'a.spec.ts', file: 'a.spec.ts', specs: [spec('a.spec.ts', 'one', ['tools'], 'passed')] }] };
  assert.equal(passedToRecord({ report, writtenAt: 2000, startedAt: 1000 }).reported.length, 1);
  assert.equal(passedToRecord({ report, writtenAt: 500, startedAt: 1000 }).reported, null);
  assert.match(passedToRecord({ report: null, writtenAt: null, startedAt: 1000 }).why, /earlier run/);
});

test('NODE_ENV=production is unset for the tests, as in CI; any other value stays', () => {
  const production = { NODE_ENV: 'production', PATH: '/bin' };
  assert.equal(unsetProductionNodeEnv(production), true);
  assert.deepEqual(production, { PATH: '/bin' });
  const chosen = { NODE_ENV: 'test' };
  assert.equal(unsetProductionNodeEnv(chosen), false);
  assert.deepEqual(chosen, { NODE_ENV: 'test' });
  assert.equal(unsetProductionNodeEnv({}), false);
});

test('--only names the steps one CI job runs; an empty or unknown step is refused', () => {
  assert.deepEqual(onlySteps(['--only', 'typecheck,server,web']), { only: new Set(['typecheck', 'server', 'web']) });
  assert.deepEqual(onlySteps([]), { only: null });
  assert.match(onlySteps(['--only']).error, /name at least one/);
  assert.match(onlySteps(['--only', 'typecheck,nope']).error, /unknown step\(s\) nope/);
});

test('--shard reads a current/total shard for Playwright and refuses what it would reject', () => {
  assert.deepEqual(shardArg(['--shard', '2/4']).shard, { current: 2, total: 4, text: '2/4' });
  assert.deepEqual(shardArg([]), { shard: null });
  assert.match(shardArg(['--shard', '4']).error, /current\/total/);
  assert.match(shardArg(['--shard', '0/4']).error, /current must be 1\.\.total/);
  assert.match(shardArg(['--shard', '5/4']).error, /current must be 1\.\.total/);
});

test('the pull request tier adds @smoke to a selected plan, and leaves an "all" plan alone', () => {
  const page = planFor(['apps/web/src/SitesPage.tsx']);
  assert.equal(page.areas.has(SMOKE), false);
  addSmoke(page);
  assert.equal(page.e2e, 'some');
  assert.equal(page.areas.has(SMOKE), true);
  const docs = addSmoke(planFor(['docs/index.md']));
  assert.equal(docs.e2e, 'some');
  assert.deepEqual([...docs.areas], [SMOKE]);
  assert.equal(addSmoke(fullPlan()).e2e, 'all');
});
