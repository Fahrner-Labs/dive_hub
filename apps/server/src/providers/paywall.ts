// The paywall (hosted-DiveHub plan §4, the spec's table): the one place that decides "does this need Pro?". Callers name a
// paid feature and what is happening (turning it on or off; work the User or Dive Hub started), and the policy here answers.
// Its decision language is a paid feature and intent, never provider concepts; it lives in providers for now and refuses
// through its ProviderServiceError, and can move when the first paid feature outside Connections arrives. With billing off
// every call allows without a plan query (ADR 0087). The offer a client renders is built from the same feature list the gates use.
import type { EntitlementService } from '../entitlement/entitlement.js';
import { ProviderServiceError } from './registry.js';

/** The paid features: the offer lists these, and every gate names one. */
export const PAID_FEATURES = ['automation', 'push_runs'] as const;
export type PaidFeature = (typeof PAID_FEATURES)[number];

/** What a caller is doing with a feature: turning it on or off. Turning it off is never paid. */
export type Intent = 'on' | 'off';

/** Who started a piece of work: the User, or Dive Hub by itself (a setting or a schedule). */
export type StartedBy = 'user' | 'dive_hub';

/** The offer a not-entitled client renders (plan §4.5); its shape is the client contract. */
export interface ProOffer { plan: 'pro'; features: PaidFeature[] }

/** What a view shows about the paywall: whether the feature is usable now, and the offer when it is not. */
export interface OfferState { entitled: boolean; offer: ProOffer | null }

/** The paid plan on offer, built from the one feature list (plan §4.5, ADR 0092). */
export const PRO_OFFER = { plan: 'pro', features: [...PAID_FEATURES] } as const;

/**
 * The policy (the spec's table), the one place that says which work needs Pro. `turnOn` is whether turning the feature
 * on is paid (turning it off never is); `startedBy` is whether work of an origin needs the plan (`false` is free).
 */
interface Policy {
  readonly turnOn: boolean;
  readonly startedBy: Record<StartedBy, boolean>;
}

const POLICY: Record<PaidFeature, Policy> = {
  // Automation: turning it on needs Pro; work Dive Hub starts (fetch by interval, setting-queued sends, delete-at-provider)
  // needs Pro; work the User starts (their own sends, F1) is free. Until F1/F3 the callers map the opening fetch to `user`
  // (free) and the setting-queued sends to `dive_hub` (Pro), so behaviour stays as it is today.
  automation: { turnOn: true, startedBy: { dive_hub: true, user: false } },
  // Push runs: Pro, whoever starts it (a run is the User's, and it is paid).
  push_runs: { turnOn: true, startedBy: { dive_hub: true, user: true } },
};

/** Whether work of this feature and origin needs the plan. */
const needsPlanFor = (feature: PaidFeature, startedBy: StartedBy) => POLICY[feature].startedBy[startedBy];

export function createPaywall(deps: { entitlements: EntitlementService }) {
  const { entitlements } = deps;
  const buildOffer = (): ProOffer => ({ plan: PRO_OFFER.plan, features: [...PRO_OFFER.features] });

  return {
    /**
     * Refuses with `entitlement_required` (402) and the offer when turning this feature on needs Pro and the User is not
     * entitled. Turning it off never throws, so a downgraded User can always stop what Dive Hub would do by itself.
     */
    async require(userId: string, feature: PaidFeature, intent: Intent): Promise<void> {
      if (intent === 'off' || !POLICY[feature].turnOn) return;
      if (await entitlements.entitled(userId)) return;
      throw new ProviderServiceError('entitlement_required', undefined, { offer: buildOffer() });
    },

    /**
     * Whether one piece of work may go ahead: the User's own automation is free, everything else is the plan's answer.
     * With billing off the entitlement service answers allowed without a query (ADR 0087).
     */
    async allows(userId: string, feature: PaidFeature, startedBy: StartedBy): Promise<boolean> {
      if (!needsPlanFor(feature, startedBy)) return true;
      return entitlements.entitled(userId);
    },

    /**
     * The items of a batch that may go ahead, in their order, with one plan query for the whole batch (and none for an
     * empty one or where every item's work is free). Items carry their User and their origin.
     */
    async filter<T extends { userId: string; startedBy: StartedBy }>(items: T[], feature: PaidFeature): Promise<T[]> {
      const needing = items.filter((item) => needsPlanFor(feature, item.startedBy));
      if (needing.length === 0) return items;
      const entitled = await entitlements.entitledSet(needing.map((item) => item.userId));
      return items.filter((item) => !needsPlanFor(feature, item.startedBy) || entitled.has(item.userId));
    },

    /**
     * What a view shows: whether this feature is usable now, and the offer when it is not. With billing off it answers
     * entitled and no offer, without a query.
     */
    async offer(userId: string, feature: PaidFeature): Promise<OfferState> {
      if (!POLICY[feature].turnOn) return { entitled: true, offer: null };
      if (await entitlements.entitled(userId)) return { entitled: true, offer: null };
      return { entitled: false, offer: buildOffer() };
    },
  };
}

export type Paywall = ReturnType<typeof createPaywall>;
