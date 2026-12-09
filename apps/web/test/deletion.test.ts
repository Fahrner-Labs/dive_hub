// What the delete dialog offers about the Dive's copies at Providers, and the notice after deleting (ADR 0026, 0027).
import { afterEach, describe, expect, it, vi } from 'vitest';
import { api, deletedDiveVersions } from '../src/api.ts';
import {
  copiesSummary, copyKey, deleteChoice, deletedNotice, deleteResultNotice, deletionState, keepCopies, parseKeptCopies, resetDeletion,
  sharedDeleteChoice, stillToShow, updateDeletion, type DeleteChoice, type JustDeleted,
} from '../src/lib/deletion.ts';

const connection = { id: 'c1', state: 'active' as const, accountLabel: 'erika@example.com' };
const current = { remoteId: '9', remoteNumber: 8, sentAt: '2026-10-05T10:00:00Z', upToDate: true, updateRemovesVerification: false, number: null };

describe('deleteChoice', () => {
  it('waits while the Dive\'s state at the Providers loads', () => {
    expect(deleteChoice(undefined)).toBeUndefined();
  });

  it('asks nothing about a Provider the Dive isn\'t at', () => {
    expect(deleteChoice([{ provider: 'ssi', connection, current: null }])).toEqual({ ask: [], cannot: [], itself: [] });
    expect(deleteChoice([])).toEqual({ ask: [], cannot: [], itself: [] });
  });

  it('asks whether to delete it there too while its Diver is connected', () => {
    expect(deleteChoice([{ provider: 'ssi', connection, current }])).toEqual({ ask: [{ provider: 'ssi', remoteNumber: 8 }], cannot: [], itself: [] });
    // Signing in again may still work (a kept password); the server says if not.
    expect(deleteChoice([{ provider: 'ssi', connection: { ...connection, state: 'needs_sign_in' }, current }])?.ask).toHaveLength(1);
  });

  it('says it stays there when its Diver is no longer connected, per Provider', () => {
    expect(deleteChoice([
      { provider: 'ssi', connection: null, current: { ...current, remoteNumber: null } },
      { provider: 'padi', connection, current },
    ])).toEqual({ ask: [{ provider: 'padi', remoteNumber: 8 }], cannot: [{ provider: 'ssi', remoteNumber: null }], itself: [] });
  });

  it('does not ask about a Provider whose Connection deletes by itself, by its status or by a merge pair', () => {
    expect(deleteChoice([{ provider: 'ssi', connection, current, deletesItself: true }])).toEqual({
      ask: [], cannot: [], itself: [{ provider: 'ssi', remoteNumber: 8 }],
    });
    expect(deleteChoice([{ provider: 'ssi', connection, current }], ['ssi'])?.ask).toEqual([]);
    expect(deleteChoice([{ provider: 'ssi', connection, current }], ['padi'])?.ask).toHaveLength(1);
  });
});

describe('sharedDeleteChoice', () => {
  const at = (provider: string, remoteNumber: number | null = 8) => ({ provider, remoteNumber });
  const choice = (ask: string[] = [], cannot: string[] = [], itself: string[] = []): DeleteChoice => ({
    ask: ask.map((p) => at(p)), cannot: cannot.map((p) => at(p, null)), itself: itself.map((p) => at(p)),
  });

  it('waits while any Dive\'s state at the Providers loads', () => {
    expect(sharedDeleteChoice([undefined])).toBeUndefined();
    expect(sharedDeleteChoice([choice(['ssi']), undefined])).toBeUndefined();
  });

  it('asks nothing when no selected Dive has a copy at a Provider', () => {
    expect(sharedDeleteChoice([choice(), choice()])).toEqual({ providers: [], ask: [], unknown: 0 });
    expect(sharedDeleteChoice([])).toEqual({ providers: [], ask: [], unknown: 0 });
  });

  it('counts per Provider the Dives asked about, staying there and deleting themselves', () => {
    expect(sharedDeleteChoice([
      choice(['ssi'], ['padi'], ['suunto']),
      choice(['ssi']),
      choice([], ['ssi', 'padi']),
    ])).toEqual({
      providers: [
        { provider: 'ssi', asked: 2, stays: 1, itself: 0 },
        { provider: 'padi', asked: 0, stays: 2, itself: 0 },
        { provider: 'suunto', asked: 0, stays: 0, itself: 1 },
      ],
      ask: ['ssi'],
      unknown: 0,
    });
  });

  it('asks about every Provider when the Dives are at several', () => {
    const shared = sharedDeleteChoice([choice(['ssi']), choice(['padi', 'ssi'])]);
    expect(shared?.ask).toEqual(['ssi', 'padi']);
    expect(shared?.providers.find((p) => p.provider === 'ssi')).toEqual({ provider: 'ssi', asked: 2, stays: 0, itself: 0 });
  });

  it('counts a Dive whose state at the Providers is unknown, so the result can say a copy may stay', () => {
    expect(sharedDeleteChoice([choice(['ssi']), 'unknown'])).toEqual({
      providers: [{ provider: 'ssi', asked: 1, stays: 0, itself: 0 }],
      ask: ['ssi'],
      unknown: 1,
    });
    expect(sharedDeleteChoice(['unknown', 'unknown'])).toEqual({ providers: [], ask: [], unknown: 2 });
  });
});

describe('deletedNotice', () => {
  const copy = (copy: 'deleted' | 'kept', provider = 'ssi') => ({ provider, name: provider.toUpperCase(), copy, remoteNumber: 8 });

  it('says what happened to the copies, deleted ones first', () => {
    expect(deletedNotice([])).toEqual({ key: 'deleted.notice', copies: [] });
    expect(deletedNotice([copy('kept')])).toEqual({ key: 'deleted.noticeKept', copies: [copy('kept')] });
    expect(deletedNotice([copy('deleted')])).toEqual({ key: 'deleted.noticeBoth', copies: [copy('deleted')] });
    expect(deletedNotice([copy('kept', 'padi'), copy('deleted')]).copies).toEqual([copy('deleted')]);
  });
});

describe('deleteResultNotice', () => {
  const copy = (provider: string, copy: 'deleted' | 'kept', remoteNumber: number | null = 8) =>
    ({ provider, name: provider.toUpperCase(), copy, remoteNumber });
  const deleted = (id: string, name: string, copies: JustDeleted['copies'] = [], byThemselves: string[] = []): JustDeleted =>
    ({ id, name, copies, byThemselves });

  it('says how many Dives were deleted when all worked', () => {
    const notice = deleteResultNotice([
      { status: 'deleted', dive: deleted('d1', 'Dive 1', [copy('ssi', 'deleted')]) },
      { status: 'deleted', dive: deleted('d2', 'Dive 2') },
    ]);
    expect(notice.key).toBe('deleted.resultAll');
    expect(notice.deleted).toBe(2);
    expect(notice.total).toBe(2);
    expect(notice.copiesDeleted).toBe(1);
    expect(notice.copiesKept).toBe(0);
    expect(notice.failed).toEqual([]);
  });

  it('lists the Dives that failed, with their error, and still counts the others', () => {
    const error = new Error('changed');
    const notice = deleteResultNotice([
      { status: 'deleted', dive: deleted('d1', 'Dive 1') },
      { status: 'failed', id: 'd2', name: 'Dive 2', error },
    ]);
    expect(notice.key).toBe('deleted.resultSome');
    expect(notice.deleted).toBe(1);
    expect(notice.total).toBe(2);
    expect(notice.failed).toEqual([{ id: 'd2', name: 'Dive 2', error }]);
  });

  it('says nothing was deleted when every Dive failed', () => {
    const notice = deleteResultNotice([
      { status: 'failed', id: 'd1', name: 'Dive 1', error: new Error('a') },
      { status: 'failed', id: 'd2', name: 'Dive 2', error: new Error('b') },
    ]);
    expect(notice.key).toBe('deleted.resultNone');
    expect(notice.deleted).toBe(0);
    expect(notice.failed).toHaveLength(2);
  });

  it('counts the copies per Provider, deleted or kept', () => {
    const notice = deleteResultNotice([
      {
        status: 'deleted',
        dive: deleted('d1', 'Dive 1', [copy('ssi', 'deleted'), copy('padi', 'kept', 3)]),
      },
    ]);
    expect(notice.copiesDeleted).toBe(1);
    expect(notice.copiesKept).toBe(1);
    expect(notice.providers).toEqual([
      { provider: 'ssi', name: 'SSI', deleted: 1, kept: 0, itself: 0 },
      { provider: 'padi', name: 'PADI', deleted: 0, kept: 1, itself: 0 },
    ]);
  });

  it('counts a copy its Connection deletes itself as such, not as staying', () => {
    const notice = deleteResultNotice([
      { status: 'deleted', dive: deleted('d1', 'Dive 1', [copy('ssi', 'kept')], ['ssi']) },
    ]);
    expect(notice.copiesKept).toBe(0);
    expect(notice.copiesItself).toBe(1);
    expect(notice.providers).toEqual([{ provider: 'ssi', name: 'SSI', deleted: 0, kept: 0, itself: 1 }]);
  });

  it('counts a Dive whose state at the Providers was unknown, so the result says a copy may stay', () => {
    const notice = deleteResultNotice([
      { status: 'deleted', dive: { ...deleted('d1', 'Dive 1'), unknown: true } },
      { status: 'deleted', dive: deleted('d2', 'Dive 2', [copy('ssi', 'deleted')]) },
    ]);
    expect(notice.key).toBe('deleted.resultAll');
    expect(notice.deleted).toBe(2);
    expect(notice.copiesUnknown).toBe(1);
    expect(notice.copiesDeleted).toBe(1);
  });
});

describe('copiesSummary', () => {
  it('sums several Dives per Provider', () => {
    const summary = copiesSummary([
      { id: 'd1', name: 'Dive 1', copies: [{ provider: 'ssi', name: 'SSI', copy: 'deleted', remoteNumber: 8 }], byThemselves: [] },
      {
        id: 'd2', name: 'Dive 2',
        copies: [{ provider: 'ssi', name: 'SSI', copy: 'kept', remoteNumber: 9 }, { provider: 'padi', name: 'PADI', copy: 'deleted', remoteNumber: 3 }],
        byThemselves: [],
      },
    ]);
    expect(summary).toEqual({
      providers: [
        { provider: 'ssi', name: 'SSI', deleted: 1, kept: 1, itself: 0 },
        { provider: 'padi', name: 'PADI', deleted: 1, kept: 0, itself: 0 },
      ],
      copiesDeleted: 2,
      copiesKept: 1,
      copiesItself: 0,
      copiesUnknown: 0,
    });
  });
});

describe('keeping a deleted Dive in a Provider', () => {
  const copy = (diveId: string, provider: string) => ({ diveId, provider, remoteNumber: 8 });

  it('keeps copies on the client, so a later visit knows them', () => {
    expect(parseKeptCopies(null)).toEqual(new Set());
    expect(parseKeptCopies('not json')).toEqual(new Set());
    expect(parseKeptCopies('{"a":1}')).toEqual(new Set());
    expect(parseKeptCopies(JSON.stringify([copyKey(copy('d1', 'ssi')), 7]))).toEqual(new Set(['d1:ssi']));
  });

  it('leaves out the copies the User kept there, for that Dive and Provider only', () => {
    const still = [copy('d1', 'ssi'), copy('d1', 'padi'), copy('d2', 'ssi')];
    expect(stillToShow(still, new Set())).toEqual(still);
    expect(stillToShow(still, new Set(['d1:ssi']))).toEqual([copy('d1', 'padi'), copy('d2', 'ssi')]);
  });

  it('forgets them when another User signs in', () => {
    keepCopies([copy('d3', 'ssi')]);
    expect(deletionState().kept.has('d3:ssi')).toBe(true);
    resetDeletion();
    expect(deletionState().kept.has('d3:ssi')).toBe(false);
  });
});

describe('the logbook\'s deletion state', () => {
  it('starts empty again for the next User', () => {
    updateDeletion({ justDeleted: [{ id: 'd1', name: 'Dive 9', copies: [], byThemselves: [] }] });
    resetDeletion();
    expect(deletionState().justDeleted).toEqual([]);
  });
});

describe('finding the versions to undo a bulk delete', () => {
  // The deleted list is paginated (25 by default): a just-deleted Dive is not always on the loaded page, so Undo pages it.
  const deletedPage = (dives: { id: string; version: number }[], nextCursor?: string) => ({
    data: { dives, total: dives.length, stillAt: [], ...(nextCursor ? { nextCursor } : {}) },
    response: new Response(null, { status: 200 }),
  });
  const pages: Record<string, { dives: { id: string; version: number }[]; nextCursor?: string }> = {
    '': { dives: [{ id: 'other', version: 1 }], nextCursor: 'c1' },
    c1: { dives: [{ id: 'd2', version: 4 }, { id: 'd1', version: 5 }], nextCursor: 'c2' },
    c2: { dives: [{ id: 'older', version: 2 }] },
  };
  const stub = () => vi.spyOn(api, 'GET').mockImplementation((async (_path: string, options: { params?: { query?: { cursor?: string } } }) => {
    const page = pages[(options.params?.query?.cursor ?? '') as keyof typeof pages]!;
    return deletedPage(page.dives, page.nextCursor);
  }) as never);
  afterEach(() => vi.restoreAllMocks());

  it('pages until every Dive is found and then stops', async () => {
    const get = stub();
    // Both are on the second page; the third is never asked for.
    expect(await deletedDiveVersions(['d1', 'd2'])).toEqual(new Map([['d2', 4], ['d1', 5]]));
    expect(get).toHaveBeenCalledTimes(2);
  });

  it('leaves out a Dive no longer deleted, after the whole list', async () => {
    const get = stub();
    // A restored or purged Dive is never found; the rest still come back.
    expect(await deletedDiveVersions(['d1', 'gone'])).toEqual(new Map([['d1', 5]]));
    expect(get).toHaveBeenCalledTimes(3);
  });
});
