// The paywall's enforcement points (hosted-DiveHub plan §4.4): a Connection's automation writes and the Push runs refuse a
// User without the paid plan with `entitlement_required` and an offer; the worker skips a downgraded User's Connections.
// Tests run against the real database and the test ledger; the worker's jobs are run as the worker runs them.
import { eq, sql } from 'drizzle-orm';
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest';
import { connection, importJob, userEntitlement, waitingPush } from '../src/db/schema.js';
import { record } from '../src/providers/conflicts/conflict-service.js';
import { SCHEDULED_FETCH_TASK } from '../src/providers/dive-import/scheduled-fetch.js';
import { QUIET_MS, WAITING_PUSHES_TASK } from '../src/providers/waiting-push/waiting-push-queue.js';
import { scheduledFetchTask } from '../src/worker.js';
import { createFakeLedger } from './fake-ledger-provider.js';
import { makeSyntheticDive } from './fixtures/synthetic-dive.js';
import {
  BASE_URL, createTestApp, createTestDatabase, createUser, databaseReachable, multipartFile, signIn, type TestDatabase,
} from './support.js';

// A year per test: a Dive deleted earlier is not imported again.
let year = 3600;

describe.skipIf(!(await databaseReachable()))('the entitlement gates', () => {
  let t: TestDatabase;
  let ctx: Awaited<ReturnType<typeof createTestApp>>;
  let ann: string;
  let annId: string;
  let diverId: string;
  let connectionId: string;
  let diveId: string;
  let importId: string;
  const ledger = createFakeLedger({ imports: true });

  const call = (method: 'GET' | 'POST' | 'PATCH' | 'DELETE', url: string, payload?: object) =>
    ctx.app.inject({ method, url, headers: { cookie: ann, origin: BASE_URL }, ...(payload && { payload }) });
  const json = async <T>(method: 'GET' | 'POST' | 'PATCH' | 'DELETE', url: string, payload?: object) =>
    (await call(method, url, payload)).json() as T;
  const grant = (plan: 'free' | 'pro', status: 'none' | 'active' | 'past_due' | 'canceled', end: Date | null = null) =>
    t.db.insert(userEntitlement).values({ userId: annId, plan, status, currentPeriodEnd: end, updatedAt: new Date(ctx.clock.now()) })
      .onConflictDoUpdate({ target: userEntitlement.userId, set: { plan, status, currentPeriodEnd: end, updatedAt: new Date(ctx.clock.now()) } });
  const revoke = () => t.db.delete(userEntitlement).where(eq(userEntitlement.userId, annId));
  const importsOf = async () => (await t.db.select().from(importJob).where(eq(importJob.connectionId, connectionId))).length;
  const fetchJobs = async () => (await t.db.execute(sql`select key from graphile_worker.jobs where task_identifier = ${SCHEDULED_FETCH_TASK}`))
    .rows.map((r) => (r as { key: string }).key);
  const dropFetchJobs = () => t.db.execute(sql`select graphile_worker.remove_job(key) from graphile_worker.jobs where task_identifier = ${SCHEDULED_FETCH_TASK}`);
  const waitingJobs = async () => (await t.db.execute(sql`select key from graphile_worker.jobs where task_identifier = ${WAITING_PUSHES_TASK}`))
    .rows.map((r) => (r as { key: string }).key);
  const dropWaitingJobs = () => t.db.execute(sql`select graphile_worker.remove_job(key) from graphile_worker.jobs where task_identifier = ${WAITING_PUSHES_TASK}`);
  const waitingJobRunAt = async () => {
    const found = await t.db.execute(sql`select run_at from graphile_worker.jobs where key = ${`waiting-pushes:${connectionId}`}`);
    const runAt = (found.rows[0] as { run_at: Date | string } | undefined)?.run_at;
    return runAt === undefined ? null : new Date(runAt);
  };
  const uploadDive = async (start: Date, serialNumber = 100) => {
    const { payload, headers } = multipartFile(`dive-${start.getTime()}.fit`, makeSyntheticDive({ serialNumber, start }));
    const created = await ctx.app.inject({ method: 'POST', url: '/api/imports', payload, headers: { ...headers, cookie: ann } });
    await ctx.imports.processImport(created.json().id);
    return (await json<{ outcome: { diveId: string }[] }>('GET', `/api/imports/${created.json().id}`)).outcome[0]!.diveId;
  };
  const createDive = async (serialNumber: number, start: Date, durationSeconds?: number) => {
    const { payload, headers } = multipartFile(`dive-${serialNumber}-${start.getTime()}.fit`,
      makeSyntheticDive({ serialNumber, start, ...(durationSeconds && { durationSeconds }) }));
    const created = await ctx.app.inject({ method: 'POST', url: '/api/imports', payload, headers: { ...headers, cookie: ann } });
    await ctx.imports.processImport(created.json().id);
    return (await json<{ outcome: { diveId: string }[] }>('GET', `/api/imports/${created.json().id}`)).outcome[0]!.diveId;
  };
  const remoteOf = async (id: string) =>
    (await json<{ current: { remoteId: string } | null }>('GET', `/api/dives/${id}/providers/ledger`)).current?.remoteId ?? null;
  const versionOf = async (id: string) => (await json<{ version: number }>('GET', `/api/dives/${id}`)).version;
  const atLedger = (id: string) =>
    json<{ deletesItself: boolean; current: { remoteId: string } | null }>('GET', `/api/dives/${id}/providers/ledger`);
  const sendToLedger = async (id: string) => {
    expect(await json<{ outcome: string }>('POST', `/api/dives/${id}/providers/ledger`, {})).toMatchObject({ outcome: 'created' });
    return (await atLedger(id)).current!.remoteId;
  };
  const removeDive = async (id: string, alsoAt: string[]) =>
    call('DELETE', `/api/dives/${id}`, { version: (await json<{ version: number }>('GET', `/api/dives/${id}`)).version, alsoAt });
  const entriesOf = (id: string) => t.db.select().from(waitingPush).where(eq(waitingPush.diveId, id));

  beforeAll(async () => {
    t = await createTestDatabase();
    ctx = await createTestApp(t, {
      extraProviders: [ledger.adapter],
      // Only the paywall is under test; these Stripe values never reach the network because no billing route is called.
      billing: { provider: 'stripe', secretKey: 'sk_test_test', webhookSecret: 'whsec_test', priceId: 'price_test' },
    });
    await createUser(ctx.auth, 'ann@example.com');
    ann = await signIn(ctx.app, 'ann@example.com');
    annId = ((await t.db.execute(sql`select id from "user" where email = 'ann@example.com'`)).rows[0] as { id: string }).id;
    diverId = (await json<{ id: string; isOwn: boolean }[]>('GET', '/api/divers')).find((d) => d.isOwn)!.id;
  });
  afterAll(async () => {
    await ctx?.app.close();
    await t?.drop();
  });
  beforeEach(async () => {
    year++;
    await dropFetchJobs();
    await t.db.delete(waitingPush);
    await t.db.delete(connection);
    await revoke();
    ledger.dives.clear();
    ledger.tokens.clear();
    ledger.tokens.set('ledger-token-1', { accountId: 'l-5', label: 'Ledger of Erika' });
    connectionId = (await json<{ id: string }>('POST', '/api/connections/ledger', { diverId, token: 'ledger-token-1', keepSignedIn: false })).id;
    const start = new Date(Date.UTC(year, 4, 1, 9));
    const { payload, headers } = multipartFile(`dive-${start.getTime()}.fit`, makeSyntheticDive({ serialNumber: 100, start }));
    const created = await ctx.app.inject({ method: 'POST', url: '/api/imports', payload, headers: { ...headers, cookie: ann } });
    importId = created.json().id;
    await ctx.imports.processImport(importId);
    diveId = (await json<{ outcome: { diveId: string }[] }>('GET', `/api/imports/${importId}`)).outcome[0]!.diveId;
  });

  it('refuses turning automation on without the plan, carrying the offer, and still allows turning it off', async () => {
    const refused = await call('PATCH', `/api/connections/${connectionId}`, { sendChanges: true });
    expect(refused.statusCode).toBe(402);
    expect(refused.json()).toMatchObject({
      code: 'entitlement_required',
      offer: { plan: 'pro', features: expect.arrayContaining(['automation']) },
    });
    expect((await call('PATCH', `/api/connections/${connectionId}`, { fetchEveryMinutes: 60 })).statusCode).toBe(402);
    // Turning off is not using the paid feature: a downgraded User can always stop it.
    expect((await call('PATCH', `/api/connections/${connectionId}`, { sendChanges: false })).statusCode).toBe(200);

    await grant('pro', 'active');
    expect((await call('PATCH', `/api/connections/${connectionId}`, { sendChanges: true })).statusCode).toBe(200);
  });

  it('lets a lapsed User turn automation off without a 402', async () => {
    // Canceled past the paid period is free again; turning a setting off is never using the paid feature.
    await grant('pro', 'canceled', new Date(ctx.clock.now() - 86_400_000));
    expect((await call('PATCH', `/api/connections/${connectionId}`, { sendChanges: false })).statusCode).toBe(200);
    expect((await call('PATCH', `/api/connections/${connectionId}`, { fetchEveryMinutes: null })).statusCode).toBe(200);
  });

  it('refuses a Push run\'s preview and start without the plan', async () => {
    const body = { dives: { ids: [diveId] } };
    const preview = await call('POST', `/api/connections/${connectionId}/push-runs/preview`, body);
    expect(preview.statusCode).toBe(402);
    expect(preview.json()).toMatchObject({ code: 'entitlement_required', offer: { plan: 'pro', features: expect.arrayContaining(['push_runs']) } });
    expect((await call('POST', `/api/connections/${connectionId}/push-runs`, body)).statusCode).toBe(402);

    await grant('pro', 'active');
    expect((await call('POST', `/api/connections/${connectionId}/push-runs/preview`, body)).statusCode).toBe(200);
    expect((await call('POST', `/api/connections/${connectionId}/push-runs`, body)).statusCode).toBe(202);
  });

  it('skips a downgraded User\'s scheduled fetch and Waiting pushes, and picks them up again once re-entitled', async () => {
    await t.db.update(connection).set({ fetchEveryMinutes: 60, importMode: 'create', lastFetchedAt: null }).where(eq(connection.id, connectionId));
    const now = new Date(ctx.clock.now());
    await t.db.insert(waitingPush).values({
      diveId, provider: 'ledger', connectionId, action: 'send', state: 'waiting',
      dueAt: new Date(now.getTime() - 60_000), changedAt: new Date(now.getTime() - 60_000),
    });
    // A row from before the column has its default: Dive Hub's, never the User's.
    expect((await t.db.select().from(waitingPush))[0]!.startedBy).toBe('dive_hub');

    // No plan: the worker queues and does nothing, and never reads the Provider.
    await ctx.providers.scheduledFetch.tick();
    expect(await fetchJobs()).toEqual([]);
    expect(await ctx.providers.scheduledFetch.fetch(connectionId)).toBeUndefined();
    expect(await importsOf()).toBe(0);
    const remoteBefore = ledger.dives.size;
    expect(await ctx.providers.waitingPushes.step(connectionId)).toBeNull();
    expect(ledger.dives.size).toBe(remoteBefore);

    // Re-entitled: the tick queues the fetch and the Waiting push goes through.
    await grant('pro', 'active');
    await ctx.providers.scheduledFetch.tick();
    expect(await fetchJobs()).toEqual([`fetch:${connectionId}`]);
    await ctx.providers.scheduledFetch.fetch(connectionId);
    expect(await importsOf()).toBe(1);
    await ctx.providers.waitingPushes.step(connectionId);
    expect(ledger.dives.size).toBe(remoteBefore + 1);
  });

  it('needs the plan for the fetch on opening: a free User queues and reads nothing, a Pro User fetches', async () => {
    await t.db.update(connection).set({ fetchEveryMinutes: 60, importMode: 'create', lastFetchedAt: null }).where(eq(connection.id, connectionId));
    expect(await importsOf()).toBe(0);

    // Without Pro, opening Dive Hub answers { queued: 0 } with no 402 and leaves no fetch job.
    const free = await call('POST', '/api/connections/fetch-due');
    expect(free.statusCode).toBe(200);
    expect(free.json()).toEqual({ queued: 0 });
    expect(await fetchJobs()).toEqual([]);
    await ctx.providers.scheduledFetch.fetch(connectionId);
    expect(await importsOf()).toBe(0);

    // With Pro, it queues as today, and the job makes the Import.
    await grant('pro', 'active');
    expect(await json('POST', '/api/connections/fetch-due')).toEqual({ queued: 1 });
    expect(await fetchJobs()).toEqual([`fetch:${connectionId}`]);
    await ctx.providers.scheduledFetch.fetch(connectionId);
    expect(await importsOf()).toBe(1);
  });

  it('treats a fetch job left with userInitiated from before the deploy as Dive Hub\'s work', async () => {
    await t.db.update(connection).set({ fetchEveryMinutes: 60, importMode: 'create', lastFetchedAt: null }).where(eq(connection.id, connectionId));
    // The old build queued `userInitiated: true`; the new handler ignores the field, so a free User still reads nothing.
    await t.db.execute(sql`select graphile_worker.add_job(${SCHEDULED_FETCH_TASK},
      json_build_object('connectionId', ${connectionId}::text, 'userInitiated', true::boolean), job_key => ${'fetch:' + connectionId}, max_attempts => 1)`);
    expect(await fetchJobs()).toEqual([`fetch:${connectionId}`]);
    await scheduledFetchTask(ctx.providers.scheduledFetch)({ connectionId, userInitiated: true });
    expect(await importsOf()).toBe(0);
  });

  it("sends a User's decision without the plan, keeps a Dive Hub entry on the Connection waiting, then sends it once re-entitled", async () => {
    // The User's decision is queued as their own send.
    expect((await call('POST', `/api/dives/${diveId}/providers/ledger/decision`, { conflicts: { notes: 'hub' } })).statusCode).toBe(204);
    // A setting queued the Dive later: the entry the User asked for stays theirs (the merge rule).
    await t.db.update(connection).set({ sendNewDives: true }).where(eq(connection.id, connectionId));
    expect((await call('PATCH', `/api/dives/${diveId}`, { version: await versionOf(diveId), notes: 'Turtle' })).statusCode).toBe(200);
    // A second Dive whose change only a setting queued: Dive Hub's work.
    const other = await uploadDive(new Date(Date.UTC(year, 6, 1, 9)), 200);
    expect((await call('PATCH', `/api/dives/${other}`, { version: await versionOf(other), notes: 'Turtle' })).statusCode).toBe(200);
    const entries = await t.db.select().from(waitingPush);
    expect(entries.find((e) => e.diveId === diveId)!.startedBy).toBe('user');
    expect(entries.find((e) => e.diveId === other)!.startedBy).toBe('dive_hub');

    // Both due, Dive Hub's entry older: the job sends the entry the paywall allows, not simply the oldest.
    const now = new Date(ctx.clock.now());
    await t.db.update(waitingPush).set({ dueAt: new Date(now.getTime() - 120_000) }).where(eq(waitingPush.diveId, other));
    await t.db.update(waitingPush).set({ dueAt: new Date(now.getTime() - 60_000) }).where(eq(waitingPush.diveId, diveId));
    await ctx.providers.waitingPushes.tick();
    expect(await waitingJobs()).toEqual([`waiting-pushes:${connectionId}`]);
    await ctx.providers.waitingPushes.step(connectionId);
    expect(await remoteOf(diveId)).not.toBeNull();
    expect(await remoteOf(other)).toBeNull();
    expect((await t.db.select().from(waitingPush)).map((e) => [e.diveId, e.startedBy])).toEqual([[other, 'dive_hub']]);

    // Without the plan, a due entry of Dive Hub's wakes nothing.
    await dropWaitingJobs();
    await ctx.providers.waitingPushes.tick();
    expect(await waitingJobs()).toEqual([]);

    // Re-entitled, the waiting entry goes out.
    await grant('pro', 'active');
    await ctx.providers.waitingPushes.tick();
    expect(await waitingJobs()).toEqual([`waiting-pushes:${connectionId}`]);
    await ctx.providers.waitingPushes.step(connectionId);
    expect(await remoteOf(other)).not.toBeNull();
    expect(await t.db.select().from(waitingPush)).toEqual([]);
  });

  it("schedules a free User's own entry for its own due time beside an overdue Dive Hub entry, without a tick", async () => {
    await t.db.update(connection).set({ sendNewDives: true }).where(eq(connection.id, connectionId));
    // A change a setting queued: Dive Hub's work, due 30 s from now.
    const other = await uploadDive(new Date(Date.UTC(year, 6, 1, 9)), 200);
    expect((await call('PATCH', `/api/dives/${other}`, { version: await versionOf(other), notes: 'Turtle' })).statusCode).toBe(200);
    // The User's own send on the imported Dive.
    expect((await call('POST', `/api/dives/${diveId}/providers/ledger/decision`, { conflicts: { notes: 'hub' } })).statusCode).toBe(204);

    // Dive Hub's entry is already overdue, the User's still ahead: a job pinned to the overdue time would send neither.
    const now = new Date(ctx.clock.now());
    const userDueAt = new Date(now.getTime() + QUIET_MS);
    await t.db.update(waitingPush).set({ dueAt: new Date(now.getTime() - 120_000) }).where(eq(waitingPush.diveId, other));
    await t.db.update(waitingPush).set({ dueAt: userDueAt }).where(eq(waitingPush.diveId, diveId));
    await dropWaitingJobs();

    // The job runs at once, sends nothing, and comes back for the User's own due time instead.
    expect(await ctx.providers.waitingPushes.step(connectionId)).toBeNull();
    expect(await remoteOf(diveId)).toBeNull();
    expect(await remoteOf(other)).toBeNull();
    expect(await waitingJobRunAt()).toEqual(userDueAt);

    // At the User's own due time it goes out, without a tick; Dive Hub's entry stays waiting.
    await dropWaitingJobs();
    ctx.clock.skip(QUIET_MS);
    expect(await ctx.providers.waitingPushes.step(connectionId)).toBeNull();
    expect(await remoteOf(diveId)).not.toBeNull();
    expect(await remoteOf(other)).toBeNull();
    expect((await t.db.select().from(waitingPush)).map((e) => [e.diveId, e.startedBy])).toEqual([[other, 'dive_hub']]);
  });

  it('a Retry of an automation-queued entry goes out without the plan after a downgrade', async () => {
    await grant('pro', 'active');
    await t.db.update(connection).set({ sendNewDives: true }).where(eq(connection.id, connectionId));
    expect((await call('PATCH', `/api/dives/${diveId}`, { version: await versionOf(diveId), notes: 'Turtle' })).statusCode).toBe(200);
    expect((await t.db.select().from(waitingPush))[0]).toMatchObject({ diveId, state: 'waiting', startedBy: 'dive_hub' });

    await revoke();
    ctx.clock.skip(31_000);
    // Due, but Dive Hub's: it waits without the plan.
    expect(await ctx.providers.waitingPushes.step(connectionId)).toBeNull();
    expect(await remoteOf(diveId)).toBeNull();

    // The User retries: the same send is now theirs and goes out.
    await ctx.providers.waitingPushes.retry(annId, diveId, 'ledger');
    expect((await t.db.select().from(waitingPush))[0]).toMatchObject({ state: 'waiting', startedBy: 'user' });
    await ctx.providers.waitingPushes.step(connectionId);
    expect(await remoteOf(diveId)).not.toBeNull();
    expect(await t.db.select().from(waitingPush)).toEqual([]);
  });

  it("keeping Dive Hub's value during an import leaves the User's own send", async () => {
    // The Dive is at the ledger with Dive Hub's notes; the ledger's differ and the Conflict is open.
    expect((await call('POST', `/api/dives/${diveId}/providers/ledger`, {})).statusCode).toBeLessThan(300);
    const remoteId = (await remoteOf(diveId))!;
    expect((await call('PATCH', `/api/dives/${diveId}`, { version: await versionOf(diveId), notes: 'Turtle' })).statusCode).toBe(200);
    expect((await call('POST', `/api/dives/${diveId}/providers/ledger`, {})).statusCode).toBeLessThan(300);
    ledger.dives.get(remoteId)!.notes = 'Manta';
    await record(t.db, {
      diveId, provider: 'ledger', connectionId, remoteId, runId: null, foundAt: new Date(ctx.clock.now()),
      fields: [{ field: 'notes', hub: 'Turtle', provider: 'Manta' }],
    });
    await t.db.update(connection).set({ importMode: 'add' }).where(eq(connection.id, connectionId));
    const started = await call('POST', `/api/connections/${connectionId}/dive-import`,
      { computers: [], decisions: [], conflicts: [{ remoteId, field: 'notes', choice: 'hub' }] });
    expect(started.statusCode).toBe(202);
    await ctx.imports.processImport((started.json() as { id: string }).id);

    const [entry] = await t.db.select().from(waitingPush);
    expect(entry).toMatchObject({ diveId, provider: 'ledger', action: 'send', startedBy: 'user' });
    // It goes out without the plan.
    await t.db.update(waitingPush).set({ dueAt: new Date(ctx.clock.now() - 1_000) });
    await ctx.providers.waitingPushes.step(connectionId);
    expect(await remoteOf(diveId)).not.toBeNull();
    expect(await t.db.select().from(waitingPush)).toEqual([]);
  });

  it("records Dive Hub as the origin of a setting-queued change, a delete at the Provider and an Import's new Dives", async () => {
    await t.db.update(connection).set({ sendNewDives: true }).where(eq(connection.id, connectionId));
    expect((await call('PATCH', `/api/dives/${diveId}`, { version: await versionOf(diveId), notes: 'Turtle' })).statusCode).toBe(200);
    expect((await t.db.select().from(waitingPush))[0]).toMatchObject({ diveId, action: 'send', startedBy: 'dive_hub' });

    // The Dive gets a remote dive to delete.
    expect((await call('POST', `/api/dives/${diveId}/providers/ledger`, {})).statusCode).toBeLessThan(300);
    await t.db.delete(waitingPush);
    await t.db.update(connection).set({ sendNewDives: true }).where(eq(connection.id, connectionId));
    await ctx.providers.waitingPushes.afterImport(importId);
    expect((await t.db.select().from(waitingPush))[0]).toMatchObject({ diveId, action: 'send', startedBy: 'dive_hub' });

    await t.db.delete(waitingPush);
    // The self-delete is Dive Hub's work and needs Pro (F2), so the setting queues a delete only for an entitled User.
    await grant('pro', 'active');
    await t.db.update(connection).set({ deleteAtProvider: true }).where(eq(connection.id, connectionId));
    expect((await call('DELETE', `/api/dives/${diveId}`, { version: await versionOf(diveId) })).statusCode).toBe(200);
    expect((await t.db.select().from(waitingPush))[0]).toMatchObject({ diveId, action: 'delete', startedBy: 'dive_hub' });
  });

  it('F2: without Pro the setting alone no longer says the copy deletes itself, and alsoAt deletes it at once', async () => {
    await grant('pro', 'active');
    expect((await call('PATCH', `/api/connections/${connectionId}`, { deleteAtProvider: true })).statusCode).toBe(200);
    const remoteId = await sendToLedger(diveId);
    // With Pro the client is told not to ask, as today.
    expect((await atLedger(diveId)).deletesItself).toBe(true);

    // The setting outlives the plan; the client must ask again.
    await revoke();
    expect((await atLedger(diveId)).deletesItself).toBe(false);
    const removed = await removeDive(diveId, ['ledger']);
    expect(removed.json()).toEqual({ providers: [{ provider: 'ledger', copy: 'deleted' }] });
    expect(ledger.dives.has(remoteId)).toBe(false);
  });

  it('F2: without Pro, choosing to keep the copy queues no delete', async () => {
    await grant('pro', 'active');
    expect((await call('PATCH', `/api/connections/${connectionId}`, { deleteAtProvider: true })).statusCode).toBe(200);
    const remoteId = await sendToLedger(diveId);

    // The setting outlives the plan; the dialog offers "Delete only here", and that copy must stay with no queued delete.
    await revoke();
    const removed = await removeDive(diveId, []);
    expect(removed.json()).toEqual({ providers: [{ provider: 'ledger', copy: 'kept' }] });
    expect(ledger.dives.has(remoteId)).toBe(true);
    expect(await entriesOf(diveId)).toEqual([]);
  });

  it('F2: with Pro the setting says the copy deletes itself, and the delete waits in the queue', async () => {
    await grant('pro', 'active');
    expect((await call('PATCH', `/api/connections/${connectionId}`, { deleteAtProvider: true })).statusCode).toBe(200);
    const remoteId = await sendToLedger(diveId);
    expect((await atLedger(diveId)).deletesItself).toBe(true);

    const removed = await removeDive(diveId, ['ledger']);
    expect(removed.json()).toEqual({ providers: [{ provider: 'ledger', copy: 'kept' }] });
    expect(ledger.dives.has(remoteId)).toBe(true);
    expect(await entriesOf(diveId)).toMatchObject([{ provider: 'ledger', action: 'delete', state: 'waiting' }]);
  });

  it('F2: the append route asks without Pro too, and alsoAt deletes the later copy at once', async () => {
    await grant('pro', 'active');
    const serial = 700 + year;
    const kept = await createDive(serial, new Date(Date.UTC(year, 5, 2, 9)), 1200);
    const later = await createDive(serial, new Date(Date.UTC(year, 5, 2, 9, 25)), 900);
    expect((await call('PATCH', `/api/connections/${connectionId}`, { deleteAtProvider: true })).statusCode).toBe(200);
    const keptRemote = await sendToLedger(kept);
    const laterRemote = await sendToLedger(later);
    const candidate = (id: string) => json<{ deletesItself: string[] }>('GET', `/api/dives/${id}/continuation-candidate`);
    expect((await candidate(later)).deletesItself).toEqual(['ledger']);

    await revoke();
    expect((await candidate(later)).deletesItself).toEqual([]);
    const appended = await call('POST', `/api/dives/${kept}/continuation`, {
      version: (await json<{ version: number }>('GET', `/api/dives/${kept}`)).version,
      dives: [{ id: later, version: (await json<{ version: number }>('GET', `/api/dives/${later}`)).version }],
      alsoAt: ['ledger'],
    });
    expect(appended.statusCode).toBe(200);
    expect(ledger.dives.has(laterRemote)).toBe(false);
    expect(ledger.dives.has(keptRemote)).toBe(true);
    // Without Pro the append queues no delete of its own, so the copy is gone only because the User ticked it.
    expect(await entriesOf(later)).toEqual([]);
  });

  it('reports the plan on /api/me and the paywall state on the Connection, so the client can grey the switches', async () => {
    type Me = { billing: { configured: boolean; plan: string; status: string; currentPeriodEnd: string | null; entitled: boolean } };
    type Conn = { offers: { entitled: boolean; offer: { plan: string; features: string[] } | null } };
    const free = await json<Me>('GET', '/api/me');
    expect(free.billing).toEqual({ configured: true, plan: 'free', status: 'none', currentPeriodEnd: null, entitled: false });
    expect((await json<Conn[]>('GET', '/api/connections'))[0]!.offers)
      .toMatchObject({ entitled: false, offer: { plan: 'pro', features: expect.arrayContaining(['automation']) } });

    await grant('pro', 'active');
    const pro = await json<Me>('GET', '/api/me');
    expect(pro.billing).toMatchObject({ configured: true, plan: 'pro', status: 'active', entitled: true });
    expect((await json<Conn[]>('GET', '/api/connections'))[0]!.offers).toMatchObject({ entitled: true, offer: null });

    // Canceled but still inside the paid period: still Pro, entitled, managed in the portal.
    await grant('pro', 'canceled', new Date(ctx.clock.now() + 86_400_000));
    const canceled = await json<Me>('GET', '/api/me');
    expect(canceled.billing).toMatchObject({ plan: 'pro', status: 'canceled', entitled: true });

    // Canceled past the paid period is back to no plan (ADR 0089: canceled → none), so Settings offers Upgrade again
    // instead of a stale Pro — canceled and only a portal button.
    await grant('pro', 'canceled', new Date(ctx.clock.now() - 86_400_000));
    const lapsed = await json<Me>('GET', '/api/me');
    expect(lapsed.billing).toEqual({ configured: true, plan: 'free', status: 'none', currentPeriodEnd: null, entitled: false });
    expect((await json<Conn[]>('GET', '/api/connections'))[0]!.offers).toMatchObject({ entitled: false });
  });
});
