// Deleting a Dive (ADR 0026, 0027): what the confirmation offers about the Dive's copies at Providers, and what the
// logbook shows afterwards (the deleted Dive with "Undo", the reminder about dives still at a Provider, the list of
// deleted dives).
import { useSyncExternalStore } from 'react';
import type { ProviderStatusView } from '../api.ts';

/** A Provider the Dive is at, with its dive number there. */
export interface CopyAt {
  provider: string;
  remoteNumber: number | null;
}

/**
 * What the delete dialog asks: `ask` lists the Providers it can delete the copy at too (its Diver is connected),
 * `cannot` those where the copy stays (not connected any more), `itself` those whose Connection deletes the copy by itself
 * a few minutes later (ADR 0056: not asked, the dialog says so). All empty: one "Delete dive" button.
 */
export interface DeleteChoice {
  ask: CopyAt[];
  cannot: CopyAt[];
  itself: CopyAt[];
}

/** Undefined while the Dive's state at the Providers is loading: the dialog waits before offering anything. */
export function deleteChoice(
  statuses: (Pick<ProviderStatusView, 'provider' | 'connection' | 'current'> & { deletesItself?: boolean })[] | undefined,
  /** Providers that delete by themselves for another reason than the status (a merge's pair says so itself). */
  itself: readonly string[] = [],
): DeleteChoice | undefined {
  if (!statuses) return undefined;
  const at = statuses.filter((s) => s.current);
  const copy = (s: (typeof at)[number]) => ({ provider: s.provider, remoteNumber: s.current!.remoteNumber });
  const byItself = (s: (typeof at)[number]) => !!s.connection && (s.deletesItself === true || itself.includes(s.provider));
  return {
    ask: at.filter((s) => s.connection && !byItself(s)).map(copy), cannot: at.filter((s) => !s.connection).map(copy),
    itself: at.filter(byItself).map(copy),
  };
}

/** The Dive just deleted, for the logbook's notice with "Undo". */
export interface JustDeleted {
  id: string;
  /** "Dive 9", or its time when it has no number. */
  name: string;
  /** What happened to its copy at each Provider it was at (the server's answer), with the Provider's name. */
  copies: { provider: string; name: string; copy: 'deleted' | 'kept'; remoteNumber: number | null }[];
  /** The ids of the Providers whose Connection deletes the copy by itself in a few minutes; Undo cancels that. */
  byThemselves: string[];
  /**
   * Its state at the Providers could not be read when it was deleted: a copy may stay there, so the result and the
   * notice say so instead of claiming no copies.
   */
  unknown?: boolean;
}

/**
 * The delete question asked once for several Dives (FAH-563): per Provider how many of them are asked about, stay
 * there, or delete themselves. `ask` names the Providers the shared button covers, in first-seen order.
 */
export interface SharedProviderQuestion {
  provider: string;
  asked: number;
  stays: number;
  itself: number;
}
export interface SharedDeleteChoice {
  providers: SharedProviderQuestion[];
  ask: string[];
  /** Dives whose state at the Providers could not be read: a copy may stay there. */
  unknown: number;
}

/**
 * Folds the per-Dive `deleteChoice` into one question for the selection. Undefined while any Dive's state at the
 * Providers is still loading: the dialog waits. A Dive whose state could not be read (`'unknown'`) asks nothing, but
 * is counted so the dialog and the result can say a copy may stay there. Dives without a copy add nothing.
 */
export function sharedDeleteChoice(choices: readonly (DeleteChoice | 'unknown' | undefined)[]): SharedDeleteChoice | undefined {
  if (choices.some((c) => c === undefined)) return undefined;
  const byProvider = new Map<string, SharedProviderQuestion>();
  const at = (provider: string) => {
    let question = byProvider.get(provider);
    if (!question) {
      question = { provider, asked: 0, stays: 0, itself: 0 };
      byProvider.set(provider, question);
    }
    return question;
  };
  let unknown = 0;
  for (const choice of choices) {
    if (choice === 'unknown') {
      unknown += 1;
      continue;
    }
    if (choice === undefined) continue;
    for (const copy of choice.ask) at(copy.provider).asked += 1;
    for (const copy of choice.cannot) at(copy.provider).stays += 1;
    for (const copy of choice.itself) at(copy.provider).itself += 1;
  }
  const providers = [...byProvider.values()];
  return { providers, ask: providers.filter((p) => p.asked > 0).map((p) => p.provider), unknown };
}

/** What happened to the copies at one Provider across several deleted Dives. */
export interface ProviderCopies {
  provider: string;
  name: string;
  deleted: number;
  kept: number;
  /** A copy its Connection deletes by itself in a few minutes; Undo cancels that, so it does not count as staying. */
  itself: number;
}
export interface CopiesSummary {
  providers: ProviderCopies[];
  copiesDeleted: number;
  copiesKept: number;
  copiesItself: number;
  /** Dives whose state at the Providers was unknown when they were deleted: a copy may stay there. */
  copiesUnknown: number;
}

/** The copies of several just-deleted Dives, per Provider, for the notice and the result. */
export function copiesSummary(entries: readonly JustDeleted[]): CopiesSummary {
  const byProvider = new Map<string, ProviderCopies>();
  const at = (copy: JustDeleted['copies'][number]) => {
    let provider = byProvider.get(copy.provider);
    if (!provider) {
      provider = { provider: copy.provider, name: copy.name, deleted: 0, kept: 0, itself: 0 };
      byProvider.set(copy.provider, provider);
    }
    return provider;
  };
  for (const entry of entries) {
    for (const copy of entry.copies) {
      const provider = at(copy);
      if (copy.copy === 'deleted') provider.deleted += 1;
      else if (entry.byThemselves.includes(copy.provider)) provider.itself += 1;
      else provider.kept += 1;
    }
  }
  const providers = [...byProvider.values()];
  return {
    providers,
    copiesDeleted: providers.reduce((sum, p) => sum + p.deleted, 0),
    copiesKept: providers.reduce((sum, p) => sum + p.kept, 0),
    copiesItself: providers.reduce((sum, p) => sum + p.itself, 0),
    copiesUnknown: entries.filter((entry) => entry.unknown).length,
  };
}

/** One Dive's outcome of a delete run: deleted (with its copies) or failed (with the server's refusal). */
export type DeleteOutcome =
  | { status: 'deleted'; dive: JustDeleted }
  | { status: 'failed'; id: string; name: string; error: unknown };

/** The result of deleting several Dives: the text's key, the copy counts and the failed Dives with their reason. */
export interface DeleteResultNotice extends CopiesSummary {
  /** resultAll: every Dive deleted; resultSome: both; resultNone: nothing deleted. */
  key: 'deleted.resultAll' | 'deleted.resultSome' | 'deleted.resultNone';
  deleted: number;
  total: number;
  failed: { id: string; name: string; error: unknown }[];
}

export function deleteResultNotice(results: readonly DeleteOutcome[]): DeleteResultNotice {
  const dives = results.flatMap((result) => (result.status === 'deleted' ? [result.dive] : []));
  const failed = results.flatMap((result) => (result.status === 'failed' ? [{ id: result.id, name: result.name, error: result.error }] : []));
  return {
    ...copiesSummary(dives),
    key: dives.length === 0 ? 'deleted.resultNone' : failed.length === 0 ? 'deleted.resultAll' : 'deleted.resultSome',
    deleted: dives.length,
    total: results.length,
    failed,
  };
}

/** The notice's sentence for a Dive just deleted, and the copy it names (deleted ones first). */
export function deletedNotice(copies: JustDeleted['copies']) {
  const deleted = copies.filter((c) => c.copy === 'deleted');
  if (deleted.length > 0) return { key: 'deleted.noticeBoth' as const, copies: deleted };
  const kept = copies.filter((c) => c.copy === 'kept');
  if (kept.length > 0) return { key: 'deleted.noticeKept' as const, copies: kept };
  return { key: 'deleted.notice' as const, copies: [] };
}

interface State {
  /** The Dives just deleted, for the logbook's notice with one "Undo"; empty when none. */
  justDeleted: readonly JustDeleted[];
  /** The reminder about deleted dives still at a Provider, dismissed for this visit; it comes back on reload. */
  reminderDismissed: boolean;
  /**
   * The deleted Dives' Provider copies the User chose to keep there ("Keep it in SSI"), as `diveId:provider`. Kept on this
   * client (localStorage), so the reminder stays away across visits; the server still lists the copy as still there.
   */
  kept: Set<string>;
}

const KEPT_KEY = 'divehub.deleted-kept-at-provider';

/** The key of one kept copy. */
export const copyKey = (c: { diveId: string; provider: string }) => `${c.diveId}:${c.provider}`;

/** The kept copies from their stored form; an unreadable value keeps none. */
export function parseKeptCopies(raw: string | null | undefined): Set<string> {
  if (!raw) return new Set();
  try {
    const value: unknown = JSON.parse(raw);
    return new Set(Array.isArray(value) ? value.filter((v): v is string => typeof v === 'string') : []);
  } catch {
    return new Set();
  }
}

function readKept(): Set<string> {
  try {
    return parseKeptCopies(localStorage.getItem(KEPT_KEY));
  } catch {
    return new Set();
  }
}

function writeKept(kept: Set<string>) {
  try {
    localStorage.setItem(KEPT_KEY, JSON.stringify([...kept]));
  } catch {
    // A browser that keeps no storage shows the reminder again on the next visit; nothing else depends on it.
  }
}

/** The copies still worth reminding about: those the User did not say to keep at the Provider. */
export const stillToShow = <T extends { diveId: string; provider: string }>(still: readonly T[], kept: ReadonlySet<string>) =>
  still.filter((c) => !kept.has(copyKey(c)));

// Shared by the dive page (which deletes and leaves) and the logbook (which shows the outcome): the page changes in between.
let state: State = { justDeleted: [], reminderDismissed: false, kept: readKept() };
const listeners = new Set<() => void>();

export function updateDeletion(change: Partial<State>) {
  state = { ...state, ...change };
  for (const listener of listeners) listener();
}

/** "Keep it in SSI": stop reminding about these copies on this client, also on later visits. */
export function keepCopies(copies: readonly { diveId: string; provider: string }[]) {
  const kept = new Set(state.kept);
  for (const c of copies) kept.add(copyKey(c));
  writeKept(kept);
  updateDeletion({ kept });
}

/** Another User signs in (or nobody): neither the last one's deleted Dive nor its kept copies are theirs. */
export const resetDeletion = () => {
  writeKept(new Set());
  updateDeletion({ justDeleted: [], reminderDismissed: false, kept: new Set() });
};

export const deletionState = (): State => state;

export function useDeletion(): State {
  return useSyncExternalStore(
    (listener) => { listeners.add(listener); return () => listeners.delete(listener); },
    deletionState,
  );
}
