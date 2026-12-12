// The server tests' databases (ADR 0023): the global setup builds one migrated template per run and every test file
// clones its database from it. A clone must carry the template's schema (ours and Graphile Worker's) and stay apart
// from the other clones.
import { fileURLToPath } from 'node:url';
import { readMigrationFiles } from 'drizzle-orm/migrator';
import { describe, expect, it } from 'vitest';
import { findChangedMigrations } from '../src/db/migrate.js';
import { createTestDatabase, databaseReachable } from './support.js';

const migrations = fileURLToPath(new URL('../drizzle', import.meta.url));

describe.skipIf(!(await databaseReachable()))('the server test database', () => {
  it('is cloned from this run’s template and carries the migrated and Graphile Worker schemas', async () => {
    const template = process.env.DIVEHUB_SERVER_TEST_TEMPLATE;
    const clonePrefix = process.env.DIVEHUB_SERVER_TEST_CLONE_PREFIX;
    expect(template).toBeTruthy();
    expect(clonePrefix).toBeTruthy();
    const t = await createTestDatabase();
    try {
      const { rows: [current] } = await t.pool.query<{ name: string }>('select current_database() as name');
      expect(current!.name.startsWith(clonePrefix!)).toBe(true);
      expect(current!.name).not.toBe(template);
      // Every migration on disk is applied, so the clone carries the schema rather than an empty one.
      expect(await findChangedMigrations(t.pool, migrations)).toEqual([]);
      const expected = readMigrationFiles({ migrationsFolder: migrations }).length;
      const { rows } = await t.pool.query<{ n: number }>('select count(*)::int as n from drizzle.__drizzle_migrations');
      expect(rows[0]!.n).toBe(expected);
      // Graphile Worker's schema is migrated too; the tests' apps start a worker against it.
      const { rows: [worker] } = await t.pool.query<{ table: string | null }>(`select to_regclass('graphile_worker.migrations') as table`);
      expect(worker!.table).toBe('graphile_worker.migrations');
    } finally {
      await t.drop();
    }
  });

  it('gives two clones data of their own', async () => {
    const one = await createTestDatabase();
    const two = await createTestDatabase();
    try {
      await one.pool.query('create table only_in_the_first_clone (id int)');
      const { rows: [other] } = await two.pool.query<{ table: string | null }>(`select to_regclass('public.only_in_the_first_clone') as table`);
      expect(other!.table).toBeNull();
    } finally {
      await one.drop();
      await two.drop();
    }
  });
});
