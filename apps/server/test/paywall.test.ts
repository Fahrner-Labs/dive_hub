// The paywall's policy (hosted-DiveHub plan §4, spec table): one place says which paid feature, done by whom, needs Pro.
// The table runs against the real entitlement service on the test database, with the plan states as `user_entitlement`
// rows. A hand-written counting wrapper around the Drizzle handle proves the "no query" and "one query per batch" rules
// without a mock (the prior art is entitlement.test.ts).
import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import type { Db } from '../src/db/client.js';
import { user, userEntitlement } from '../src/db/schema.js';
import { createEntitlementService } from '../src/entitlement/entitlement.js';
import { createPaywall, PAID_FEATURES, type PaidFeature, type Paywall, type StartedBy } from '../src/providers/paywall.js';
import { ProviderServiceError } from '../src/providers/registry.js';
import { createTestDatabase, databaseReachable, type TestDatabase } from './support.js';

// The clock the plan states are read at; the canceled rows straddle it.
const NOW = new Date('2026-12-09T12:00:00Z');
const PAID_UNTIL = new Date('2026-12-10T00:00:00Z');
const LAPSED = new Date('2026-12-08T00:00:00Z');

type PlanState = 'no row' | 'free' | 'pro active' | 'pro past due' | 'pro canceled in period' | 'pro canceled after period';

/** Every plan state the policy can meet, in the entitlement service's terms. */
const STATES: Record<PlanState, { entitled: boolean; row: { plan: string; status: string; end: Date | null } | null }> = {
  'no row': { entitled: false, row: null },
  free: { entitled: false, row: { plan: 'free', status: 'none', end: null } },
  'pro active': { entitled: true, row: { plan: 'pro', status: 'active', end: null } },
  'pro past due': { entitled: true, row: { plan: 'pro', status: 'past_due', end: null } },
  'pro canceled in period': { entitled: true, row: { plan: 'pro', status: 'canceled', end: PAID_UNTIL } },
  'pro canceled after period': { entitled: false, row: { plan: 'pro', status: 'canceled', end: LAPSED } },
};
const STATE_NAMES = Object.keys(STATES) as PlanState[];

/** A real Drizzle handle behind a small Proxy that counts `select` calls, and forwards everything else. */
function countingDb(db: Db) {
  let selects = 0;
  const wrapped = new Proxy(db, {
    get(target, prop) {
      const value = Reflect.get(target, prop);
      if (typeof value !== 'function') return value;
      if (prop === 'select') {
        return (...args: unknown[]) => {
          selects += 1;
          return (value as (...a: unknown[]) => unknown).apply(target, args);
        };
      }
      return value.bind(target);
    },
  }) as Db;
  return { db: wrapped, selects: () => selects, reset: () => { selects = 0; } };
}

const context = (state: PlanState, feature: PaidFeature, what: string) => `${state} ${feature} ${what}`;

/** require: turning on needs the plan; turning off never does. */
async function expectRequire(paywall: Paywall, userId: string, state: PlanState, feature: PaidFeature, entitled: boolean) {
  await expect(paywall.require(userId, feature, 'off'), context(state, feature, 'off')).resolves.toBeUndefined();
  if (entitled) {
    await expect(paywall.require(userId, feature, 'on'), context(state, feature, 'on')).resolves.toBeUndefined();
    return;
  }
  const refusal = await paywall.require(userId, feature, 'on').catch((error: unknown) => error);
  expect(refusal, context(state, feature, 'on')).toBeInstanceOf(ProviderServiceError);
  expect((refusal as ProviderServiceError).code).toBe('entitlement_required');
  expect((refusal as ProviderServiceError).extra).toMatchObject({ offer: { plan: 'pro', features: [...PAID_FEATURES] } });
}

/** allows: the User's own automation is free (F1); every other piece of work is the plan's answer. */
async function expectAllows(paywall: Paywall, userId: string, state: PlanState, feature: PaidFeature, entitled: boolean) {
  for (const startedBy of ['user', 'dive_hub'] as const) {
    const free = feature === 'automation' && startedBy === 'user';
    await expect(paywall.allows(userId, feature, startedBy), context(state, feature, startedBy)).resolves.toBe(free || entitled);
  }
}

/** filter: the same rule, over a batch carrying each item's User and origin. */
async function expectFilter(paywall: Paywall, userId: string, state: PlanState, feature: PaidFeature, entitled: boolean) {
  const batch = [
    { userId, startedBy: 'dive_hub' as const, tag: 'hub' },
    { userId, startedBy: 'user' as const, tag: 'user' },
  ];
  const kept = await paywall.filter(batch, feature);
  const expected = [...(entitled ? ['hub'] : []), ...(feature === 'automation' || entitled ? ['user'] : [])];
  expect(kept.map((item) => item.tag), context(state, feature, 'filter')).toEqual(expected);
}

/** offer: today's shape; the features come from the one list. */
async function expectOffer(paywall: Paywall, userId: string, state: PlanState, feature: PaidFeature, entitled: boolean) {
  const offer = await paywall.offer(userId, feature);
  if (entitled) {
    expect(offer, context(state, feature, 'offer')).toEqual({ entitled: true, offer: null });
    return;
  }
  expect(offer, context(state, feature, 'offer')).toEqual({ entitled: false, offer: { plan: 'pro', features: [...PAID_FEATURES] } });
}

describe.skipIf(!(await databaseReachable()))('the paywall', () => {
  let t: TestDatabase;
  const ids = new Map<PlanState, string>();
  const userOf = (state: PlanState) => ids.get(state)!;

  beforeAll(async () => {
    t = await createTestDatabase();
    for (const state of STATE_NAMES) {
      const [made] = await t.db.insert(user).values({ name: state, email: `paywall-${state.replaceAll(' ', '-')}@example.com` })
        .returning({ id: user.id });
      ids.set(state, made!.id);
      const row = STATES[state].row;
      if (row) {
        await t.db.insert(userEntitlement).values({
          userId: made!.id, plan: row.plan, status: row.status, currentPeriodEnd: row.end, updatedAt: NOW,
        });
      }
    }
  });
  afterAll(async () => {
    await t?.drop();
  });

  const paywallFor = (enforced: boolean, db: Db = t.db) =>
    createPaywall({ entitlements: createEntitlementService({ db, enforced, clock: { now: () => NOW.getTime() } }) });

  /** The plan answers "allowed" (billing off) or "entitled"; the row for `state` says which. */
  const planAllows = (state: PlanState, enforced: boolean) => !enforced || STATES[state].entitled;

  it('answers the full policy for every feature, plan state, billing mode, origin and intent', async () => {
    for (const enforced of [true, false]) {
      const paywall = paywallFor(enforced);
      for (const state of STATE_NAMES) {
        const userId = userOf(state);
        const entitled = planAllows(state, enforced);
        for (const feature of PAID_FEATURES) {
          await expectRequire(paywall, userId, state, feature, entitled);
          await expectAllows(paywall, userId, state, feature, entitled);
          await expectFilter(paywall, userId, state, feature, entitled);
          await expectOffer(paywall, userId, state, feature, entitled);
        }
      }
    }
  });

  it('builds the offer from the feature list, with today\'s shape', () => {
    const paywall = paywallFor(true);
    const expected = { entitled: false, offer: { plan: 'pro', features: [...PAID_FEATURES] } };
    expect(expected.offer.features).toEqual(['automation', 'push_runs']);
    // The constant the 402 body carries is the same builder: one list, two shapes.
    return paywall.require(userOf('no row'), 'automation', 'on').catch((error: unknown) => error).then((error) => {
      expect((error as ProviderServiceError).extra?.offer).toEqual(expected.offer);
    });
  });

  it('makes one plan query per batch and none at all with billing off', async () => {
    // Billing off: every call answers allowed without reading the plan (the dual-track invariant, ADR 0087).
    const off = countingDb(t.db);
    const free = paywallFor(false, off.db);
    const batch = [userOf('no row'), userOf('pro active'), userOf('no row')].map((userId) => ({ userId, startedBy: 'dive_hub' as const }));
    const calls: Array<(paywall: Paywall) => Promise<unknown>> = [
      (p) => p.require(userOf('no row'), 'automation', 'on'),
      (p) => p.require(userOf('pro active'), 'automation', 'on'),
      (p) => p.require(userOf('no row'), 'automation', 'off'),
      (p) => p.allows(userOf('no row'), 'automation', 'dive_hub'),
      (p) => p.allows(userOf('no row'), 'automation', 'user'),
      (p) => p.filter(batch, 'automation'),
      (p) => p.filter(batch, 'push_runs'),
      (p) => p.offer(userOf('no row'), 'automation'),
      (p) => p.offer(userOf('pro active'), 'push_runs'),
    ];
    for (const call of calls) await call(free);
    expect(off.selects()).toBe(0);

    // Billing on: one query for a whole batch, repeats included; none for an empty batch.
    const on = countingDb(t.db);
    const paid = paywallFor(true, on.db);
    const several: Array<{ userId: string; startedBy: StartedBy }> = [
      { userId: userOf('pro active'), startedBy: 'dive_hub' },
      { userId: userOf('no row'), startedBy: 'dive_hub' },
      { userId: userOf('pro active'), startedBy: 'dive_hub' },
      { userId: userOf('pro canceled in period'), startedBy: 'dive_hub' },
      { userId: userOf('pro canceled after period'), startedBy: 'dive_hub' },
    ];
    const kept = await paid.filter(several, 'automation');
    expect(on.selects()).toBe(1);
    // The batch keeps its order and its repeats; the repeats only prove the query dedupes its User ids.
    expect(kept.map((item) => item.userId)).toEqual([
      userOf('pro active'), userOf('pro active'), userOf('pro canceled in period'),
    ]);

    on.reset();
    expect(await paid.filter([], 'automation')).toEqual([]);
    expect(on.selects()).toBe(0);
  });
});
