// The server tests' database template (ADR 0023): the run builds one migrated database here and every test file
// clones from it, instead of running the migrations in each of about 150 test files. The template and the clones are
// dropped when the run ends, and a run that was killed leaves names that the next run reaps.
import pg from 'pg';
import { fileURLToPath } from 'node:url';
import { ensureTemplateDatabase } from './template-database.js';
import { resolveTestDatabaseUrl } from './test-database-url.js';

const TEMPLATE_PREFIX = 'divehub_tpl';
const CLONE_PREFIX = 'divehub_clone';
/** A killed run cannot drop its databases; the next run drops those older than this. A check takes well under it. */
const STALE_AFTER_MS = 2 * 60 * 60 * 1000;

/**
 * Builds this run's template and tells the worker processes where it is. The browser tests keep a template across
 * runs; the server tests drop theirs, so no database outlives a run that ended or failed.
 */
export default async function setup(): Promise<() => Promise<void>> {
  const databaseUrl = resolveTestDatabaseUrl();
  if (!(await reachable(databaseUrl))) {
    if (process.env.REQUIRE_DATABASE === '1') throw new Error(`REQUIRE_DATABASE is set but PostgreSQL is unreachable at ${new URL(databaseUrl).host}`);
    return async () => {};
  }
  const runTag = `${Date.now().toString(36)}_${process.pid.toString(36)}`;
  const clonePrefix = `${CLONE_PREFIX}_${runTag}_`;
  await dropStaleDatabases(databaseUrl);
  const { template } = await ensureTemplateDatabase({
    databaseUrl,
    migrationsFolder: fileURLToPath(new URL('../drizzle', import.meta.url)),
    templatePrefix: `${TEMPLATE_PREFIX}_${runTag}`,
    runId: runTag,
  });
  // Each worker forks after the global setup; it inherits these and clones with the prefix, so the teardown finds them.
  process.env.DIVEHUB_SERVER_TEST_TEMPLATE = template;
  process.env.DIVEHUB_SERVER_TEST_CLONE_PREFIX = clonePrefix;
  return async () => dropRunDatabases(databaseUrl, template, clonePrefix);
}

/** Whether PostgreSQL answers; the database tests skip (or, with REQUIRE_DATABASE, fail) when it does not. */
async function reachable(databaseUrl: string): Promise<boolean> {
  const client = new pg.Client({ connectionString: databaseUrl, connectionTimeoutMillis: 2000 });
  try {
    await client.connect();
    return true;
  } catch {
    return false;
  } finally {
    await client.end().catch(() => {});
  }
}

/** The run a template or clone name was made for, from the timestamp in its name; null for a name this setup did not make. */
function runStartedAt(name: string): number | null {
  const match = /^divehub_(?:tpl|clone)_([0-9a-z]+)_/.exec(name);
  const ms = match ? Number.parseInt(match[1]!, 36) : Number.NaN;
  return Number.isFinite(ms) ? ms : null;
}

/** Drops templates and clones of runs that were killed before they could clean up; a concurrent run is far younger. */
async function dropStaleDatabases(databaseUrl: string): Promise<void> {
  const admin = new pg.Client({ connectionString: databaseUrl });
  admin.on('error', (error) => console.error('PostgreSQL connection error', error));
  await admin.connect();
  try {
    const { rows } = await admin.query<{ datname: string }>(
      'select datname from pg_database where datname like $1 or datname like $2',
      [`${TEMPLATE_PREFIX}_%`, `${CLONE_PREFIX}_%`],
    );
    const now = Date.now();
    for (const { datname } of rows) {
      const startedAt = runStartedAt(datname);
      if (startedAt !== null && now - startedAt > STALE_AFTER_MS) await drop(admin, datname);
    }
  } finally {
    await admin.end();
  }
}

/** Drops this run's template and any clone that a worker did not drop (a failed or killed test file leaves one). */
async function dropRunDatabases(databaseUrl: string, template: string, clonePrefix: string): Promise<void> {
  const admin = new pg.Client({ connectionString: databaseUrl });
  admin.on('error', (error) => console.error('PostgreSQL connection error', error));
  await admin.connect();
  try {
    const { rows } = await admin.query<{ datname: string }>('select datname from pg_database where datname like $1', [`${clonePrefix}%`]);
    for (const { datname } of rows) await drop(admin, datname);
    await drop(admin, template);
  } finally {
    await admin.end();
  }
}

async function drop(admin: pg.Client, name: string): Promise<void> {
  await admin.query(`drop database if exists ${name} with (force)`).catch((error: unknown) => {
    process.stderr.write(`the test run could not drop ${name}: ${String(error)}\n`);
  });
}
