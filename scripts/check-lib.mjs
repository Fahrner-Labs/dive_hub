// What the check script plans and what it remembers (ADR 0023): the plan from the changed files, and the record
// of each step's last green run, from which the next run takes its changed files.
import { execFileSync } from 'node:child_process';
import { copyFileSync, existsSync, mkdtempSync, readFileSync, readdirSync, rmSync } from 'node:fs';
import { homedir, tmpdir, userInfo } from 'node:os';
import { join, posix, resolve } from 'node:path';

/** The steps that each remember their own green run, in the order they run. */
export const STEPS = ['typecheck', 'lint', 'scripts', 'server', 'web', 'android', 'e2e'];

/** The user's real home, not a per-run `HOME`/`TMPDIR` that a sandbox may set: the same for every clone and worktree. */
function userHome() {
  try {
    return userInfo().homedir || homedir();
  } catch {
    return homedir();
  }
}

/**
 * The directory of the host-wide check lock: one `pnpm check` with test lanes at a time on a machine, for every clone
 * and worktree of the user, not just one clone (ADR 0023, amendment 2026-12-12). `CHECK_LOCK_DIR` overrides it.
 * Deliberately not git's directory (per clone) and not `os.tmpdir()`, which a sandbox can point at a per-run folder.
 */
export function checkLockDir(env = process.env, home = userHome()) {
  return env.CHECK_LOCK_DIR ? resolve(env.CHECK_LOCK_DIR) : join(home, '.divehub', 'check');
}

/** The lock file a check that runs test lanes takes before its first step. */
export function checkLockPath(env = process.env, home = userHome()) {
  return join(checkLockDir(env, home), 'check.lock');
}

/**
 * The Git variables that locate a repository. A hook exports them, so `GIT_DIR` overrides the `cwd` of a fixture
 * `git` command and makes it write to the enclosing repository instead (FAH-51).
 */
export const REPO_LOCATING_GIT_VARS = ['GIT_DIR', 'GIT_WORK_TREE', 'GIT_INDEX_FILE', 'GIT_OBJECT_DIRECTORY', 'GIT_ALTERNATE_OBJECT_DIRECTORIES', 'GIT_COMMON_DIR', 'GIT_NAMESPACE'];

/** `env` without the variables that locate a repository: a child that pins its repository with `cwd` alone. */
export function withoutRepoEnv(env = process.env) {
  const clean = { ...env };
  for (const name of REPO_LOCATING_GIT_VARS) delete clean[name];
  return clean;
}

/**
 * Unsets `NODE_ENV=production` in `env`, so the steps run as in CI, where it is unset. A host that sets it for its own
 * server (the Paperclip image the agents run in) would otherwise turn on better-auth's rate limit in the server tests
 * (429 on sign-in) and React's production build in the web unit tests (no `act`). Any other value is a choice and stays.
 */
export function unsetProductionNodeEnv(env = process.env) {
  if (env.NODE_ENV !== 'production') return false;
  delete env.NODE_ENV;
  return true;
}

/** Browser test areas (tags in apps/web/e2e) by source path; first match wins. */
const AREAS = [
  // The API layer split by domain (FAH-48): a domain module reaches that domain's pages. The shared client,
  // keys and barrel stay shared code below, so a change there runs the @smoke browser tests.
  [/^apps\/web\/src\/api\/account\.ts$/, ['@account', '@admin', '@dives', '@divers', '@sites', '@equipment', '@tools', '@live', '@layout']],
  [/^apps\/web\/src\/api\/admin\.ts$/, ['@admin']],
  [/^apps\/web\/src\/api\/dives\.ts$/, ['@dives']],
  [/^apps\/web\/src\/api\/divers\.ts$/, ['@divers', '@dives', '@account']],
  [/^apps\/web\/src\/api\/equipment\.ts$/, ['@equipment', '@dives', '@divers']],
  [/^apps\/web\/src\/api\/imports\.ts$/, ['@dives', '@account']],
  [/^apps\/web\/src\/api\/planning\.ts$/, ['@tools', '@dives']],
  [/^apps\/web\/src\/api\/providers\.ts$/, ['@dives', '@account']],
  [/^apps\/web\/src\/api\/sites\.ts$/, ['@sites', '@dives', '@admin']],
  [/^apps\/web\/src\/SiteImportPage\.tsx$/, ['@admin', '@sites']],
  [/^apps\/web\/src\/(SitesPage|SiteForm|SiteHistory)\.tsx$|^apps\/web\/src\/lib\/(site-origin|sites-list|geo)\.ts$/, ['@sites']],
  [/^apps\/web\/src\/SitePicker\.tsx$/, ['@sites', '@dives']],
  // Dive centres and their verification codes (ADR 0043): their own pages, a panel on a Dive site, a line on a Dive.
  [/^apps\/web\/src\/(CentresPage|NewCentre|SiteCentres)\.tsx$|^apps\/web\/src\/lib\/centres\.ts$|^apps\/web\/src\/ui\/QrCode\.tsx$/, ['@sites', '@dives']],
  // The codes drawn for scanning (ADR 0043): on a centre, a Diver's codes and a Dive's line of codes.
  [/^apps\/web\/src\/DiveCodes\.tsx$/, ['@sites', '@divers', '@dives']],
  // The scanner for verification codes (ADR 0043): on the new centre form, where a centre's number is set, and where a diver's code is taken.
  [/^apps\/web\/src\/CodeScanner\.tsx$|^apps\/web\/src\/lib\/qr-reader\.ts$/, ['@sites', '@divers']],
  [/^apps\/web\/src\/lib\/address-search\.ts$/, ['@sites', '@dives']],
  // Equipment items and their service schedules (ADR 0034): the page and its forms, the logbook's due notice and a Dive's gear.
  [/^apps\/web\/src\/(EquipmentPage|EquipmentDue|DiveGear)\.tsx$|^apps\/web\/src\/lib\/equipment\.ts$/, ['@equipment', '@dives']],
  [/^apps\/web\/src\/(DivePage|DiveEditForm|DiveHistory|DiveList|ProfileSketch|DepthProfile|ProfilePlot|Decisions|DecisionTimeline|ReviewPage|ReviewStrip|ReviewRows|BuddySuggestions|JointOffers|ImportPanel|DeleteDive|DeletedDives|MergeDive|AppendDive|LogbookChecks|Participants|Assessment|Cylinders|Weighting|LeadHint|PushRun).tsx$|^apps\/web\/src\/lib\/(dive-values|history|profile|tanks|cylinders|weighting|answer|sketch|timeline|logbook|selection|review|devices|importable|deletion|assessment|waiting-push)\.ts$/, ['@dives']],
  // A Diver's codes and details, and taking a scanned code (ADR 0043): on the divers page; the codes also show on a Dive.
  [/^apps\/web\/src\/DiverCodes\.tsx$/, ['@divers', '@dives']],
  [/^apps\/web\/src\/DiversPage\.tsx$|^apps\/web\/src\/DiverPage\.tsx$|^apps\/web\/src\/lib\/(divers|loadings)\.ts$/, ['@divers']],
  [/^apps\/web\/src\/Devices\.tsx$/, ['@divers', '@account']],
  // A Diver's body weight (ADR 0031), a dialog on a Diver's page.
  [/^apps\/web\/src\/BodyWeight\.tsx$/, ['@divers']],
  // A Diver certification cards (ADR 0050), a section of a Diver's page (slice 25c); their server side also takes part in the import.
  [/^apps\/web\/src\/Certifications\.tsx$|^apps\/server\/src\/certifications\//, ['@divers', '@account']],
  // Client diagnostics (FAH-292, ADR 0080): the local buffer, the report surface, its API calls and the admin switch.
  [/^apps\/web\/src\/(AccountSettings|ReportProblem)\.tsx$|^apps\/web\/src\/(lib\/diagnostics|api\/diagnostics)\.ts$/, ['@client-diagnostics', '@account']],
  // Lazy pages recover from a stale deploy once (FAH-447): every page that loads on demand, which the layout checks open.
  [/^apps\/web\/src\/lib\/lazy-reload\.ts$/, ['@layout']],
  [/^apps\/web\/src\/(SignedOut|SetupRestore|Connections|ProviderBuddies|Legal)\.tsx$|^apps\/web\/src\/lib\/form\.ts$/, ['@account']],
  [/^apps\/web\/src\/SettingsPage\.tsx$/, ['@account', '@admin']],
  // The Settings addresses: also the links to a Connection's settings from a Dive's panels, an Import and a push run.
  [/^apps\/web\/src\/lib\/settings\.ts$/, ['@account', '@admin', '@dives']],
  // Importing a Provider's dives (ADR 0030): on the Connection, and the dives it makes.
  [/^apps\/web\/src\/(ProviderDiveImport|GoneDives|ProviderAutomation)\.tsx$/, ['@account', '@dives']],
  // The account's plan and the Paddle links it opens (hosted-DiveHub plan §4.4): its Settings section, the paywall's upsell.
  [/^apps\/web\/src\/PlanSettings\.tsx$/, ['@account', '@dives']],
  // A Dive at a Provider, and a Conflict with it asked on the Dive's page and waiting on the Review page (ADR 0056).
  [/^apps\/web\/src\/(ProviderPanel|LinkOrAdd|ProviderConflicts|ProviderConflictsSection|WaitingPush)\.tsx$/, ['@dives']],
  // A Dive's numbers at its Providers (ADR 0048): on the Dive's Provider panel, a push run and the account's Connections.
  [/^apps\/web\/src\/(NumberChain|ProviderDiveNumbers)\.tsx$/, ['@dives', '@account']],
  // Providers in the web client (ADR 0027): the account's Connections and each Dive's panels read them.
  [/^apps\/web\/src\/lib\/providers\.ts$/, ['@dives', '@account']],
  [/^apps\/web\/src\/AdminSettings.tsx$/, ['@admin', '@client-diagnostics']],
  // Transactional mail (hosted plan §6.1): the sign-in page's reset request and the Admin page's invitation notices.
  [/^apps\/server\/src\/mail\//, ['@account', '@admin']],
  // The Tools page (ADR 0032): gas numbers and bottom time; its server computation and the MCP tool that answers the same.
  [/^apps\/web\/src\/Tools(Page|Plan|PlanProfile|Lead)\.tsx$|^apps\/web\/src\/ProfilePlot\.tsx$|^apps\/web\/src\/lib\/tools\.ts$|^apps\/server\/src\/planning\/|^apps\/server\/src\/lead\/|^apps\/server\/src\/mcp\/tools-planning(-gas-plan)?.ts$/, ['@tools']],
  // AI accesses to the MCP endpoint (ADR 0035): on the account page, their switch on the admin page.
  [/^apps\/web\/src\/AiAccess\.tsx$|^apps\/web\/src\/lib\/ai-access\.ts$/, ['@account', '@admin']],
  [/^apps\/server\/src\/mcp\//, ['@account', '@admin']],
  // Backup runs (plan FAH-175): the admin's page triggers them, downloads an archive and sets the schedule.
  [/^apps\/web\/src\/BackupsPage\.tsx$|^apps\/web\/src\/lib\/backups\.ts$/, ['@admin']],
  [/^apps\/server\/src\/backups\//, ['@admin']],
  // The on-demand support bundle (FAH-291): the admin's page previews and downloads a redacted archive.
  [/^apps\/web\/src\/SupportBundlePage\.tsx$|^apps\/web\/src\/lib\/support-bundle\.ts$/, ['@support-bundle']],
  [/^apps\/server\/src\/support\//, ['@support-bundle', '@admin']],
  [/^apps\/server\/src\/sites\/import\/|^apps\/server\/src\/(site-sources|providers\/ssi\/ssi-sites)\.ts$/, ['@admin', '@sites']],
  [/^apps\/server\/src\/sites\//, ['@sites', '@dives']],
  [/^apps\/server\/src\/centres\//, ['@sites', '@dives']],
  [/^apps\/server\/src\/(dives|imports|assessment)\/|^apps\/server\/src\/vocabulary\.ts$/, ['@dives']],
  // Equipment items and their service schedules (ADR 0034): their usage counts Dives and their MCP tool reads the same reminders.
  [/^apps\/server\/src\/equipment\//, ['@equipment', '@dives']],
  // The change journal (ADR 0053, tiers T1): every domain writes through it, so its own changes reach every area's tests.
  [/^apps\/server\/src\/revisions\//, ['@dives', '@divers', '@sites', '@account', '@admin', '@live']],
  // Buddy suggestions and Joint dives (ADR 0070): raised from Participants, read from the Review inbox, hinted live.
  [/^apps\/server\/src\/social\//, ['@dives', '@divers', '@live']],
  // Live hints (ADR 0066): the stream, its fan-out and the browser channel behind every page.
  [/^apps\/server\/src\/live\/|^apps\/web\/src\/lib\/live(-arrivals)?\.ts$/, ['@dives', '@account', '@live']],
  // Push registrations (ADR 0085): session-scoped device rows and the public Firebase config native clients read.
  [/^apps\/server\/src\/notifications\//, ['@account']],
  // Entitlements (hosted-DiveHub plan §4): the paywall greys a Connection's automation and a Dive's Push runs.
  [/^apps\/server\/src\/entitlement\//, ['@account', '@dives']],
  // Billing (ADR 0089): the account's plan section opens Paddle's checkout and customer portal.
  [/^apps\/server\/src\/billing\//, ['@account']],
  // Divers reach further than their page: a Dive shows its Participants and their codes, the account page imports buddies.
  [/^apps\/server\/src\/divers\//, ['@divers', '@dives', '@account']],
  [/^apps\/server\/src\/(users|auth)\//, ['@account', '@admin']],
  [/^apps\/server\/src\/(providers|secrets)\//, ['@dives', '@account']],
  [/^apps\/server\/test\/fixtures\/site-sources\//, ['@admin', '@sites']],
  // Zips SSI's site list for the tests and the browser tests' server (ADR 0025).
  [/^apps\/server\/test\/zip\.ts$/, ['@admin', '@sites']],
];
/** Paths that change no behaviour: no tests. */
export const QUIET = /^(docs\/|samples\/|\.claude\/|\.github\/|\.githooks\/|AGENTS\.md$|CLAUDE\.md$|README\.md$|SECURITY\.md$|CONTRIBUTING\.md$|LICENSE$|NOTICE$|skills-lock\.json$|\.gitignore$|\.gitattributes$|\.dockerignore$|\.env\.example$|compose(\.dev)?\.yaml$|Dockerfile$|apps\/server\/test\/fixtures\/site-sources\/record\.ts$|apps\/server\/test\/fixtures\/ssi\/round-trip\.ts$|apps\/server\/test\/fixtures\/write-assessment-fixture\.ts$|apps\/server\/test\/fixtures\/write-suunto-fixture\.ts$|apps\/server\/test\/fixtures\/write-merge-fixture\.ts$|apps\/server\/test\/fixtures\/write-account-export-fixture\.ts$|apps\/server\/test\/fixtures\/write-live-fixtures\.ts$|apps\/server\/test\/fixtures\/write-joint-offer-fixtures\.ts$|scripts\/token-report\.mjs$|scripts\/fit-compressibility\.mjs$)/;

/** The area tags a browser test can have; a test with none of them would run only in the full check. */
export const TAGS = ['@dives', '@divers', '@equipment', '@sites', '@account', '@admin', '@layout', '@tools', '@live', '@support-bundle', '@client-diagnostics'];

/** The tag of browser tests that only the full check runs: ui-quality's two variants without axe (small phone, tablet). */
export const FULL_ONLY = '@full';

/**
 * The tag of ui-quality's other variant with axe (German, dark, phone), which `pnpm check` runs only when texts,
 * shared styles or shared UI changed; CI's full check always runs it (amendment of 2026-10-24).
 */
export const VARIANTS = '@variants';
const VARIANT_TRIGGERS = /^apps\/web\/src\/((i18n|ui|design)\/|(App|main)\.tsx$|pages\.css$)/;

/**
 * The browser tests of the critical flows listed in ADR 0023 (sign-in, a Dive, syncing with a Provider, backup,
 * sites, divers, equipment, imports and tools), which run for a shared-file change instead of every browser test.
 */
export const SMOKE = '@smoke';
/** The web client whose change can alter every page's look or words, so ui-quality checks every page: the same files whose change runs the other variant. */
const UI_SHARED = VARIANT_TRIGGERS;

/** Whether `pnpm check` runs the other ui-quality variants for these changed files: `{ run, why }`. */
export function variantsRun(changed) {
  const triggers = changed.filter((path) => VARIANT_TRIGGERS.test(path));
  if (triggers.length === 0) return { run: false, why: null };
  return { run: true, why: `${triggers.join(', ')} changed texts, shared styles or shared UI, so the German, dark, phone variant of the areas touched runs too` };
}

/**
 * The browser tests a run leaves out (`--grep-invert`), or null for none. ui-quality is left out unless the plan
 * added its spec (a change to shared UI, the shared styles or texts): its tests carry area tags, so an area-only
 * plan would otherwise run them, and a server-only change must run no ui-quality (ADR 0023, amendment of
 * 2026-12-11). `uiQuality: true` keeps them for `--tests`, where the caller's filter decides.
 */
export function browserGrepInvert({ full, variants, uiQuality = true }) {
  if (full) return null;
  const without = variants ? FULL_ONLY : `${FULL_ONLY}|${VARIANTS}`;
  return uiQuality ? without : `${without}|ui-quality\\.spec\\.ts`;
}

const PALETTE_TEST = 'test/palette-parity.test.ts';
const PALETTE_FILES = new Set(['docs/design/web-contrast.mjs', 'apps/web/src/design/tokens.css', 'apps/android/app/src/main/kotlin/dev/divehub/android/ui/Theme.kt']);

/** The plan that runs everything (`pnpm check:full`). */
export const fullPlan = () => ({ typecheck: true, lint: 'all', scripts: true, server: 'all', web: 'all', android: true, e2e: 'all', areas: new Set(), specs: new Set(), webTests: new Set(), notes: [] });

/**
 * Test helpers outside the test files (amendment of 2026-10-24); false when `path` isn't one.
 * - Under apps/server/test (helpers, fixtures, one-off scripts): the server tests that import the file; the test
 *   setup and data files (read, not imported) all server tests; every browser test only when the browser tests'
 *   server loads the file (`loads`; without it, every helper counts as loaded).
 * - Under apps/web/e2e (setup, helpers, fixtures): no browser tests; ADR 0023, amendment of 2026-10-26 (no second run).
 */
function planTestSupport(path, plan, more, loads) {
  if (path.startsWith('apps/server/test/')) {
    const data = !path.endsWith('.ts');
    // The setup file vitest.config.ts names is imported by no test, so `vitest related` cannot find it.
    const setup = path === 'apps/server/test/support.ts' || path === 'apps/server/test/global-setup.ts';
    if (setup || data) {
      more('server', 'all');
      plan.notes.push({ text: `${path} is the server test setup or data the server tests read, so all server tests run`, steps: ['server'] });
    } else more('server', 'changed');
    // Data is read by path, which no import shows: the e2e server may read it too (when unsure, run more).
    if (data || !loads || loads.has(path)) {
      plan.e2e = 'all';
      plan.notes.push({ text: `${path} is loaded by the browser tests' server, so all browser tests run`, steps: ['e2e'] });
    }
    return true;
  }
  if (path.startsWith('apps/web/e2e/')) {
    if (!path.endsWith('.capture.ts')) {
      plan.notes.push({ text: `${path} is browser test setup or data: no browser tests run for it; run the tests it is for with pnpm check --tests <filter> (CI runs them all)`, steps: ['e2e'] });
    }
    return true;
  }
  return false;
}

/**
 * Adds the @smoke browser tests to a plan, leaving an "all" browser plan unchanged. Local `pnpm check` adds it for
 * shared files; CI's pull-request tier also adds it to every selected plan (ADR 0023, amendment of 2026-12-12).
 */
export function addSmoke(plan) {
  plan.e2e = plan.e2e === 'all' ? 'all' : 'some';
  plan.areas.add(SMOKE);
  return plan;
}

/**
 * The steps `--only` names, or `{ only: null }` when it isn't given: CI runs one group of steps per job, so the
 * plan stays the same but only the named steps run (ADR 0023, amendment of 2026-12-12). `{ error }` for an empty or
 * unknown list, which would otherwise silently run nothing.
 */
export function onlySteps(args, steps = STEPS) {
  const at = args.indexOf('--only');
  if (at === -1) return { only: null };
  const names = (args[at + 1] ?? '').split(',').map((name) => name.trim()).filter(Boolean);
  if (names.length === 0) return { error: `pnpm check --only <steps>: name at least one of ${steps.join(', ')}` };
  const unknown = names.filter((name) => !steps.includes(name));
  if (unknown.length > 0) return { error: `--only: unknown step(s) ${unknown.join(', ')}; choose from ${steps.join(', ')}` };
  return { only: new Set(names) };
}

/**
 * The Playwright `--shard` the command line names (`--shard 2/4`), or `{ shard: null }`; `{ error }` for a value
 * Playwright would reject (ADR 0023, amendment of 2026-12-12). `text` is what the browser command appends.
 */
export function shardArg(args) {
  const at = args.indexOf('--shard');
  if (at === -1) return { shard: null };
  const value = args[at + 1] ?? '';
  const match = /^(\d+)\/(\d+)$/.exec(value);
  if (!match) return { error: `--shard ${value || '<current>/<total>'}: name the shard as current/total, for example 2/4` };
  const current = Number(match[1]);
  const total = Number(match[2]);
  if (current < 1 || total < 1 || current > total) return { error: `--shard ${value}: current must be 1..total` };
  return { shard: { current, total, text: `${current}/${total}` } };
}

/**
 * Changed texts are a UI change: the browser plan also runs ui-quality's page checks and the @smoke tests, even when
 * the texts narrow to page files that carry no UI code. False when nothing was planned for the browser (the hook)
 * or no texts file changed.
 */
export function textsRunUi(plan, changed) {
  if (plan.e2e === 'none' || !changed.some((path) => TEXTS.test(path))) return false;
  if (plan.e2e !== 'all') plan.e2e = 'some';
  plan.areas.add(SMOKE);
  plan.specs.add('ui-quality.spec.ts');
  return true;
}

/**
 * What a set of changed files asks for. Unknown paths count as "everything": when in doubt, run more.
 * `notes` say why more than the changed area runs: `{ text, steps }`, with the steps the note widened.
 * `e2eServerLoads`: the files under apps/server/test the browser tests' server loads (see `e2eServerLoads()`);
 * without it, every server test helper counts as loaded. `hook`: the pre-commit hook runs no browser tests and no
 * Android lane; its shared files still run only the unit tests that import them (ADR 0023, amendment of 2026-12-11).
 */
export function planFor(changed, { e2eServerLoads: loads, hook = false } = {}) {
  const plan = { typecheck: false, lint: 'none', scripts: false, server: 'none', web: 'none', android: false, e2e: 'none', areas: new Set(), specs: new Set(), webTests: new Set(), notes: [] };
  const more = (key, level) => { if (plan[key] !== 'all') plan[key] = level; };

  for (const path of changed) {
    // The edit hook runs the lint of the check script: its tests and a lint of everything.
    if (path === '.claude/hooks/lint-file.mjs') {
      plan.scripts = true;
      plan.lint = 'all';
      continue;
    }
    // The drift report, the repo map, the code graph, the release tag parsers, the Android API model generator and
    // the doctor have tests of their own, and nothing else reads them.
    if (/^scripts\/(drift|repomap|code-graph|release-tag|android-version-code|generate-android-api|license-scan|doctor)/.test(path)) {
      plan.scripts = true;
      continue;
    }
    // So has the check script (amendment of 2026-10-24); its lint part also lints everything.
    if (/^scripts\/check/.test(path)) {
      plan.scripts = true;
      if (path === 'scripts/check-lint.mjs') plan.lint = 'all';
      continue;
    }
    // The palette parity test reads these by path, which `vitest related` cannot see (FAH-1077); the contrast script
    // runs inside it. What the paths select otherwise is kept.
    if (PALETTE_FILES.has(path)) {
      more('web', 'changed');
      plan.webTests.add(PALETTE_TEST);
      plan.notes.push({ text: `${path} is read by path by ${PALETTE_TEST} (palette parity and contrast), so that test runs`, steps: ['web'] });
      // No continue: what the path already selects (Android lane, shared web code) stays.
    }
    if (QUIET.test(path)) continue;
    // The planning golden vectors are read by the server's TS kernels and the Android port (FAH-268): both lanes run.
    if (path.startsWith('packages/test-vectors/')) {
      more('server', 'all');
      plan.android = true;
      plan.notes.push({ text: `${path} is shared by the server's kernels and the Android port, so both lanes run`, steps: ['server', 'android'] });
      continue;
    }
    // The Android app has its own Gradle build and its own lane (ADR 0073); it changes no JS check. A change to
    // the UI itself (app/src/main) also names the design critique gate (FAH-359, docs/development.md).
    if (path.startsWith('apps/android/')) {
      plan.android = true;
      if (path.startsWith(ANDROID_UI)) {
        plan.notes.push({ text: `${path} is Android UI: the Design Consultant critiques the updated Roborazzi goldens before the PR (docs/development.md); node scripts/check-android.mjs --review collects them`, steps: ['android'] });
      }
      continue;
    }
    // The lint rules and their baselines change what every file is checked against, and nothing else.
    if (LINT_CONFIG.test(path)) {
      plan.lint = 'all';
      plan.notes.push({ text: `${path} is lint configuration, so every file is linted`, steps: ['lint'] });
      continue;
    }
    plan.typecheck = true;
    more('lint', 'changed');
    const spec = /^apps\/web\/e2e\/([\w-]+\.spec\.ts)$/.exec(path);
    if (spec) { more('e2e', 'some'); plan.specs.add(spec[1]); continue; }
    // The component tests' set-up is imported by none of them (vitest.config.ts runs it), so `vitest related` would miss them.
    if (path === 'apps/web/test/dom-setup.ts') { more('web', 'all'); continue; }
    if (/^apps\/web\/test\//.test(path)) { more('web', 'changed'); continue; }
    if (/^apps\/server\/test\/[\w-]+\.test\.ts$/.test(path)) { more('server', 'changed'); continue; }
    const area = AREAS.find(([re]) => re.test(path));
    if (area) {
      more(path.startsWith('apps/server/') ? 'server' : 'web', 'changed');
      more('e2e', 'some');
      for (const tag of area[1]) plan.areas.add(tag);
      // Any page change can break the layout checks that span pages.
      if (path.startsWith('apps/web/')) plan.areas.add('@layout');
      continue;
    }
    // The pages' shared styles can break how any page looks, which ui-quality checks on every page; the critical
    // flows still run as @smoke, and a style that breaks what another browser test does is found by the full check.
    if (path === 'apps/web/src/pages.css') {
      more('web', 'changed');
      plan.specs.add('ui-quality.spec.ts');
      addSmoke(plan);
      plan.notes.push({ text: `${path} is shared by all pages, so the page checks of every page run (ui-quality.spec.ts) and the @smoke tests`, steps: ['e2e'] });
      continue;
    }
    if (planTestSupport(path, plan, more, loads)) continue;
    // The server's migrations are read by path, not imported, so `vitest related` finds no test: run all server
    // tests, as for the test data they build (ADR 0023, amendment of 2026-12-11).
    if (path.startsWith('apps/server/drizzle/')) {
      more('server', 'all');
      addSmoke(plan);
      plan.notes.push({ text: `${path} is a server migration the tests read by path, so all server tests and the @smoke tests run`, steps: ['server', 'e2e'] });
      continue;
    }
    // A changed OpenAPI document also regenerates the Android core's committed models; the rest of the JS checks
    // still run as for any package change.
    if (path === 'packages/api-client/openapi.json') plan.android = true;
    // Shared code of one app (web: ui/, design/, i18n/, App, api; server: app, schema, migrations): the tests that
    // import it (vitest related) and the @smoke browser tests. UI shared by every page also runs ui-quality's page
    // checks and, with texts or styles, the other variant (ADR 0023, amendment of 2026-12-11).
    const app = /^apps\/(web|server)\/(src|drizzle)\//.exec(path)?.[1];
    if (app) {
      more(app, 'changed');
      addSmoke(plan);
      const ui = app === 'web' && UI_SHARED.test(path);
      if (ui) plan.specs.add('ui-quality.spec.ts');
      plan.notes.push({ text: `${path} is shared ${app} code, so the ${app} tests that import it (vitest related) and the @smoke browser tests run${ui ? ', with ui-quality\'s page checks' : ''}`, steps: [app, 'e2e'] });
      continue;
    }
    // A dependency manifest or the lockfile also changes the production licenses the scan checks. Only the Android
    // app, its API document and the golden vectors run the Android lane (amendment of 2026-12-11).
    Object.assign(plan, { lint: 'all', scripts: true, server: 'all', web: 'all', e2e: 'all' });
    plan.notes.push({ text: `${path} is shared or unknown, so everything runs`, steps: ['lint', 'scripts', 'server', 'web', 'e2e'] });
  }
  if (hook) {
    plan.e2e = 'none';
    plan.android = false;
    plan.areas.clear();
    plan.specs.clear();
    plan.notes = plan.notes.filter((note) => !note.steps.some((step) => step === 'e2e' || step === 'android'));
  }
  return plan;
}

/**
 * The plan when each step has its own changed files (those since that step's last green run): a step that
 * passed on a later state than another repeats less. `changedByStep` has a list of paths per step in STEPS.
 */
export function planSteps(changedByStep, context = {}) {
  const plans = Object.fromEntries(STEPS.map((step) => [step, planFor(changedByStep[step], context)]));
  const notes = STEPS.flatMap((step) => plans[step].notes.filter((note) => note.steps.includes(step)).map((note) => note.text));
  return {
    typecheck: plans.typecheck.typecheck,
    lint: plans.lint.lint,
    scripts: plans.scripts.scripts,
    server: plans.server.server,
    web: plans.web.web,
    android: plans.android.android,
    e2e: plans.e2e.e2e,
    areas: plans.e2e.areas,
    specs: plans.e2e.specs,
    webTests: plans.web.webTests,
    notes: [...new Set(notes)],
  };
}

/** The Android app's UI sources: a change there goes through the design critique gate (FAH-359). */
export const ANDROID_UI = 'apps/android/app/src/main/';

/** The lint configuration and the baselines of what it found before (research note 2026-10-22-agent-guardrails). */
export const LINT_CONFIG = /^(eslint\.config\.mjs|eslint-suppressions\.json|\.dependency-cruiser\.cjs|\.dependency-cruiser-known-violations\.json)$/;
/** The baselines: problems that existed when the rules came, which may only shrink. */
export const BASELINES = ['eslint-suppressions.json', '.dependency-cruiser-known-violations.json'];

/** `repomap.mjs --check` exits with this when the map is missing or stale; any other non-zero code is a real error. */
export const REPO_MAP_STALE = 2;

/**
 * Whether a repo map that needs rebuilding stops the check: always, except on a CI push to main, whose repo-map
 * workflow rebuilds it. Only the stale-or-missing exit code is excused there; a crashed run (any other non-zero
 * code) always stops the check.
 */
export const repoMapBlocks = (status, env = process.env) => status !== 0
  && (status !== REPO_MAP_STALE || !(env.CI && env.GITHUB_REF === 'refs/heads/main'));

/**
 * The doctor area a failed step's log points at when it looks like the environment rather than the code (FAH-560):
 * a browser that cannot start names `web`; anything else is null, so no misleading hint.
 */
export function doctorArea(log) {
  return /Executable doesn't exist|Host system is missing dependencies|error while loading shared libraries|missing dependencies to run browsers/i.test(log ?? '') ? 'web' : null;
}
const ESLINT_FILES = /^(apps\/[\w-]+\/(src|test)\/|apps\/web\/e2e\/|packages\/[\w-]+\/src\/).*\.tsx?$/;
const DEPS_FILES = /^apps\/(server|web)\/src\/.*\.tsx?$/;

/** Of the changed files, those ESLint checks and those dependency-cruiser starts from (tests aside). */
export function lintTargets(changed) {
  return {
    eslint: changed.filter((path) => ESLINT_FILES.test(path)),
    deps: changed.filter((path) => DEPS_FILES.test(path) && !/\.(test|spec)\.tsx?$/.test(path)),
  };
}

/** Entries in a baseline (ESLint's suppressions: the counts; dependency-cruiser's known violations: the list). */
export function baselineSize(text) {
  if (!text) return 0;
  const data = JSON.parse(text);
  if (Array.isArray(data)) return data.length;
  return Object.values(data).flatMap((rules) => Object.values(rules)).reduce((sum, rule) => sum + rule.count, 0);
}

/**
 * A baseline's entries by key with their counts: ESLint's file and rule, dependency-cruiser's rule, from and to.
 * A file in `renames` (old path → new) counts under its new path.
 */
function baselineEntries(text, renames = new Map()) {
  const entries = new Map();
  if (!text) return entries;
  const data = JSON.parse(text);
  if (Array.isArray(data)) {
    for (const v of data) {
      const key = `${v.rule.name}: ${v.from} → ${v.to}`;
      entries.set(key, (entries.get(key) ?? 0) + 1);
    }
  } else {
    for (const [file, rules] of Object.entries(data)) for (const [rule, { count }] of Object.entries(rules)) entries.set(`${renames.get(file) ?? file} (${rule})`, count);
  }
  return entries;
}

/** The rule of a baseline entry key: ESLint's `file (rule)`, dependency-cruiser's `rule: from → to`. */
const ruleOf = (key) => key.match(/\(([^()]+)\)$/)?.[1] ?? key.split(':')[0];

/**
 * ESLint rule names that may bring an `eslint-suppressions.json` baseline in the pull request that turns the rule on
 * (existing violations). Empty by default: the pull request adds the rule's name here, so a reviewer sees it, and
 * removes it again once merged. Never a way to grow the baseline of a rule that is already in force.
 */
export const BASELINE_NEW_RULES = [];

/**
 * `[path, before, now]` per baseline (texts, null when absent) → a message for each one with an entry that is new
 * or counts more than before. Comparing sizes alone would let a fixed problem be swapped for a new one. A file moved
 * since (`renames`, old path → new) keeps its suppressions under the new path.
 */
export function baselineGrowth(baselines, renames = new Map(), newRules = BASELINE_NEW_RULES) {
  return baselines.flatMap(([path, before, now]) => {
    if (before === null) return [];
    const was = baselineEntries(before, renames);
    const grown = [...baselineEntries(now)].filter(([key, count]) => count > (was.get(key) ?? 0) && (path !== 'eslint-suppressions.json' || !newRules.includes(ruleOf(key)))).map(([key]) => key);
    return grown.length > 0 ? [`${path} has new entries: ${grown.join(', ')}: fix the new problems instead of adding them to the baseline`] : [];
  });
}

const baselineGit = (cwd, args) => execFileSync('git', ['-c', 'core.quotepath=off', ...args], { cwd, encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'], env: withoutRepoEnv() });

/**
 * The commit the shrinking baselines are compared with: BASELINE_REF (CI: the pull request's base, or the commit
 * before a push), else HEAD. A BASELINE_REF that isn't in the history (a force-push) falls back to the commit before HEAD.
 */
export function baselineRef(cwd, env = process.env) {
  const wanted = env.BASELINE_REF;
  if (!wanted || /^0+$/.test(wanted)) return 'HEAD';
  try {
    baselineGit(cwd, ['rev-parse', '--verify', '--quiet', `${wanted}^{commit}`]);
    return wanted;
  } catch {
    return 'HEAD^';
  }
}

/** The files moved since the commit to compare with, old path → new (git's rename detection). */
export function renamesSince(cwd, ref = baselineRef(cwd)) {
  const out = baselineGit(cwd, ['diff', '-M', '--name-status', '--diff-filter=R', ref]);
  return new Map(out.split('\n').filter(Boolean).map((line) => line.split('\t').slice(1, 3)));
}

/** The text of a repository file at `ref`, null when it is absent there. */
export function fileAtRef(cwd, path, ref = baselineRef(cwd)) {
  try {
    return baselineGit(cwd, ['show', `${ref}:${path}`]);
  } catch {
    return null;
  }
}

const git = (args, cwd, env) => execFileSync('git', ['-c', 'core.quotepath=off', ...args], { cwd, env: { ...withoutRepoEnv(), ...env }, encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] }).trim();
const lines = (text) => text.split('\n').map((line) => line.trim()).filter(Boolean);

/**
 * The working tree as it is now, as a git tree: tracked files with their edits, and new files that aren't
 * ignored. Built in a copy of the index, so the index and the working tree stay untouched.
 */
export function snapshot(cwd = process.cwd()) {
  const dir = mkdtempSync(join(tmpdir(), 'check-index-'));
  try {
    // The copy keeps git's record of unchanged files, so only edited files are read again.
    const index = resolve(cwd, git(['rev-parse', '--git-path', 'index'], cwd));
    const copy = join(dir, 'index');
    if (existsSync(index)) copyFileSync(index, copy);
    git(['add', '-A'], cwd, { GIT_INDEX_FILE: copy });
    return git(['write-tree'], cwd, { GIT_INDEX_FILE: copy });
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
}

/** The paths that differ between a base (a commit, a branch or a recorded green run) and a snapshot. */
export function changedSince(base, tree, cwd = process.cwd()) {
  // Without rename detection a moved file counts under both paths.
  return lines(git(['diff', '--name-only', '--no-renames', base, tree], cwd));
}

// A green run is a commit of the snapshot it passed on, held by a local ref: git keeps the snapshot as long as
// the ref exists, and refs outside refs/heads and refs/tags are neither pushed nor fetched. The records live under
// refs/worktree/, which git keeps per worktree: agents work in several worktrees of one clone at once, and with shared
// refs each check overwrote the others' records, so every run started over from main.
const RECORDS = 'refs/worktree/check';
const ref = (step) => `${RECORDS}/green-${step}`;

/** Records that `step` passed on the snapshot `tree`. */
export function recordGreen(step, tree, cwd = process.cwd()) {
  const commit = git(['-c', 'user.name=pnpm check', '-c', 'user.email=check@localhost', 'commit-tree', tree, '-m', `${step}: green`], cwd);
  git(['update-ref', ref(step), commit], cwd);
}

/** A time as `YYYY-MM-DD HH:MM` in local time, the way `greenRun` shows when a step passed. */
export function localTime(date) {
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/** The last green run of `step`: `{ base, at }` (what to diff against, and when it passed), or null. */
export function greenRun(step, cwd = process.cwd()) {
  try {
    const at = git(['log', '-1', '--format=%cd', '--date=format:%Y-%m-%d %H:%M', ref(step), '--'], cwd);
    return { base: ref(step), at };
  } catch {
    return null;
  }
}

/**
 * What a candidate costs: its changed files, plus one unit when it owes failed tests. One rerun of the owed tests
 * costs about what the areas of one changed file cost, however many tests are owed; and a green base that wins still
 * plans every change since that green run (the fix and the change that failed), so the owed tests would not even be saved.
 */
const score = (candidate) => candidate.changed.length + (candidate.owed?.length ? 1 : 0);

/**
 * Of the candidates `{ from, base, changed, owed? }` (in order of preference), the one with the lowest score (the
 * changed files, plus one when failed tests are owed); a tie keeps the earlier one. Null when none.
 */
export function chooseBase(candidates) {
  return candidates.reduce((best, next) => (best && score(best) <= score(next) ? best : next), null);
}

/** Whether a ref names a commit here. */
function exists(name, cwd) {
  try {
    git(['rev-parse', '--verify', '--quiet', `${name}^{commit}`], cwd);
    return true;
  } catch {
    return false;
  }
}

/** The checked-out branch's name; null when HEAD is detached. */
function currentBranch(cwd) {
  try {
    return git(['symbolic-ref', '--short', '-q', 'HEAD'], cwd);
  } catch {
    return null;
  }
}

/**
 * The bases `step` may count from, in order of preference: for the browser step a kept failed run that owes tests
 * (its failed tests count on top), its green run, and where this branch left main and origin/main (CI checks those).
 * The same merge base is taken once; a main without common history is skipped. Returns `[{ from, base, owed? }]`.
 */
export function baseCandidates(step, cwd = process.cwd()) {
  const candidates = [];
  const failed = step === 'e2e' ? failedRun(step, cwd) : null;
  if (failed?.owed.length) candidates.push({ from: `the failed run of ${failed.at} (${failed.owed.length} failed test(s) owed)`, base: failed.base, owed: failed.owed });
  const green = greenRun(step, cwd);
  if (green) candidates.push({ from: `its green run of ${green.at}`, base: green.base });
  let onMain = null;
  for (const name of ['main', 'origin/main']) {
    if (!exists(name, cwd)) continue;
    try {
      const base = git(['merge-base', 'HEAD', name], cwd);
      if (candidates.some((candidate) => candidate.base === base)) continue;
      onMain ??= currentBranch(cwd) === 'main';
      candidates.push({ from: onMain ? `main (${base.slice(0, 7)})` : `main (where this branch left it, ${base.slice(0, 7)})`, base });
    } catch { /* no common history */ }
  }
  return candidates;
}

/**
 * Where `step` counts its changed files from (ADR 0023, amendment of 2026-10-24): of `baseCandidates`, the one that
 * leaves the fewest files, a failed run's owed tests counting as one more file; a tie keeps the earlier candidate. Without
 * any, the last commit. Returns `{ from, base, changed, owed }` (`owed` is empty unless the failed run won).
 */
export function countingBase(step, tree, cwd = process.cwd()) {
  const counted = baseCandidates(step, cwd).map((candidate) => ({ ...candidate, changed: changedSince(candidate.base, tree, cwd) }));
  const chosen = chooseBase(counted) ?? { from: 'the last commit (no green run recorded)', base: 'HEAD', changed: changedSince('HEAD', tree, cwd) };
  return { ...chosen, owed: chosen.owed ?? [] };
}

// A failed run of a step (amendment of 2026-10-24: a passing --failed renews the browser record): the snapshot it
// failed on and the tests that failed, as a commit held by a local ref like the green runs.
const failedRef = (step) => `${RECORDS}/failed-${step}`;

/** Playwright's JSON report (apps/web/playwright.config.ts), written next to `.last-run.json`. */
export const REPORT = 'apps/web/test-results/report.json';

/** Calls `visit(spec, line)` for each spec of a Playwright JSON report; `line` is its `--test-list` line. */
export function eachSpec(report, visit) {
  const walk = (suite, describes) => {
    for (const spec of suite.specs ?? []) visit(spec, [spec.file, ...describes, spec.title].join(' › '));
    for (const child of suite.suites ?? []) walk(child, [...describes, child.title]);
  };
  for (const fileSuite of report?.suites ?? []) walk(fileSuite, []);
}

const lastStatuses = (spec) => (spec.tests ?? []).map((test) => test.results?.at(-1)?.status);

/**
 * Every test of a Playwright JSON report (ADR 0023, amendment of 2026-10-26 (no second run)): its `--test-list` line,
 * spec file and tags (with the `@`), and whether it passed (every test's last result passed), was skipped (every one)
 * or failed (anything else, a timeout too).
 */
export function reportedTests(report) {
  const tests = [];
  eachSpec(report, (spec, line) => {
    const last = lastStatuses(spec);
    const status = last.length > 0 && last.every((s) => s === 'passed') ? 'passed' : last.every((s) => s === 'skipped') ? 'skipped' : 'failed';
    tests.push({ line, file: spec.file, tags: (spec.tags ?? []).map((tag) => `@${tag}`), status });
  });
  return tests;
}

/**
 * The tests of a Playwright JSON report whose last result is failed or timed out, as `--test-list` lines:
 * `<file relative to testDir> › <describe> › … › <title>` (no project, no tags, no line numbers).
 */
export function failedTestsFromReport(report) {
  const lines = [];
  eachSpec(report, (spec, line) => {
    if (lastStatuses(spec).some((s) => ['failed', 'timedOut'].includes(s))) lines.push(line);
  });
  return lines;
}

/** One failed attempt of a test: its status and the first line of its error, or just the status without a message. */
const describeAttempt = (result) => {
  const message = (result.error?.message ?? result.errors?.[0]?.message ?? '').split('\n')[0].trim();
  return message ? `${result.status}: ${message}` : String(result.status);
};

/**
 * The tests of a Playwright JSON report that passed only on a retry (CI sets `E2E_RETRIES=1`): one entry per
 * `--test-list` line, the attempt that passed (2 for one retry) and the failed attempts before it, one line each.
 * Playwright marks such a test `flaky`; a test that failed every attempt is `unexpected`, not here.
 */
export function flakyTestsFromReport(report) {
  const flaky = new Map();
  eachSpec(report, (spec, line) => {
    for (const test of spec.tests ?? []) {
      if (test.status !== 'flaky') continue;
      const results = test.results ?? [];
      const passedOnAttempt = (results.at(-1)?.retry ?? results.length - 1) + 1;
      const seen = flaky.get(line);
      flaky.set(line, {
        line,
        passedOnAttempt: Math.max(seen?.passedOnAttempt ?? 0, passedOnAttempt),
        failures: [...(seen?.failures ?? []), ...results.slice(0, -1).map(describeAttempt)],
      });
    }
  });
  return [...flaky.values()];
}

/**
 * Records that `step` failed on the snapshot `tree`: the ids of the tests that failed (what `.last-run.json` lists)
 * and their `--test-list` lines (`failedTestsFromReport`).
 */
export function recordFailed(step, tree, { ids, tests }, cwd = process.cwd()) {
  const message = `${step}: failed

${JSON.stringify({ ids: [...ids].sort(), tests: [...tests].sort() })}`;
  const commit = git(['-c', 'user.name=pnpm check', '-c', 'user.email=check@localhost', 'commit-tree', tree, '-m', message], cwd);
  git(['update-ref', failedRef(step), commit], cwd);
}

/**
 * The last failed run of `step` that was kept, or null: `{ tree, base, at, failedTests, owed }` (the snapshot, the
 * record's commit and date, the ids of the failed tests, and their test-list lines). A record from before the
 * titles was a bare list of ids: it reads with `owed: []`.
 */
export function failedRun(step, cwd = process.cwd()) {
  try {
    const tree = git(['rev-parse', `${failedRef(step)}^{tree}`], cwd);
    const base = git(['rev-parse', failedRef(step)], cwd);
    const at = git(['log', '-1', '--format=%cd', '--date=format:%Y-%m-%d %H:%M', failedRef(step), '--'], cwd);
    const body = JSON.parse(git(['log', '-1', '--format=%b', failedRef(step), '--'], cwd) || '[]');
    const { ids, tests } = Array.isArray(body) ? { ids: body, tests: [] } : body;
    return { tree, base, at, failedTests: ids ?? [], owed: tests ?? [] };
  } catch {
    return null;
  }
}

/** Forgets the failed run of `step`. */
export function clearFailed(step, cwd = process.cwd()) {
  try {
    git(['update-ref', '-d', failedRef(step)], cwd);
  } catch { /* none kept */ }
}

// Browser tests passed by hand (ADR 0023, amendment of 2026-10-26 (no second run)): the snapshot they passed on and
// the tests, as a commit held by a local ref like the failed runs.
const PASSED_REF = `${RECORDS}/passed-e2e`;

/** Records that `tests` (`{ line, file, tags }`) passed on the snapshot `tree`. */
export function recordPassed(tree, tests, cwd = process.cwd()) {
  const sorted = [...tests].sort((a, b) => (a.line < b.line ? -1 : a.line > b.line ? 1 : 0)).map(({ line, file, tags }) => ({ line, file, tags }));
  const message = `e2e: passed by hand

${JSON.stringify({ tests: sorted })}`;
  const commit = git(['-c', 'user.name=pnpm check', '-c', 'user.email=check@localhost', 'commit-tree', tree, '-m', message], cwd);
  git(['update-ref', PASSED_REF, commit], cwd);
}

/** The recorded passed tests, or null: `{ tree, base, at, tests }`. */
export function passedRun(cwd = process.cwd()) {
  try {
    const tree = git(['rev-parse', `${PASSED_REF}^{tree}`], cwd);
    const base = git(['rev-parse', PASSED_REF], cwd);
    const at = git(['log', '-1', '--format=%cd', '--date=format:%Y-%m-%d %H:%M', PASSED_REF, '--'], cwd);
    const { tests } = JSON.parse(git(['log', '-1', '--format=%b', PASSED_REF, '--'], cwd));
    return { tree, base, at, tests };
  } catch {
    return null;
  }
}

/** Forgets the passed tests. */
export function clearPassed(cwd = process.cwd()) {
  try {
    git(['update-ref', '-d', PASSED_REF], cwd);
  } catch { /* none kept */ }
}

/** The passed tests a plan does not reach: none for a full run; a test goes when its spec or one of its areas is in the plan. */
export function stillPassed(tests, plan) {
  if (plan.e2e === 'all') return [];
  return tests.filter((test) => !plan.specs.has(test.file) && !test.tags.some((tag) => plan.areas.has(tag)));
}

/** The recorded passed tests no change since the record reaches, with the record's date, or null without a record. */
export function passedSince(tree, cwd = process.cwd()) {
  const run = passedRun(cwd);
  if (!run) return null;
  const raw = changedSince(run.tree, tree, cwd);
  const { changed } = forBrowserTests(raw, run.tree, tree, cwd);
  const plan = planFor(changed, { e2eServerLoads: e2eServerLoads(cwd) });
  textsRunUi(plan, raw); // the same browser plan check.mjs runs, so no credited test is left out of it
  return { at: run.at, tests: stillPassed(run.tests, plan) };
}

/** The tests still passed, minus those a run reported, plus the ones that run passed. */
export function carryPassed(still, reported) {
  const named = new Set(reported.map((test) => test.line));
  const passed = reported.filter((test) => test.status === 'passed').map(({ line, file, tags }) => ({ line, file, tags }));
  return [...still.filter((test) => !named.has(test.line)), ...passed].sort((a, b) => (a.line < b.line ? -1 : a.line > b.line ? 1 : 0));
}

/**
 * The failed tests a failed browser step may keep for `--failed` (Playwright's last run, `.last-run.json`), or none:
 * only a report Playwright wrote during the step (`writtenAt` after `startedAt`; a server that didn't start, a setup
 * that crashed or Ctrl-C leave an older file), of a run that ended as failed with a list, and only when Playwright
 * can't have stopped early (`stopsEarly`: maxFailures set), which would leave unrun tests out of every list.
 * Returns `{ failedTests, why }`: the list, or null and why not.
 */
export function keptFailures({ lastRun, writtenAt, startedAt, stopsEarly }) {
  if (!lastRun || writtenAt === null || writtenAt < startedAt) return { failedTests: null, why: "Playwright's last report is from an earlier run" };
  if (lastRun.status !== 'failed' || !(lastRun.failedTests?.length > 0)) return { failedTests: null, why: `Playwright's run ended as ${lastRun.status} without a list of failed tests` };
  if (stopsEarly) return { failedTests: null, why: 'Playwright may have stopped early (maxFailures), so some tests never ran' };
  return { failedTests: lastRun.failedTests, why: null };
}

/**
 * Whether a passing rerun of the failed browser tests makes the browser step green: only on the snapshot the
 * kept failed run ran on, and only when Playwright's last run is that run (the same failed tests). `{ renews, why }`.
 */
export function failedRerunRenews(kept, tree, failedTests) {
  if (!kept) return { renews: false, why: 'no failed run of pnpm check is kept' };
  if (kept.tree !== tree) return { renews: false, why: 'the files changed since the failed run' };
  if (JSON.stringify([...failedTests].sort()) !== JSON.stringify(kept.failedTests)) return { renews: false, why: "Playwright's last run is not the failed run of pnpm check" };
  return { renews: true, why: 'the same files as the failed run' };
}

const E2E_SERVER = 'apps/server/test/e2e-server.ts';

/**
 * The files under apps/server/test that the browser tests' server loads: e2e-server.ts and the test files it
 * imports, followed through their imports (amendment of 2026-10-24). Imports of src/ and packages are not followed.
 */
export function e2eServerLoads(cwd = process.cwd()) {
  const loads = new Set();
  const visit = (path) => {
    if (loads.has(path) || !existsSync(join(cwd, path))) return;
    loads.add(path);
    const dir = path.slice(0, path.lastIndexOf('/'));
    for (const [, spec] of readFileSync(join(cwd, path), 'utf8').matchAll(/(?:from|import)\s*\(?\s*['"](\.{1,2}\/[^'"]+)['"]/g)) {
      const target = posix.normalize(`${dir}/${spec}`);
      if (!target.startsWith('apps/server/test/')) continue;
      // './x.js' is x.ts; './x' is x.ts or x/index.ts; anything else (a .json) as it is.
      if (target.endsWith('.js')) visit(target.replace(/\.js$/, '.ts'));
      else if (/\.\w+$/.test(target)) visit(target);
      else for (const candidate of [`${target}.ts`, `${target}/index.ts`]) visit(candidate);
    }
  };
  visit(E2E_SERVER);
  return loads;
}

const TEXTS = /^apps\/web\/src\/i18n\/locales\/[\w-]+\.json$/;
const WEB_SOURCES = 'apps/web/src';

/** The top-level groups of a texts file as it is in a commit or tree; none when the file isn't there. */
function textGroups(at, path, cwd) {
  try {
    return JSON.parse(git(['show', `${at}:${path}`], cwd));
  } catch {
    return {};
  }
}

/** The web client's source files, without the texts themselves. */
function webSources(cwd, dir = WEB_SOURCES) {
  return readdirSync(join(cwd, dir), { withFileTypes: true }).flatMap((entry) => {
    const path = `${dir}/${entry.name}`;
    if (entry.isDirectory()) return webSources(cwd, path);
    return /\.tsx?$/.test(entry.name) ? [path] : [];
  });
}

/**
 * The changed files as the browser tests should see them: a changed texts file (i18n/locales) alone would run
 * every browser test, so it is replaced by the source files that name a key of the groups whose texts changed
 * ('sites.title', `import.status.${…}`). They then count like any changed file: a page runs its areas, shared
 * code runs the tests that import it and the @smoke browser tests. When a changed group is named by no file (or
 * there is no base to compare with), the texts file stays and counts as shared UI code, so ui-quality's page
 * checks and @smoke run (ADR 0023, amendment of 2026-12-11). Returns `{ changed, note }`.
 */
export function forBrowserTests(changed, base, tree, cwd = process.cwd()) {
  const texts = changed.filter((path) => TEXTS.test(path));
  if (texts.length === 0 || !base || !tree) return { changed, note: null };

  const groups = new Set();
  for (const path of texts) {
    const [before, after] = [textGroups(base, path, cwd), textGroups(tree, path, cwd)];
    for (const group of new Set([...Object.keys(before), ...Object.keys(after)])) {
      if (JSON.stringify(before[group]) !== JSON.stringify(after[group])) groups.add(group);
    }
  }
  const sources = webSources(cwd).map((path) => [path, readFileSync(join(cwd, path), 'utf8')]);
  const users = new Set();
  for (const group of groups) {
    const named = new RegExp(`['"\`]${group}\\.`);
    const using = sources.filter(([, text]) => named.test(text)).map(([path]) => path);
    if (using.length === 0) return { changed, note: null };
    for (const path of using) users.add(path);
  }
  return {
    changed: [...new Set([...changed.filter((path) => !TEXTS.test(path)), ...users])],
    note: `texts changed in ${[...groups].sort().join(', ') || 'no group'}: the browser tests count the ${users.size} source file(s) that use them as changed`,
  };
}

/**
 * The tests of a Playwright `--list` output as `--test-list` lines: without the project, the position and
 * the trailing tags.
 */
export function listedTests(stdout) {
  return stdout
    .split(/\r?\n/)
    .filter((line) => line.startsWith('  [') && line.includes('] › '))
    .map((line) =>
      line
        .replace(/^ {2}\[[^\]]*\] › /, '')
        .replace(/^([^›]*?):\d+:\d+/, '$1')
        .replace(/(?: @\S+)+$/, ''),
    );
}

/**
 * One test list from the planned tests plus the owed (previously failed) ones that still exist, in the order of
 * `all`, without the `credited` ones (passed by hand: ADR 0023, amendment of 2026-10-26 (no second run)); `dropped`
 * are the owed tests that no longer exist, `left` how many lines the credit removed.
 */
export function browserTestList({ all, planned, owed, credited = [] }) {
  const wanted = new Set([...planned, ...owed.filter((line) => all.includes(line))]);
  const lines = all.filter((line) => wanted.has(line));
  const skip = new Set(credited);
  return { lines: lines.filter((line) => !skip.has(line)), dropped: owed.filter((line) => !all.includes(line)), left: lines.filter((line) => skip.has(line)).length };
}

/** The arguments after `--tests` (all Playwright's), or why `--tests` can't run (ADR 0023, amendment of 2026-10-26 (no second run)). */
export function testsFilter(args) {
  const at = args.indexOf('--tests');
  const clash = args.slice(0, at).find((arg) => ['--failed', '--full', '--dry', '--base', '--files'].includes(arg));
  if (clash) return { error: `--tests can't be combined with ${clash}` };
  const filter = args.slice(at + 1);
  if (filter.length === 0) return { error: 'pnpm check --tests <files, file:line or --grep "…">: name the browser tests to run' };
  return { filter };
}

/**
 * Arguments as one command line for a shell (only when pnpm's own path isn't known, else they go as an array):
 * single-quoted on POSIX; on Windows quoted where cmd.exe would split or pipe, and refused where it would change them
 * (`"` and `%` can't be escaped reliably).
 */
export function shellArgs(args, platform = process.platform) {
  if (platform !== 'win32') return { command: args.map((arg) => `'${arg.replaceAll("'", "'\\''")}'`).join(' ') };
  if (args.some((arg) => /["%]/.test(arg))) return { error: "--tests: a filter with \" or % can't be passed through cmd.exe; run it through pnpm check" };
  return { command: args.map((arg) => (arg === '' || /[\s|&<>^()]/.test(arg) ? `"${arg}"` : arg)).join(' ') };
}

/** The tests of a Playwright report to record as passed, or null and why not when the report isn't from this run. */
export function passedToRecord({ report, writtenAt, startedAt }) {
  if (!report || writtenAt === null || writtenAt < startedAt) return { reported: null, why: "Playwright's report is from an earlier run" };
  return { reported: reportedTests(report), why: null };
}
