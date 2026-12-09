// What dives needs of the provider layer, and nothing more (ADR 0053's seam for dives and providers): a Dive's copies
// at Providers (its remote dives and its Waiting pushes), and the Provider's answer when one refuses. dives owns these
// shapes; the provider layer implements them and compose.ts/app.ts pass the real services in.
import type { FastifyReply, FastifyRequest } from 'fastify';
import type { SQL } from 'drizzle-orm';
import type { push } from '../db/schema.js';
import type { WaitingPushView } from './waiting-push-view.js';

/** One of a Dive's Pushes, as the remote-dive rule reads it. */
export type DivePushRow = typeof push.$inferSelect;

/** The remote dive a Dive has at a Provider now (providers/current-remote.ts), passed in by compose.ts. */
export type CurrentRemote = (pushes: DivePushRow[]) => DivePushRow | null;

/** What a Push did: `create` or `link` says whether Dive Hub made the copy at the Provider or found it there. */
export type DivePushAction = DivePushRow['action'];

/**
 * A Provider refusal as dives passes it on: enough for the route to answer it (providers/route-parts.ts). The real
 * error is a ProviderServiceError; dives only needs the problem's code, the Provider and the extras.
 */
export interface DiveProviderRefusal extends Error {
  readonly code: string;
  readonly provider?: { id: string; name: string } | undefined;
  readonly extra?: Record<string, unknown> | undefined;
}

/** What deleting a Dive at Providers did: each copy deleted or kept, and why it stopped, if it did. */
export interface DiveRemoval {
  copies: { provider: string; copy: 'deleted' | 'kept' }[];
  /** The refusal that stopped it; the copies after it were kept. Null when every copy asked for is gone. */
  failure: DiveProviderRefusal | null;
}

/** The Push lookups dives uses: where a Dive is, deleting its copies there, and which changed since they were sent. */
export interface DivePushes {
  currentOf(diveIds: string[]): Promise<Map<string, Map<string, DivePushRow>>>;
  /**
   * Per Dive, the Providers where Dive Hub itself made the copy: its first Push there was `create`. A copy whose first
   * Push was `link` existed at the Provider before (imported from it, or matched to an entry the User made there).
   */
  createdByHub(diveIds: string[]): Promise<Map<string, Set<string>>>;
  removeAt(userId: string, diveId: string, providers: string[]): Promise<DiveRemoval>;
  changedSinceSent(userId: string, diverIds: string[]): Promise<string[]>;
  /**
   * The same question for the logbook's chip count, as SQL over the stored fingerprints (ADR 0040, amended). It
   * correlates with the caller's unaliased `"dive"` row (its id, Diver, number and version are read).
   */
  changedSinceSentSql(userId: string): SQL;
  /** Works out the stored fingerprints a change outside a Dive Revision marked stale, before counting them. */
  refreshStaleFingerprints(diverIds: string[]): Promise<void>;
}

/** The Waiting-push lookups dives uses. */
export interface DiveWaitingPushes {
  deletingItself(diveIds: string[]): Promise<Map<string, Set<string>>>;
  waitingOf(diveIds: string[]): Promise<Map<string, WaitingPushView[]>>;
}

/** How a refusal about a Provider is answered (providers/route-parts.ts), passed in by app.ts. */
export interface DiveProviderAnswers {
  reply(error: DiveProviderRefusal, reply: FastifyReply, extra?: object): FastifyReply;
  answer(error: unknown, request: FastifyRequest, reply: FastifyReply): FastifyReply | undefined | Promise<FastifyReply | undefined>;
}
