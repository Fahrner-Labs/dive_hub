// Tests of the Android lane: the --review mode that collects the goldens for the design critique gate (FAH-359) and
// the kit gate that fails on raw Material components and literals in screens (G1).
// Run with: node --test scripts/
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { test } from 'node:test';
import { GATE_BASELINE, checkKitGate, gateProblems, parseReviewArgs, readKitRegistry, reviewGoldens, scanKitGate } from './check-android.mjs';
import { withoutRepoEnv } from './check-lib.mjs';

/** A folder holding `files` (path → content), removed after the test. */
function fixture(t, files) {
  const root = mkdtempSync(join(tmpdir(), 'check-android-'));
  t.after(() => rmSync(root, { recursive: true, force: true }));
  for (const [path, content] of Object.entries(files)) {
    mkdirSync(dirname(join(root, path)), { recursive: true });
    writeFileSync(join(root, path), content);
  }
  return root;
}

/** A fixture git repository with one commit holding `files`. */
function repository(t, files) {
  const root = fixture(t, files);
  const git = (...args) => execFileSync('git', ['-c', 'user.name=Test', '-c', 'user.email=test@example.com', ...args], {
    cwd: root,
    env: withoutRepoEnv(),
    encoding: 'utf8',
    stdio: 'pipe',
  });
  git('init', '--quiet');
  git('add', '-A');
  git('commit', '--quiet', '-m', 'first');
  return { root, git };
}

test('--review copies the goldens into the review output, sorted, filtered when asked', (t) => {
  const root = fixture(t, {
    'apps/android/app/src/test/screenshots/logbook_light.png': 'a',
    'apps/android/app/src/test/screenshots/logbook_dark.png': 'b',
    'apps/android/app/src/test/screenshots/dive_detail.png': 'c',
    // Left over from an earlier run: must not survive into this one.
    'apps/android/review-output/stale.png': 'old',
  });

  const all = reviewGoldens({ root });
  assert.deepEqual(all.copied, [
    'apps/android/review-output/dive_detail.png',
    'apps/android/review-output/logbook_dark.png',
    'apps/android/review-output/logbook_light.png',
  ]);
  assert.equal(all.outDir, 'apps/android/review-output');
  assert.equal(readFileSync(join(root, all.copied[2]), 'utf8'), 'a');
  assert.equal(existsSync(join(root, 'apps/android/review-output/stale.png')), false);

  const filtered = reviewGoldens({ root, filter: 'logbook' });
  assert.deepEqual(filtered.copied, ['apps/android/review-output/logbook_dark.png', 'apps/android/review-output/logbook_light.png']);
  // A filtered run clears what the unfiltered one left: nothing stale is critiqued.
  assert.equal(existsSync(join(root, 'apps/android/review-output/dive_detail.png')), false);
});

test('--review with no goldens, or none matching, copies nothing', (t) => {
  const empty = fixture(t, {});
  assert.deepEqual(reviewGoldens({ root: empty }).copied, []);

  const root = fixture(t, { 'apps/android/app/src/test/screenshots/dive_detail.png': 'c' });
  assert.deepEqual(reviewGoldens({ root, filter: 'logbook' }).copied, []);
});

test('--review arguments: nothing or --filter <name part>, everything else an error', () => {
  assert.deepEqual(parseReviewArgs([]), { filter: undefined });
  assert.deepEqual(parseReviewArgs(['--filter', 'logbook']), { filter: 'logbook' });

  for (const args of [
    ['--bogus'],
    ['logbook'],
    ['--filter'],
    // An empty value, as from an unset shell variable, is not a name part either.
    ['--filter', ''],
    ['--filter', '  '],
    // A `--`-prefixed value is a mistyped option, not a name part.
    ['--filter', '--bogus'],
    // Leftovers never pass silently.
    ['--filter', 'logbook', 'junk'],
    ['--review'],
  ]) {
    assert.match(parseReviewArgs(args).error, /.+/u, JSON.stringify(args));
  }
});

const UI = 'apps/android/app/src/main/kotlin/dev/divehub/android/ui';
const REGISTRY = {
  root: UI,
  exclude: ['components/', 'Theme.kt'],
  rules: [
    { id: 'literal-colour', match: 'Color\\(0x', kit: 'Theme.kt colour token' },
    { id: 'literal-font-family', match: '\\bfontFamily\\s*=|\\bFontFamily\\(', kit: 'DiveHubFont', allow: ['Type.kt'] },
    { id: 'material-icon', match: '\\bIcons\\.', kit: 'DiveHubIcon' },
    { id: 'material-button', import: 'androidx.compose.material3.Button', kit: 'Button' },
    { id: 'material-text-button', import: 'androidx.compose.material3.TextButton', kit: 'Button' },
  ],
};
const SCREEN = `${UI}/screen/New.kt`;
const baselineOf = (rows) => JSON.stringify(Object.fromEntries(rows.map(([path, rule, count]) => [path, { [rule]: { count } }])));

test('the checked-in kit registry holds the rows for the kit components merged so far', () => {
  const registry = readKitRegistry();
  assert.equal(registry.root, UI);
  assert.deepEqual(registry.exclude, ['components/', 'Theme.kt']);
  const rows = Object.fromEntries(registry.rules.map((rule) => [rule.id, rule]));
  assert.deepEqual(Object.keys(rows).sort(), ['literal-colour', 'literal-font-family', 'material-button', 'material-icon', 'material-text-button']);
  assert.equal(rows['literal-colour'].kit, 'Theme.kt colour token');
  assert.equal(rows['literal-font-family'].kit, 'DiveHubFont');
  assert.deepEqual(rows['literal-font-family'].allow, ['Type.kt']);
  assert.equal(rows['material-icon'].kit, 'DiveHubIcon');
  assert.equal(rows['material-button'].import, 'androidx.compose.material3.Button');
  assert.equal(rows['material-button'].kit, 'Button');
  assert.equal(rows['material-text-button'].import, 'androidx.compose.material3.TextButton');
  assert.equal(rows['material-text-button'].kit, 'Button');
});

test('the kit gate scans screens: literals, icons and raw Material buttons, not the kit Button or excluded files', (t) => {
  const root = fixture(t, {
    [`${UI}/screen/Raw.kt`]: [
      'package screen',
      '',
      'import androidx.compose.material3.Button',
      'import androidx.compose.material3.TextButton',
      '',
      'val colour = Color(0xFF112233)',
      'val family = FontFamily(Font(R.font.poppins_regular))',
      'val style = TextStyle(fontFamily = family)',
      'val icon = Icons.Filled.Add',
      'fun f() {',
      '    Button(onClick = {})',
      '    TextButton(onClick = {})',
      '    TextButton(onClick = {})',
      '    androidx.compose.material3.TextButton(onClick = {})',
      '}',
    ].join('\n'),
    [`${UI}/screen/Kit.kt`]: [
      'package screen',
      'import dev.divehub.android.ui.components.Button',
      'fun g() {',
      '    Button(onClick = {})',
      '    // TextButton(onClick = {}) from the old screen',
      '    val role = Role.Button',
      '}',
    ].join('\n'),
    [`${UI}/screen/Unused.kt`]: 'import androidx.compose.material3.TextButton\n',
    [`${UI}/screen/Fqn.kt`]: 'fun f() { androidx.compose.material3.TextButton(onClick = {}) }\n',
    [`${UI}/screen/Alias.kt`]: [
      'import androidx.compose.material3.Button as MaterialButton',
      'fun f() { MaterialButton(onClick = {}) }',
    ].join('\n'),
    [`${UI}/Type.kt`]: [
      'val DiveHubFont = FontFamily(Font(R.font.poppins_regular))',
      'val style = TextStyle(fontFamily = DiveHubFont)',
      'val colour = Color(0xFF000000)',
    ].join('\n'),
    [`${UI}/Theme.kt`]: 'val colour = Color(0xFFFFFFFF)\n',
    [`${UI}/components/Button.kt`]: 'import androidx.compose.material3.TextButton\nval colour = Color(0xFF000000)\n',
  });

  const { counts, violations } = scanKitGate({ root, registry: readKitRegistry() });
  assert.deepEqual(counts, {
    [`${UI}/Type.kt`]: { 'literal-colour': 1 },
    [`${UI}/screen/Alias.kt`]: { 'material-button': 1 },
    [`${UI}/screen/Fqn.kt`]: { 'material-text-button': 1 },
    [`${UI}/screen/Raw.kt`]: {
      'literal-colour': 1,
      'literal-font-family': 2,
      'material-icon': 1,
      'material-button': 1,
      'material-text-button': 3,
    },
    [`${UI}/screen/Unused.kt`]: { 'material-text-button': 1 },
  });
  const lines = (path, id) => violations.filter((v) => v.path === path && v.rule.id === id).map((v) => v.line);
  assert.deepEqual(lines(`${UI}/screen/Raw.kt`, 'literal-colour'), [6]);
  assert.deepEqual(lines(`${UI}/screen/Raw.kt`, 'literal-font-family'), [7, 8]);
  assert.deepEqual(lines(`${UI}/screen/Raw.kt`, 'material-icon'), [9]);
  assert.deepEqual(lines(`${UI}/screen/Raw.kt`, 'material-button'), [11]);
  assert.deepEqual(lines(`${UI}/screen/Raw.kt`, 'material-text-button'), [12, 13, 14]);
  assert.deepEqual(lines(`${UI}/screen/Alias.kt`, 'material-button'), [2]);
  assert.deepEqual(lines(`${UI}/screen/Unused.kt`, 'material-text-button'), [1]);
});

test('the kit gate counts raw buttons imported through a wildcard import, but not the kit wildcard import', (t) => {
  const root = fixture(t, {
    [`${UI}/screen/Wildcard.kt`]: [
      'package screen',
      'import androidx.compose.material3.*',
      'fun f() {',
      '    Button(onClick = {})',
      '    TextButton(onClick = {})',
      '}',
    ].join('\n'),
    [`${UI}/screen/KitWildcard.kt`]: [
      'package screen',
      'import dev.divehub.android.ui.components.*',
      'fun g() {',
      '    Button(onClick = {})',
      '}',
    ].join('\n'),
  });

  const { counts, violations } = scanKitGate({ root, registry: REGISTRY });
  assert.deepEqual(counts, {
    [`${UI}/screen/Wildcard.kt`]: { 'material-button': 1, 'material-text-button': 1 },
  });
  const lines = (id) => violations.filter((v) => v.path === `${UI}/screen/Wildcard.kt` && v.rule.id === id).map((v) => v.line);
  assert.deepEqual(lines('material-button'), [4]);
  assert.deepEqual(lines('material-text-button'), [5]);
});

test('the kit gate fails on new violations, an unlowered baseline or a grown baseline, and allows the baseline to shrink', (t) => {
  const root = fixture(t, {
    [SCREEN]: 'import androidx.compose.material3.TextButton\nfun f() { TextButton() }\n',
  });
  const registry = REGISTRY;

  const fresh = gateProblems({ root, registry, baselineText: '{}', beforeText: '{}' });
  assert.match(fresh, /new violations/i);
  assert.match(fresh, /screen\/New\.kt/);
  assert.match(fresh, /material-text-button/);
  assert.match(fresh, /use Button/);
  assert.match(fresh, /line\(s\) 2/);

  const matching = baselineOf([[SCREEN, 'material-text-button', 1]]);
  assert.equal(gateProblems({ root, registry, baselineText: matching, beforeText: matching }), '');

  const tooLow = baselineOf([[SCREEN, 'material-text-button', 0]]);
  assert.match(gateProblems({ root, registry, baselineText: tooLow, beforeText: tooLow }), /new violations/i);

  const grown = gateProblems({ root, registry, baselineText: matching, beforeText: '{}' });
  assert.match(grown, /has new entries/);
  assert.match(grown, /material-text-button/);
  assert.doesNotMatch(grown, /new violations/i);

  const shrunk = baselineOf([[SCREEN, 'material-text-button', 1]]);
  const before = baselineOf([[SCREEN, 'material-text-button', 2]]);
  assert.equal(gateProblems({ root, registry, baselineText: shrunk, beforeText: before }), '');

  const stale = gateProblems({ root, registry, baselineText: before, beforeText: before });
  assert.match(stale, /stale entries/i);
  assert.match(stale, /2 → 1/);
});

test('the kit gate follows a renamed baseline file', (t) => {
  const moved = `${UI}/screen/Moved.kt`;
  const root = fixture(t, { [moved]: 'import androidx.compose.material3.TextButton\nfun f() { TextButton() }\n' });
  const oldPath = `${UI}/screen/Old.kt`;
  const before = baselineOf([[oldPath, 'material-text-button', 1]]);
  const now = baselineOf([[moved, 'material-text-button', 1]]);
  const renames = new Map([[oldPath, moved]]);

  assert.equal(gateProblems({ root, registry: REGISTRY, baselineText: now, beforeText: before, renames }), '');
  assert.match(gateProblems({ root, registry: REGISTRY, baselineText: now, beforeText: before }), /has new entries/);
});

test('checkKitGate compares the checked-in baseline with the committed one and fails when it is missing', (t) => {
  const screen = 'import androidx.compose.material3.TextButton\nfun f() { TextButton() }\n';
  const repo = repository(t, {
    'apps/android/gate/kit-registry.json': JSON.stringify(REGISTRY),
    [GATE_BASELINE]: baselineOf([[SCREEN, 'material-text-button', 1]]),
    [SCREEN]: screen,
  });

  assert.equal(checkKitGate({ root: repo.root, ref: 'HEAD' }), '');

  writeFileSync(join(repo.root, SCREEN), 'import androidx.compose.material3.TextButton\nfun f() { TextButton(); TextButton() }\n');
  writeFileSync(join(repo.root, GATE_BASELINE), baselineOf([[SCREEN, 'material-text-button', 2]]));
  assert.match(checkKitGate({ root: repo.root, ref: 'HEAD' }), /has new entries/);

  const missing = fixture(t, {
    'apps/android/gate/kit-registry.json': JSON.stringify(REGISTRY),
    [SCREEN]: screen,
  });
  assert.match(checkKitGate({ root: missing, ref: 'HEAD' }), /missing .*baseline/i);
});
