// The remote dive a Dive has at a Provider now (ADR 0024). A file of its own that imports only the database layer, so the
// Waiting push queue (which `revisions/revisions.ts` calls) and `remote-state.ts` (which reaches `dives/`) share one rule.
import type { push } from '../db/schema.js';

export type PushRow = typeof push.$inferSelect;

/**
 * The remote dive a Dive has at one Provider now, from its Pushes there (newest first): the last confirmed one with an
 * ID, unless a later delete or a "found gone" came after it.
 */
export function currentRemote(pushes: PushRow[]): PushRow | null {
  for (const p of pushes) {
    if (p.remoteGone) return null;
    if (p.state !== 'confirmed') continue;
    if (p.action === 'delete') return null;
    if (p.remoteId) return p;
  }
  return null;
}

/**
 * The action of the Dive's first Push at a Provider, whichever order `pushes` came in: `create` when Dive Hub made
 * the copy there, `link` when it was already there (imported from it, or matched to an entry the User made there).
 */
export function firstAction(pushes: PushRow[]): PushRow['action'] | null {
  let first: PushRow | null = null;
  for (const p of pushes) {
    if (!first || p.createdAt < first.createdAt || (p.createdAt.getTime() === first.createdAt.getTime() && p.id < first.id)) first = p;
  }
  return first?.action ?? null;
}
