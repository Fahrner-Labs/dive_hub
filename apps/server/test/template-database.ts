// Template databases for the tests (ADR 0023): one migrated database per migration state, cloned for each test
// database (`CREATE DATABASE ... TEMPLATE ...`) instead of running the migrations again. The browser tests keep their
// template across runs; the server tests build one per run (see test/global-setup.ts). The name carries the key, so a
// new or changed migration never hides behind an old template.
import { createHash } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { dirname, join } from 'node:path';
import { readMigrationFiles } from 'drizzle-orm/migrator';
import pg from 'pg';
import { createDb } from '../src/db/client.js';
import { migrateDatabase } from '../src/db/migrate.js';

/** Bumped when this setup changes in a way the migrations do not show; a cached template is then rebuilt. */
const TEMPLATE_FORMAT = 1;
/** A PostgreSQL advisory lock for building and cloning the templates; not the app's migration lock. */
export const TEMPLATE_LOCK = 4_242_002;

/** A database name that needs no quoting. */
export function identifier(name: string): string {
  if (!/^[a-z0-9_]+$/.test(name)) throw new Error(`a database name must be plain: ${name}`);
  return name;
}

/** Graphile Worker migrates its own schema when the template is built; a new version must build a new template. */
function workerVersion(): string {
  const require = createRequire(import.meta.url);
  const packageFile = join(dirname(require.resolve('graphile-worker')), '..', 'package.json');
  return (JSON.parse(readFileSync(packageFile, 'utf8')) as { version: string }).version;
}

/**
 * What a template can be reused for: the migrations' own hashes (a changed file changes its hash), this setup's format
 * and Graphile Worker's version, whose schema is migrated too.
 */
export function migrationKey(migrationsFolder: string): string {
  const hash = createHash('sha256');
  hash.update(`template:${TEMPLATE_FORMAT}\nworker:${workerVersion()}\n`);
  for (const migration of readMigrationFiles({ migrationsFolder })) hash.update(`${migration.folderMillis}:${migration.hash}\n`);
  return hash.digest('hex');
}

/** `<prefix>_<first 32 hex chars>`: PostgreSQL identifiers stop at 63 characters. */
export function templateDatabaseName(key: string, prefix: string): string {
  return identifier(`${prefix}_${key.slice(0, 32)}`);
}

export const databaseUrlFor = (databaseUrl: string, name: string): string => {
  const url = new URL(databaseUrl);
  url.pathname = `/${name}`;
  return url.toString();
};

export interface TemplateDatabase {
  template: string;
  /** True when an earlier call built this template; false when this call built it. */
  reusedTemplate: boolean;
}

/**
 * Creates (or reuses) the migrated template for `migrationsFolder`. Every caller takes the same advisory lock, so
 * concurrent runs build their template once and run the migrations once. A prefix unique to a run builds a template
 * that no other run can see. A template whose key does not match is dropped and built again.
 */
export async function ensureTemplateDatabase(options: {
  databaseUrl: string;
  migrationsFolder: string;
  templatePrefix: string;
  /** A run's name, recorded in the template's comment; a later run with the same template checks it once more. */
  runId: string;
}): Promise<TemplateDatabase> {
  if (!/^[A-Za-z0-9_-]+$/.test(options.runId)) throw new Error(`a run id must be plain: ${options.runId}`);
  const key = migrationKey(options.migrationsFolder);
  const template = templateDatabaseName(key, options.templatePrefix);
  const admin = new pg.Client({ connectionString: options.databaseUrl });
  admin.on('error', (error) => console.error('PostgreSQL connection error', error));
  await admin.connect();
  try {
    await admin.query('select pg_advisory_lock($1)', [TEMPLATE_LOCK]);
    try {
      const reusedTemplate = await ensureTemplate(admin, options.databaseUrl, template, key, options.runId, options.migrationsFolder);
      return { template, reusedTemplate };
    } finally {
      await admin.query('select pg_advisory_unlock($1)', [TEMPLATE_LOCK]).catch(() => {});
    }
  } finally {
    await admin.end();
  }
}

/** Creates `databaseName` from `template` and returns its URL. The template must not be in the middle of a build. */
export async function cloneTemplateDatabase(options: {
  databaseUrl: string;
  template: string;
  databaseName: string;
}): Promise<string> {
  const databaseName = identifier(options.databaseName);
  const admin = new pg.Client({ connectionString: options.databaseUrl });
  admin.on('error', (error) => console.error('PostgreSQL connection error', error));
  await admin.connect();
  try {
    await admin.query(`drop database if exists ${databaseName} with (force)`);
    await admin.query(`create database ${databaseName} template ${options.template}`);
    return databaseUrlFor(options.databaseUrl, databaseName);
  } finally {
    await admin.end();
  }
}

/** Drops `name`, ending whatever still uses it; a name that is already gone is not an error. */
export async function dropDatabase(databaseUrl: string, name: string): Promise<void> {
  const admin = new pg.Client({ connectionString: databaseUrl });
  admin.on('error', (error) => console.error('PostgreSQL connection error', error));
  await admin.connect();
  try {
    await admin.query(`drop database if exists ${identifier(name)} with (force)`);
  } finally {
    await admin.end();
  }
}

/**
 * Builds the template when it is missing or from other migrations. A template from this run is reused as it is; one
 * from an earlier run gets the migrations once more (a no-op unless the database drifted), so a run never trusts a
 * template it did not check. The comment is written only after every migration passed, so a run that stopped midway
 * leaves a template without the key and the next run rebuilds it.
 */
export async function ensureTemplate(
  admin: pg.Client, databaseUrl: string, template: string, key: string, runId: string, migrationsFolder: string,
): Promise<boolean> {
  const { rows } = await admin.query<{ key: string | null }>(
    `select shobj_description(oid, 'pg_database') as key from pg_database where datname = $1`, [template]);
  const [builtFor, ranBy] = (rows[0]?.key ?? '').split(' ');
  if (builtFor === key && ranBy !== undefined) {
    if (ranBy !== runId) await migrateTemplate(databaseUrl, template, migrationsFolder, key, runId, admin);
    return true;
  }
  await admin.query(`drop database if exists ${template} with (force)`);
  await admin.query(`create database ${template}`);
  await migrateTemplate(databaseUrl, template, migrationsFolder, key, runId, admin);
  return false;
}

/** Runs the migrations once for this run, then records the key and run in the template's comment. */
async function migrateTemplate(
  databaseUrl: string, template: string, migrationsFolder: string, key: string, runId: string, admin: pg.Client,
): Promise<void> {
  const { db, pool } = createDb(databaseUrlFor(databaseUrl, template));
  try {
    await migrateDatabase(db, pool, migrationsFolder);
  } catch (error) {
    await pool.end().catch(() => {});
    await admin.query(`drop database if exists ${template} with (force)`).catch(() => {});
    throw error;
  }
  await pool.end();
  await admin.query(`comment on database ${template} is '${key} ${runId}'`);
}
