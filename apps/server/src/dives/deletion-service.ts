// Deleting a Dive with its copies at Providers, and the list of deleted Dives with where they still are (ADR 0026, 0027).
import type { DivePushes, DiveRemoval, DiveWaitingPushes } from './provider-port.js';
import { DiveError, type DiveService } from './dive-service.js';
import { diveSummaryOf, providersOf } from './dive-summary-view.js';
import type { LogbookService } from './logbook-service.js';
import { encodeDeletedCursor, type DeletedDiveCursor } from './deletion-view.js';

export interface DeletionDeps {
  dives: Pick<DiveService, 'remove'>;
  logbook: Pick<LogbookService, 'findManagedDive' | 'deletedDives' | 'deletedDiveIds'>;
  pushes: Pick<DivePushes, 'currentOf' | 'createdByHub' | 'removeAt'>;
  waitingPushes: Pick<DiveWaitingPushes, 'deletingItself' | 'waitingOf'>;
}

/** What a delete did: each Provider the Dive was at, its copy deleted or kept, and the refusal that kept the Dive here. */
export interface Deletion {
  providers: DiveRemoval['copies'];
  failure: DiveRemoval['failure'];
}

export function createDeletionService({ dives, logbook, pushes, waitingPushes }: DeletionDeps) {
  return {
    /**
     * Deletes the Dive's copies at the Providers in `alsoAt` first, then the Dive. A refusal there keeps the Dive and is
     * answered in `failure`, with which copies are gone already.
     */
    async remove(userId: string, diveId: string, version: number, alsoAt: string[]): Promise<Deletion> {
      const row = await logbook.findManagedDive(userId, diveId);
      if (!row) throw new DiveError('dive_not_found');
      // Checked before any Provider is asked, so a changed Dive isn't deleted there and then kept here.
      if (row.version !== version) throw new DiveError('dive_changed');
      const at = [...((await pushes.currentOf([row.id])).get(row.id)?.keys() ?? [])];
      // Where the Dive's Connection deletes by itself, the queue does it after 5 minutes, even when `alsoAt` names it (Undo cancels it).
      const itself = (await waitingPushes.deletingItself([row.id])).get(row.id);
      const asked = at.filter((provider) => alsoAt.includes(provider) && !itself?.has(provider));
      const { copies, failure } = asked.length > 0 ? await pushes.removeAt(userId, row.id, asked) : { copies: [], failure: null };
      const providers = at.map((provider) => ({ provider, copy: copies.find((c) => c.provider === provider)?.copy ?? 'kept' as const }));
      if (!failure) await dives.remove(userId, row.id, version);
      return { providers, failure };
    },

    /**
     * One page of the User's deleted Dives, most recently deleted first, with the Providers each is still at and what
     * waits to go there. `stillAt` covers every deleted Dive, not only this page, so a client reminds about all of them
     * without loading every page.
     */
    async deleted(userId: string, limit: number, cursor?: DeletedDiveCursor) {
      const [{ rows, total, hasMore }, all] = await Promise.all([
        logbook.deletedDives(userId, limit, cursor),
        logbook.deletedDiveIds(userId),
      ]);
      const allIds = all.map((d) => d.id);
      // An appended later Dive keeps only the copies Dive Hub made at the Provider; a linked copy is still valid and is
      // never offered (FAH-566). Its Waiting pushes stay visible, so a held or stopped one from before the fix is not a
      // hidden orphan.
      const [remote, waiting, stillRemote, created] = await Promise.all([
        pushes.currentOf(rows.map((r) => r.d.id)),
        waitingPushes.waitingOf(rows.map((r) => r.d.id)),
        pushes.currentOf(allIds),
        pushes.createdByHub(allIds),
      ]);
      const copiesOf = (remoteNow: typeof remote, id: string, continuedInto: string | null) =>
        providersOf(remoteNow, id).filter((copy) => continuedInto === null || created.get(id)?.has(copy.provider));
      const last = rows.at(-1);
      return {
        dives: rows.map(({ d, siteName, mergedInto, movedTo, continuedInto, appendedWith }) => ({
          id: d.id, diverId: d.diverId, version: d.version, ...diveSummaryOf(d, siteName),
          deletedAt: d.deletedAt!.toISOString(), mergedInto, movedTo, continuedInto, appendedWith,
          stillAt: copiesOf(remote, d.id, continuedInto),
          waiting: waiting.get(d.id) ?? [],
        })),
        total,
        ...(hasMore && last ? { nextCursor: encodeDeletedCursor({ deletedAt: last.d.deletedAt!, id: last.d.id }) } : {}),
        stillAt: all.flatMap(({ id, continuedInto }) => copiesOf(stillRemote, id, continuedInto).map((copy) => ({ diveId: id, ...copy }))),
      };
    },
  };
}

export type DeletionService = ReturnType<typeof createDeletionService>;
