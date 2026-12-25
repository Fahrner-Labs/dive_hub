// A 404 dive_not_found on a merged Dive names the kept Dive (mergedInto, ADR 0038) so a replayed offline edit
// can say "merged into Dive N"; only when the tombstone is visible to the User and the kept Dive is still live.
import { randomUUID } from 'node:crypto';
import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import { dive, push } from '../src/db/schema.js';
import { PROBLEMS } from '../src/http/problems.js';
import { makeSyntheticDive } from './fixtures/synthetic-dive.js';
import { BASE_URL, createTestApp, createTestDatabase, createUser, databaseReachable, multipartFile, signIn, type TestDatabase } from './support.js';

describe.skipIf(!(await databaseReachable()))('404 dive_not_found on a merged Dive', () => {
  let t: TestDatabase;
  let ctx: Awaited<ReturnType<typeof createTestApp>>;
  let tim: string;
  let other: string;
  let timDiver: string;
  let otherDiver: string;

  const call = (method: 'GET' | 'PATCH' | 'POST' | 'DELETE', url: string, cookie: string, payload?: object) =>
    ctx.app.inject({ method, url, headers: { cookie, origin: BASE_URL }, ...(payload !== undefined && { payload }) });
  const ownDiver = async (cookie: string) =>
    ((await call('GET', '/api/divers', cookie)).json() as { id: string; isOwn: boolean }[]).find((d) => d.isOwn)!.id;
  const versionOf = async (id: string, cookie: string) =>
    (await call('GET', `/api/dives/${id}`, cookie)).json().version as number;
  const newDive = async (diverId: string, start: string) => {
    const [made] = await t.db.insert(dive).values({ diverId, startsAt: new Date(start), durationSeconds: 3600 }).returning();
    return made!.id;
  };
  const mergeInto = async (cookie: string, kept: string, merged: string) => {
    const response = await call('POST', `/api/dives/${kept}/merge`, cookie, {
      version: await versionOf(kept, cookie), otherId: merged, otherVersion: await versionOf(merged, cookie),
    });
    expect(response.statusCode).toBe(200);
  };
  const patch = (id: string, cookie = tim) => call('PATCH', `/api/dives/${id}`, cookie, { version: 1, notes: 'offline edit' });
  const plainNotFound = { code: 'dive_not_found', error: PROBLEMS.dive_not_found };
  const upload = async (fileName: string, bytes: Uint8Array) => {
    const { payload, headers } = multipartFile(fileName, bytes);
    const created = await ctx.app.inject({ method: 'POST', url: '/api/imports', payload, headers: { ...headers, cookie: tim } });
    await ctx.imports.processImport(created.json().id);
    return ((await call('GET', `/api/imports/${created.json().id}`, tim)).json().outcome[0] as { diveId: string }).diveId;
  };
  const expectPlainNotFound = (response: Awaited<ReturnType<typeof patch>>) => {
    expect(response.statusCode).toBe(404);
    expect(response.json()).toEqual(plainNotFound);
    expect(response.json()).not.toHaveProperty('mergedInto');
  };

  beforeAll(async () => {
    t = await createTestDatabase();
    ctx = await createTestApp(t);
    await createUser(ctx.auth, 'tim@example.com');
    await createUser(ctx.auth, 'other@example.com');
    tim = await signIn(ctx.app, 'tim@example.com');
    other = await signIn(ctx.app, 'other@example.com');
    timDiver = await ownDiver(tim);
    otherDiver = await ownDiver(other);
  });
  afterAll(async () => {
    await ctx?.app.close();
    await t?.drop();
  });

  it('names the kept Dive when the Dive was merged into one that is still live', async () => {
    const kept = await newDive(timDiver, '2026-02-01T10:00:00Z');
    const merged = await newDive(timDiver, '2026-02-02T10:00:00Z');
    await mergeInto(tim, kept, merged);

    const response = await patch(merged);
    expect(response.statusCode).toBe(404);
    expect(response.json()).toEqual({ ...plainNotFound, mergedInto: kept });
  });

  it('omits mergedInto for a deleted Dive, and for a Dive that never existed', async () => {
    const deleted = await newDive(timDiver, '2026-02-03T10:00:00Z');
    expect((await call('DELETE', `/api/dives/${deleted}`, tim, { version: await versionOf(deleted, tim) })).statusCode).toBe(200);
    for (const id of [deleted, randomUUID()]) expectPlainNotFound(await patch(id));
  });

  it('omits mergedInto for a Dive moved to another Diver as a copy, and one appended as a continuation', async () => {
    const moved = await newDive(timDiver, '2026-02-08T10:00:00Z');
    await t.db.insert(push).values({
      diveId: moved, provider: 'ssi', mode: 'api', action: 'create', state: 'confirmed', remoteId: 'remote-1', diveVersion: 1,
    });
    const lena = (await call('POST', '/api/divers', tim, { name: 'Lena' })).json().id as string;
    expect((await call('POST', `/api/dives/${moved}/move`, tim, { diverId: lena, version: await versionOf(moved, tim) })).statusCode).toBe(200);
    expectPlainNotFound(await patch(moved));

    const first = await upload('first.fit', makeSyntheticDive({
      serialNumber: 4242, start: new Date('2026-03-01T09:00:00Z'), durationSeconds: 1200,
    }));
    const second = await upload('second.fit', makeSyntheticDive({
      serialNumber: 4242, start: new Date('2026-03-01T09:25:00Z'), durationSeconds: 900,
    }));
    const appended = await call('POST', `/api/dives/${first}/continuation`, tim, {
      version: await versionOf(first, tim), dives: [{ id: second, version: await versionOf(second, tim) }],
    });
    expect(appended.statusCode).toBe(200);
    expectPlainNotFound(await patch(second));
  });

  it('omits mergedInto for another User\'s merged Dive', async () => {
    const kept = await newDive(otherDiver, '2026-02-04T10:00:00Z');
    const merged = await newDive(otherDiver, '2026-02-05T10:00:00Z');
    await mergeInto(other, kept, merged);
    expectPlainNotFound(await patch(merged));
  });

  it('omits mergedInto when the kept Dive was deleted afterwards', async () => {
    const kept = await newDive(timDiver, '2026-02-06T10:00:00Z');
    const merged = await newDive(timDiver, '2026-02-07T10:00:00Z');
    await mergeInto(tim, kept, merged);
    expect((await call('DELETE', `/api/dives/${kept}`, tim, { version: await versionOf(kept, tim) })).statusCode).toBe(200);
    expectPlainNotFound(await patch(merged));
  });

  it('shows mergedInto in the OpenAPI Problem schema', async () => {
    const doc = (await ctx.app.inject({ method: 'GET', url: '/api/openapi.json' })).json() as {
      components: { schemas: { Problem: { properties: Record<string, { type?: string; description?: string }> } } };
    };
    expect(doc.components.schemas.Problem.properties.mergedInto).toMatchObject({
      type: 'string', description: expect.stringContaining('dive_not_found'),
    });
  });
});
