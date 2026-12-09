import { infiniteQueryOptions, keepPreviousData, queryOptions, type InfiniteData } from '@tanstack/react-query';
import type { components } from '@dive-hub/api-client';
import { neighbourParams, type LogbookParams } from '../lib/logbook.ts';
import { liveHealthy } from '../lib/live.ts';
import { pollUntilDue } from '../lib/waiting-push.ts';
import { keys } from './keys.ts';
import { api, request, type Ok, type Read } from './request.ts';

/** A page of the logbook with its counts, totals and months (ADR 0040); `include=details` is the other answer. */
export type LogbookPage = Read<components['schemas']['DiveListView']>;
export type DiveSummary = LogbookPage['dives'][number];
export type DiveView = Ok<'/api/dives/{id}'>;
export type DiveValues = DiveView['values'];
export type OverridableField = DiveView['overrides'][number];
export type RevisionView = Ok<'/api/dives/{id}/revisions'>[number];
export type RecordingSummary = DiveView['recordings'][number]['summary'];
export type CandidateView = Ok<'/api/duplicate-candidates'>[number];
/** A pending Buddy suggestion in the Review inbox, and the shared facts its preview shows (ADR 0070). */
export type BuddySuggestionView = Ok<'/api/buddy-suggestions'>[number];
export type BuddySuggestionPreviewView = Ok<'/api/buddy-suggestions/{id}'>;
export type BuddySuggestionOverlapView = BuddySuggestionPreviewView['overlaps'][number];
export type AcceptedBuddySuggestionView = Ok<'/api/buddy-suggestions/{id}/accept', 'post'>;
/** A fill offer from another member of a Joint dive (FAH-411, ADR 0070), and the shared facts it would fill. */
export type JointOfferView = Ok<'/api/joint-dives/offers'>[number];
export type JointOfferField = JointOfferView['fields'][number];
type AnyLogbookCheck = Ok<'/api/logbook-checks'>[number];
/** A logbook check about two Dives (ADR 0038). */
export type LogbookCheckView = AnyLogbookCheck & { rule: Exclude<AnyLogbookCheck['rule'], 'short_shallow_dive'>; other: NonNullable<AnyLogbookCheck['other']> };
/** A logbook check about one Dive: probably no dive, to delete or to keep. */
export type DiveCheckView = AnyLogbookCheck & { rule: 'short_shallow_dive'; other: null };
export const isPairCheck = (c: AnyLogbookCheck): c is LogbookCheckView => c.other !== null;
export const isDiveCheck = (c: AnyLogbookCheck): c is DiveCheckView => c.other === null;
export type MergeCandidateView = Ok<'/api/dives/{id}/merge-candidates'>[number];
/** The Dive before this one it may be appended to as its continuation (ADR 0063). */
export type ContinuationCandidateView = NonNullable<Ok<'/api/dives/{id}/continuation-candidate'>>;
export type DeletedDivesPageView = Ok<'/api/dives/deleted'>;
export type DeletedDiveView = DeletedDivesPageView['dives'][number];
/** A deleted Dive still at a Provider, across every page: the reminder counts these. */
export type StillAtProviderView = DeletedDivesPageView['stillAt'][number];
export type ParticipantView = DiveView['participants'][number];
export type ParticipantRole = ParticipantView['role'];
export type UtcOffsetSource = DiveView['utcOffsetSource'];
export type AssessmentView = Ok<'/api/dives/{id}/assessment'>;

export const PAGE_SIZE = 25;

/** One page of the logbook. The previous page stays on screen while the next one loads. */
export const divesQuery = (p: LogbookParams = {}) => queryOptions({
  queryKey: [...keys.dives, { ...p }],
  queryFn: async () => (await request(api.GET('/api/dives', {
    params: { query: { ...neighbourParams(p), limit: PAGE_SIZE, offset: ((p.page ?? 1) - 1) * PAGE_SIZE } },
  }))) as LogbookPage,
  placeholderData: keepPreviousData,
  // The channel carries new Dives; without it, the list falls back to asking again (ADR 0066). Never while healthy.
  refetchInterval: () => (liveHealthy() ? false : 5_000),
});

/**
 * The logbook's list pages (`['dives', { …params }]`), not a Dive's own queries: for what changes how a row looks (a
 * send, a number, a Waiting push settled) without changing the Dive.
 */
export const diveListPages = { queryKey: keys.dives, predicate: (q: { queryKey: readonly unknown[] }) => typeof q.queryKey[1] === 'object' && q.queryKey[1] !== null };

/**
 * Every query but the given Dives' own (`['dives', id, …]`): for Dives that are gone (deleted, merged away, moved as a copy),
 * whose queries are removed and would only answer "not found", while every list and count changes.
 */
export const allButDive = (...ids: string[]) => ({ predicate: (q: { queryKey: readonly unknown[] }) => !(q.queryKey[0] === keys.dives[0] && ids.includes(q.queryKey[1] as string)) });

/**
 * The User's deleted Dives, a page at a time, to restore them, and which Providers they are still at (ADR 0026, 0027); a
 * delete at a Provider that waits is asked about again when it is due (ADR 0056). `stillAt` is the whole set on every
 * page, for the reminder.
 */
export const deletedDivesQuery = () => infiniteQueryOptions({
  queryKey: keys.deletedDives,
  queryFn: async ({ pageParam }) => request(api.GET('/api/dives/deleted', {
    params: { query: pageParam === undefined ? {} : { cursor: pageParam } },
  })),
  initialPageParam: undefined as string | undefined,
  getNextPageParam: (last) => last.nextCursor,
  refetchInterval: (q) => (liveHealthy() ? false : pollUntilDue(q.state.data?.pages.flatMap((p) => p.dives.flatMap((d) => d.waiting)), Date.now())),
});

/** The deleted Dives loaded so far; empty before the first answer. */
export const deletedDivesOn = (data: InfiniteData<DeletedDivesPageView> | undefined) => data?.pages.flatMap((p) => p.dives) ?? [];
/** How many deleted Dives there are in all, also the ones not loaded yet. */
export const deletedDivesTotal = (data: InfiniteData<DeletedDivesPageView> | undefined) => data?.pages[0]?.total ?? 0;

/**
 * The current versions of the given deleted Dives, by id, paging the deleted list: a just-deleted Dive is not always on
 * a loaded page (it is paginated, and another Dive may have been restored or purged elsewhere). Restoring needs that
 * version; a Dive missing from the whole list is no longer deleted and cannot be restored.
 */
export async function deletedDiveVersions(ids: readonly string[]): Promise<Map<string, number>> {
  const wanted = new Set(ids);
  const versions = new Map<string, number>();
  let cursor: string | undefined;
  while (wanted.size > 0) {
    const page = await request(api.GET('/api/dives/deleted', {
      params: { query: cursor === undefined ? { limit: 200 } : { limit: 200, cursor } },
    }));
    for (const dive of page.dives) {
      if (wanted.delete(dive.id)) versions.set(dive.id, dive.version);
    }
    if (!page.nextCursor) break;
    cursor = page.nextCursor;
  }
  return versions;
}

/** Pairs of Dives that can't both be right as they stand, or those the User said are two dives (ADR 0038). */
export const logbookChecksQuery = (status: 'open' | 'answered') =>
  queryOptions({ queryKey: keys.logbookChecks(status), queryFn: async () => request(api.GET('/api/logbook-checks', { params: { query: { status } } })) });
/** The Dives of the same Diver at the same time as this one, which it may be merged with (ADR 0038). */
export const mergeCandidatesQuery = (id: string) => queryOptions({
  queryKey: keys.mergeCandidates(id),
  queryFn: async () => request(api.GET('/api/dives/{id}/merge-candidates', { params: { path: { id } } })),
});
/** The Dive before this one it may be appended to as its continuation, or null (ADR 0063). */
export const continuationCandidateQuery = (id: string) => queryOptions({
  queryKey: keys.continuationCandidate(id),
  queryFn: async () => request(api.GET('/api/dives/{id}/continuation-candidate', { params: { path: { id } } })),
});
/** The deleted Dives restoring this one brings back, in start order: itself, or all of its append and later ones (ADR 0063). */
export const restorePreviewQuery = (id: string) => queryOptions({
  queryKey: keys.restorePreview(id),
  queryFn: async () => request(api.GET('/api/dives/{id}/restore-preview', { params: { path: { id } } })),
});
/** Every Dive of the same Diver from the day before to the day after: what a merge by hand chooses from (ADR 0038, amended). */
export const nearbyDivesQuery = (id: string) => queryOptions({
  queryKey: [...keys.mergeCandidates(id), 'nearby'] as const,
  queryFn: async () => request(api.GET('/api/dives/{id}/merge-candidates', { params: { path: { id }, query: { scope: 'nearby' } } })),
});

/** The Dives before and after one in a list's order (ADR 0042); under the Dive, so whatever changes the logbook asks again. */
export const diveNeighboursQuery = (id: string, list: ReturnType<typeof neighbourParams>) => queryOptions({
  queryKey: [...keys.dive(id), 'neighbours', list],
  queryFn: async () => request(api.GET('/api/dives/{id}/neighbours', { params: { path: { id }, query: list } })),
  placeholderData: keepPreviousData,
});
export interface NeighboursView { previous: { id: string } | null; next: { id: string } | null; position: number | null; total: number }
export const diveQuery = (id: string) => queryOptions({ queryKey: keys.dive(id), queryFn: async () => request(api.GET('/api/dives/{id}', { params: { path: { id } } })) });
/** A Dive's findings, the computer's own events and the ascent bands (ADR 0036). */
export const assessmentQuery = (id: string) => queryOptions({ queryKey: keys.assessment(id), queryFn: async () => request(api.GET('/api/dives/{id}/assessment', { params: { path: { id } } })) });

export const revisionsQuery = (id: string) => queryOptions({ queryKey: keys.revisions(id), queryFn: async () => request(api.GET('/api/dives/{id}/revisions', { params: { path: { id } } })) });

export const samplesQuery = (recordingId: string) =>
  queryOptions({
    queryKey: keys.samples(recordingId),
    queryFn: async () =>
      request(api.GET('/api/recordings/{id}/samples', {
        params: { path: { id: recordingId }, query: { channels: 'depth,temperature,tankPressure', maxPoints: 2000 } },
      })),
    staleTime: Infinity,
  });

export const candidatesQuery = (status: 'open' | 'discarded') =>
  queryOptions({ queryKey: keys.candidates(status), queryFn: async () => request(api.GET('/api/duplicate-candidates', { params: { query: { status } } })) });
/** Pending Buddy suggestions for the Divers the User manages now (ADR 0070). */
export const buddySuggestionsQuery = () =>
  queryOptions({ queryKey: keys.buddySuggestions, queryFn: async () => request(api.GET('/api/buddy-suggestions')) });
/** One suggestion's shared facts and the invited Diver's overlapping Dives, for the Review card and its accept dialog. */
export const buddySuggestionQuery = (id: string) =>
  queryOptions({ queryKey: keys.buddySuggestion(id), queryFn: async () => request(api.GET('/api/buddy-suggestions/{id}', { params: { path: { id } } })) });
/** Every fill offer of a Joint dive the User manages, one per source Dive, for the Review page's "To decide". */
export const jointOffersQuery = () =>
  queryOptions({ queryKey: keys.jointOffers, queryFn: async () => request(api.GET('/api/joint-dives/offers')) });
/** The fill offers of one Dive, for the inline prompt on its page. */
export const diveJointOffersQuery = (id: string) =>
  queryOptions({
    queryKey: keys.jointOffersOf(id),
    queryFn: async () => request(api.GET('/api/dives/{id}/joint-offers', { params: { path: { id } } })),
  });
