// Shared helpers for tests against PostgreSQL: a throwaway database per test file, the app with
// real Better Auth, and signing in through the HTTP API. Skipped when PostgreSQL is unreachable (see databaseReachable).
import { createHash } from 'node:crypto';
import { mkdtemp, rm } from 'node:fs/promises';
import { createRequire } from 'node:module';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import pg from 'pg';
import type { FastifyServerOptions, LightMyRequestResponse } from 'fastify';
import { createAuth, type Auth } from '../src/auth/auth.js';
import { buildApp, createServer } from '../src/app.js';
import { createServices } from '../src/compose.js';
import type { BillingConfig, EmailConfig, FcmConfig } from '../src/config.js';
import type { StripeFetch } from '../src/billing/stripe.js';
import type { MailProvider } from '../src/mail/mail.js';
import { createMailProvider, type MailFetch } from '../src/mail/resend.js';
import type { DiverVisibility } from '../src/vocabulary.js';
import { createDb, type Db } from '../src/db/client.js';
import { migrateDatabase } from '../src/db/migrate.js';
import { listenToChanges } from '../src/revisions/revisions.js';
import type { SiteSourceAdapter } from '../src/sites/import/site-source.js';
import type { ImportSource } from '../src/sites/sources.js';
import { createSecretBox } from '../src/secrets/secret-box.js';
import type { ProviderAdapter } from '../src/providers/provider.js';
import { createSsiAdapter } from '../src/providers/ssi/ssi-adapter.js';
import { createSsiClient } from '../src/providers/ssi/ssi-client.js';
import { createLocalBlobStore } from '../src/storage/blob-store.js';
import { createFakeSsi, type FakeSsi } from './fake-ssi.js';
import { cloneTemplateDatabase, databaseUrlFor, dropDatabase } from './template-database.js';
import { resolveTestDatabaseUrl } from './test-database-url.js';

const baseDbUrl = resolveTestDatabaseUrl();
export const BASE_URL = 'http://localhost:3000';
/** A password that satisfies the length rule (ADR 0011). */
export const PASSWORD = 'correct horse battery staple';

let skipWarned = false;

type SerializerFactory = NonNullable<NonNullable<NonNullable<FastifyServerOptions['schemaController']>['compilersFactory']>['buildSerializer']>;
type SerializerCompiler = ReturnType<SerializerFactory>;
type Serializer = ReturnType<SerializerCompiler>;

// Resolved through fastify so the cache wraps the exact compiler Fastify's default schemaController uses; a separate
// direct dependency could drift from the one production resolves.
const fastifyRequire = createRequire(createRequire(import.meta.url).resolve('fastify'));
const defaultSerializerFactory = (fastifyRequire('@fastify/fast-json-stringify-compiler') as () => SerializerFactory)();
const serializerCache = new Map<string, Map<string, Serializer>>();
const hashOf = (value: unknown) => createHash('sha1').update(JSON.stringify(value) ?? '').digest('hex');

/**
 * The test apps' response serializer compiler, cached per worker: every test app has the same schemas, so compiling
 * each route's serializer again (fast-json-stringify's meta-schema validation dominates `app.ready()`) is wasted work
 * that costs the suite about 100 s. The outer key is the external schemas and options, the inner key the route
 * schema, so a schema change always compiles a new serializer (test/serializer-cache.test.ts pins both).
 */
export const cachedSerializerFactory: SerializerFactory = (externalSchemas, options) => {
  const compile = defaultSerializerFactory(externalSchemas, options);
  const bucketKey = hashOf([externalSchemas, options]);
  const bucket = serializerCache.get(bucketKey) ?? new Map<string, Serializer>();
  serializerCache.set(bucketKey, bucket);
  return (route) => {
    const routeKey = hashOf([route.schema]);
    const cached = bucket.get(routeKey);
    if (cached) return cached;
    const serializer = compile(route);
    bucket.set(routeKey, serializer);
    return serializer;
  };
};

/** A server whose response serializers are shared across the test apps in this worker (see cachedSerializerFactory). */
export const createTestServer = (options: FastifyServerOptions = {}) =>
  createServer({
    ...options,
    schemaController: {
      ...options.schemaController,
      compilersFactory: { ...options.schemaController?.compilersFactory, buildSerializer: cachedSerializerFactory },
    },
  });

/**
 * Whether the database tests can run. Without PostgreSQL they are skipped with a warning; with REQUIRE_DATABASE=1
 * (CI) an unreachable database fails the file instead, so a broken test database URL never passes as skipped tests.
 */
export async function databaseReachable(): Promise<boolean> {
  const client = new pg.Client({ connectionString: baseDbUrl, connectionTimeoutMillis: 2000 });
  try {
    await client.connect();
    await client.end();
    return true;
  } catch (error) {
    if (process.env.REQUIRE_DATABASE === '1') throw new Error(`REQUIRE_DATABASE is set but PostgreSQL is unreachable at ${new URL(baseDbUrl).host}`, { cause: error });
    // Straight to stderr: Vitest doesn't print the console of a file whose tests were all skipped.
    if (!skipWarned) process.stderr.write(`\nPostgreSQL is unreachable at ${new URL(baseDbUrl).host}: the database tests are SKIPPED, not passed.\n`);
    skipWarned = true;
    return false;
  }
}

export interface TestDatabase {
  db: Db;
  pool: pg.Pool;
  dataDir: string;
  drop(): Promise<void>;
}

/** A fresh database with every migration, or those of `migrationsFolder` (a migration's data test stops before it). */
export async function createTestDatabase(options: { migrationsFolder?: string } = {}): Promise<TestDatabase> {
  const name = cloneName();
  // The run's template is built once by test/global-setup.ts; a data test that needs another migration state keeps
  // its own database and applies that folder's migrations.
  const url = options.migrationsFolder
    ? await createEmptyDatabase(name)
    : await cloneTemplateDatabase({ databaseUrl: baseDbUrl, template: serverTestTemplate(), databaseName: name });
  const { db, pool } = createDb(url);
  if (options.migrationsFolder) await migrateDatabase(db, pool, options.migrationsFolder);
  const dataDir = await mkdtemp(join(tmpdir(), 'divehub-test-'));
  return {
    db, pool, dataDir,
    async drop() {
      await pool.end();
      await dropDatabase(baseDbUrl, name);
      await rm(dataDir, { recursive: true, force: true });
    },
  };
}

let clones = 0;
/** A database name no other worker or run uses; the run's prefix lets the global teardown drop what a failed file leaves. */
function cloneName(): string {
  clones += 1;
  return `${process.env.DIVEHUB_SERVER_TEST_CLONE_PREFIX ?? 'divehub_test_'}${process.pid.toString(36)}_${clones}`;
}

/** The template the global setup migrated for this run; a worker that has none was not started through vitest. */
function serverTestTemplate(): string {
  const template = process.env.DIVEHUB_SERVER_TEST_TEMPLATE;
  if (!template) throw new Error('the server test template is missing: run the tests through vitest so test/global-setup.ts builds it');
  return template;
}

async function createEmptyDatabase(name: string): Promise<string> {
  const admin = new pg.Client({ connectionString: baseDbUrl });
  admin.on('error', (error) => console.error('PostgreSQL connection error', error));
  await admin.connect();
  try {
    await admin.query(`create database ${name}`);
  } finally {
    await admin.end();
  }
  return databaseUrlFor(baseDbUrl, name);
}

export function createTestAuth(
  db: Db,
  options: { rateLimit?: boolean; registrationOpen?: boolean; mail?: MailProvider } = {},
): Auth {
  return createAuth({ db, baseUrl: BASE_URL, secret: 'test-secret-with-enough-entropy-0123456789abcdef', ...options });
}

/** Sources that must not be reached: tests that import pass their own stand-ins. */
export const unreachable = (source: ImportSource): SiteSourceAdapter => ({
  source, fetch: () => Promise.reject(new Error(`the test reached the ${source} Source`)),
});

/** A key for DIVEHUB_ENCRYPTION_KEY in tests (32 bytes). */
export const TEST_ENCRYPTION_KEY = Buffer.alloc(32, 7);

/**
 * The app's clock in tests and the browser tests' server: sleeping skips ahead instead of waiting and is recorded in
 * `slept`. It runs with real time and only skips forward, until a test sets it back with `reset`; a `stopped` clock
 * moves only by skips and sleeps, for a test that checks how long something waited.
 */
export function resettableClock({ stopped = false } = {}) {
  const start = Date.now();
  let skipped = 0;
  const slept: number[] = [];
  return {
    slept,
    now: () => (stopped ? start : Date.now()) + skipped,
    async sleep(ms: number) { slept.push(ms); skipped += ms; },
    skip(ms: number) {
      if (ms < 0) throw new Error('the clock only skips forward; use reset() for real time');
      skipped += ms;
    },
    /** Back to real time. */
    reset() { skipped = 0; },
  };
}

export async function createTestApp(t: TestDatabase, options: {
  rateLimit?: boolean; webDir?: string; siteSources?: Partial<Record<ImportSource, SiteSourceAdapter>>;
  /** SSI as tests see it (default: a fresh fake); `encryptionKey: null` runs without DIVEHUB_ENCRYPTION_KEY. */
  fakeSsi?: FakeSsi; encryptionKey?: Buffer | null;
  /** Providers besides SSI, such as the test-only hand-over adapter (never in production). */
  extraProviders?: ProviderAdapter[];
  /** The leases' clock; two app instances on one database share one (default: a fresh skipping clock). */
  clock?: ReturnType<typeof resettableClock>;
  /** A test's change to the SSI adapter, such as which way its fields travel. */
  ssi?: (adapter: ProviderAdapter) => ProviderAdapter;
  /** The app's upload cap (default 64 MiB); the setup restore route ignores it, which a test checks with a tiny one. */
  maxUploadBytes?: number;
  /** What the setup restore route does after its success answer (production: the process exits). */
  onRestored?: () => void;
  /** FCM push config (ADR 0085); tests that want push configured pass one, otherwise it is off. */
  fcm?: FcmConfig;
  /** Transactional mail config (hosted plan §6.1); tests pass one with a `mailFetch` stand-in, otherwise it is off. */
  email?: EmailConfig;
  /** Where the Resend HTTP goes in tests; production passes nothing and uses the global fetch. */
  mailFetch?: MailFetch;
  /** Resend's endpoint in tests, so a captured request names the overridden endpoint. */
  mailUrl?: string;
  /** DIVEHUB_REGISTRATION_OPEN (hosted plan §6.2); needs `email` and a mail stand-in for verification. */
  registrationOpen?: boolean;
  /** Billing (hosted-DiveHub plan §4); tests that want the paywall on pass a full `BillingConfig`, otherwise every feature is free. */
  billing?: BillingConfig;
  /** Where Stripe's HTTP goes in tests; production uses the global fetch. */
  stripeFetch?: StripeFetch;
  /** Stripe's API base in tests, so a captured request names the overridden endpoint. */
  stripeUrl?: string;
  /** Who may see a Diver's contact details (ADR 0088); instance when not set. */
  diverVisibility?: DiverVisibility;
} = {}) {
  const {
    webDir, siteSources, fakeSsi = createFakeSsi(), encryptionKey = TEST_ENCRYPTION_KEY, extraProviders = [], clock = resettableClock(), ssi = (a) => a,
    maxUploadBytes = 1 << 26, onRestored, fcm, email, mailFetch, mailUrl, registrationOpen, billing, stripeFetch, stripeUrl, diverVisibility, ...authOptions
  } = options;
  // SSI keeps its last logbook read for two minutes (ADR 0027); a test that changes the fake SSI behind Dive Hub's back
  // moves this clock on, as if the change happened a while later. Pauses between actions are skipped and recorded.
  const ssiClock = { now: 0, advance(ms: number) { this.now += ms; } };
  const mailer = email
    ? createMailProvider(email, { ...(mailFetch && { fetch: mailFetch }), ...(mailUrl && { url: mailUrl }) })
    : undefined;
  const services = createServices({
    db: t.db,
    auth: createTestAuth(t.db, {
      ...authOptions, ...(registrationOpen !== undefined && { registrationOpen }), ...(mailer && { mail: mailer }),
    }),
    blobs: createLocalBlobStore(t.dataDir), secrets: createSecretBox(encryptionKey ?? undefined),
    dataDir: t.dataDir, databaseUrl: t.pool.options.connectionString!, encryptionKey: encryptionKey ?? undefined,
    siteSources: siteSources ?? { osm: unreachable('osm'), wikidata: unreachable('wikidata'), ssi: unreachable('ssi') },
    adapters: [
      ssi(createSsiAdapter({
        client: createSsiClient({ url: 'https://ssi.invalid/app/a21.php', fetch: fakeSsi.fetch }),
        now: () => ssiClock.now,
      })),
      ...extraProviders,
    ],
    clock,
    live: { connectionString: t.pool.options.connectionString! },
    baseUrl: BASE_URL,
    registrationOpen: registrationOpen ?? false,
    ...(fcm && { fcm }),
    ...(email && { email }),
    ...(mailFetch && { mailFetch }),
    ...(mailUrl && { mailUrl }),
    ...(billing && { billing }),
    ...(stripeFetch && { stripeFetch }),
    ...(stripeUrl && { stripeUrl }),
    ...(diverVisibility && { diverVisibility }),
  });
  const app = await buildApp({
    ...services, baseUrl: BASE_URL, maxUploadBytes, webDir, ...(onRestored && { onRestored }),
  }, createTestServer());
  return { ...services, app, fakeSsi, ssiClock, clock, pauses: clock.slept };
}

/**
 * For a test that builds services without createTestApp: its Revisions are written, and no Provider queue hears them.
 * Without it the test passes only when an earlier file in the shared pool built a provider layer.
 */
export const listenToNoChanges = () => listenToChanges({ diveChanged: async () => {}, siteRevisionWritten: async () => {}, siteChanged: async () => {} });

/** Creates a User the way an admin would (Better Auth's admin API, server-side). */
export async function createUser(auth: Auth, email: string, role: 'user' | 'admin' = 'user') {
  // The admin vouches for the address, like the setup token and an invitation do, so the User needs no verification
  // even when open registration requires it (hosted plan §6.2).
  const { user } = await auth.api.createUser({
    body: { email, name: email.split('@')[0]!, password: PASSWORD, role, data: { emailVerified: true } },
  });
  return user;
}

/** The `cookie` request header that replays the cookies a response set. */
export const cookieHeader = (response: LightMyRequestResponse) =>
  response.cookies.map((c) => `${c.name}=${c.value}`).join('; ');

type App = Awaited<ReturnType<typeof createTestApp>>['app'];

/** Signs in through Better Auth's endpoint like the web client does; returns the session cookie header. */
export async function signIn(app: App, email: string, password = PASSWORD): Promise<string> {
  const response = await app.inject({
    method: 'POST', url: '/api/auth/sign-in/email', headers: { origin: BASE_URL },
    payload: { email, password },
  });
  if (response.statusCode !== 200) throw new Error(`sign-in failed: ${response.statusCode} ${response.body}`);
  return cookieHeader(response);
}

/** A multipart/form-data body with one file in the "file" field, as the web client uploads it. */
export function multipartFile(fileName: string, data: Uint8Array) {
  const boundary = `----divehub${Date.now()}`;
  const payload = Buffer.concat([
    Buffer.from(`--${boundary}\r\nContent-Disposition: form-data; name="file"; filename="${fileName}"\r\nContent-Type: application/octet-stream\r\n\r\n`),
    Buffer.from(data),
    Buffer.from(`\r\n--${boundary}--\r\n`),
  ]);
  return { payload, headers: { 'content-type': `multipart/form-data; boundary=${boundary}` } };
}
