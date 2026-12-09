/**
 * The logbook's selection mode (FAH-562): whether it is on and which Dives are marked. A pure value, so the page keeps
 * it in state and this pins all/none on the page and clearing when the view changes. It knows nothing of the action bar's
 * actions; they take the selection, not the other way round.
 */
export interface DiveSelection {
  /** Whether selection mode is on. */
  active: boolean;
  /** The ids of the marked Dives. The page intersects them with what it shows; a marked Dive that has left the page is
   * kept here but not counted or acted on. */
  ids: ReadonlySet<string>;
}

/** Nothing selected, and selection mode off. */
export const NO_SELECTION: DiveSelection = { active: false, ids: new Set() };

/** What the User did to the selection. */
export type SelectionChange =
  | { type: 'start' }
  | { type: 'cancel' }
  | { type: 'toggle'; id: string }
  /** "All on this page": all of these ids, or none of them when every one is already selected. */
  | { type: 'allOnPage'; ids: readonly string[] }
  /** The page, filter, sort or search changed: the Dives on screen are not the ones that were marked. */
  | { type: 'viewChanged' };

/** The selection after the User's change. */
export function selectionAfter(selection: DiveSelection, change: SelectionChange): DiveSelection {
  switch (change.type) {
    case 'start':
      return { active: true, ids: new Set() };
    case 'cancel':
      return NO_SELECTION;
    case 'viewChanged':
      return selection.active ? { active: true, ids: new Set() } : NO_SELECTION;
    case 'toggle': {
      const ids = new Set(selection.ids);
      if (ids.has(change.id)) ids.delete(change.id); else ids.add(change.id);
      return { active: true, ids };
    }
    case 'allOnPage':
      // A second press of "All on this page" takes them off again.
      return { active: true, ids: allSelectedOnPage(selection, change.ids) ? new Set() : new Set(change.ids) };
  }
}

/** The marked Dives that are on the page the User is looking at. */
export function selectedOnPage(selection: DiveSelection, pageIds: readonly string[]): ReadonlySet<string> {
  return new Set(pageIds.filter((id) => selection.ids.has(id)));
}

/** Every Dive of the page is selected, and there is at least one. */
export function allSelectedOnPage(selection: DiveSelection, pageIds: readonly string[]): boolean {
  return pageIds.length > 0 && pageIds.every((id) => selection.ids.has(id));
}

/** How many Dives of the page are selected. Ids that have left the page since they were marked are not counted. */
export function selectedCount(selection: DiveSelection, pageIds: readonly string[]): number {
  return selectedOnPage(selection, pageIds).size;
}
