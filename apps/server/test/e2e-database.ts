// The browser tests' databases (ADR 0023): one migrated template per migration state, cloned for each e2e server
// (`CREATE DATABASE ... TEMPLATE ...`) instead of migrating every worker. The template's name carries the key, so a
// new or changed migration builds a new template and can never be hidden by an old one.
import { createDb } from '../src/db/client.js';
import { findChangedMigrations } from '../src/db/migrate.js';
import { cloneTemplateDatabase, ensureTemplateDatabase, identifier, templateDatabaseName as templateName } from './template-database.js';

export { migrationKey } from './template-database.js';

const TEMPLATE_PREFIX = 'divehub_e2e_template';

/** The e2e template's name: the default prefix keeps the browser tests' template, which outlives a run. */
export function templateDatabaseName(key: string, prefix = TEMPLATE_PREFIX): string {
  return templateName(key, prefix);
}

export interface E2eDatabase {
  /** The per-worker database, cloned from the template. */
  url: string;
  template: string;
  /** True when an earlier run built this template; false when this call built it. */
  reusedTemplate: boolean;
}

/**
 * Creates (or reuses) the migrated template and clones `databaseName` from it. Every caller takes the same advisory
 * lock while the template is built, so concurrent e2e servers build the template once, run the migrations once for the
 * run, and clone from it. A template whose key does not match is dropped and built again. The clone is checked against
 * the migration files before it is handed out.
 */
export async function createE2eDatabase(options: {
  databaseUrl: string;
  databaseName: string;
  migrationsFolder: string;
  /** Only tests change it, to keep their template apart. */
  templatePrefix?: string;
  /** The browser-test run the e2e servers share; a template's migrations run once per run. Defaults to the process. */
  runId?: string;
}): Promise<E2eDatabase> {
  const databaseName = identifier(options.databaseName);
  const { template, reusedTemplate } = await ensureTemplateDatabase({
    databaseUrl: options.databaseUrl,
    migrationsFolder: options.migrationsFolder,
    templatePrefix: options.templatePrefix ?? TEMPLATE_PREFIX,
    runId: options.runId ?? String(process.pid),
  });
  const url = await cloneTemplateDatabase({ databaseUrl: options.databaseUrl, template, databaseName });
  await checkClone(url, options.migrationsFolder);
  return { url, template, reusedTemplate };
}

/** A template must carry exactly the migrations on disk; a changed file would otherwise stop at the template. */
async function checkClone(databaseUrl: string, migrationsFolder: string): Promise<void> {
  const { pool } = createDb(databaseUrl);
  try {
    const changed = await findChangedMigrations(pool, migrationsFolder);
    if (changed.length > 0) throw new Error(`the e2e template is out of date: ${changed.join(', ')}`);
  } finally {
    await pool.end();
  }
}
