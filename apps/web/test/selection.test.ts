// The logbook's selection (FAH-562): a pure value, so all/none on the page and clearing when the view changes are pinned
// without a browser. It knows nothing of the action bar's actions.
import { describe, expect, it } from 'vitest';
import { allSelectedOnPage, NO_SELECTION, selectedCount, selectedOnPage, selectionAfter } from '../src/lib/selection.ts';

const page = ['a', 'b', 'c'];
const started = () => selectionAfter(NO_SELECTION, { type: 'start' });

describe('selection mode', () => {
  it('starts with nothing selected and is left with nothing selected', () => {
    const on = started();
    expect(on.active).toBe(true);
    expect(selectedCount(on, page)).toBe(0);
    expect(selectionAfter(on, { type: 'cancel' })).toEqual(NO_SELECTION);
  });

  it('toggles single Dives, including Dives of several Divers', () => {
    let selection = started();
    selection = selectionAfter(selection, { type: 'toggle', id: 'dive-of-diver-1' });
    selection = selectionAfter(selection, { type: 'toggle', id: 'dive-of-diver-2' });
    expect([...selection.ids].sort()).toEqual(['dive-of-diver-1', 'dive-of-diver-2']);
    selection = selectionAfter(selection, { type: 'toggle', id: 'dive-of-diver-1' });
    expect([...selection.ids]).toEqual(['dive-of-diver-2']);
  });
});

describe('all on this page', () => {
  it('selects every Dive of the page', () => {
    const selection = selectionAfter(started(), { type: 'allOnPage', ids: page });
    expect(selection.ids).toEqual(new Set(page));
    expect(allSelectedOnPage(selection, page)).toBe(true);
  });

  it('deselects them all again when every Dive is already selected', () => {
    let selection = selectionAfter(started(), { type: 'allOnPage', ids: page });
    selection = selectionAfter(selection, { type: 'allOnPage', ids: page });
    expect(selectedCount(selection, page)).toBe(0);
    expect(allSelectedOnPage(selection, page)).toBe(false);
  });

  it('selects the rest when only some are selected', () => {
    let selection = selectionAfter(started(), { type: 'toggle', id: 'b' });
    selection = selectionAfter(selection, { type: 'allOnPage', ids: page });
    expect(selection.ids).toEqual(new Set(page));
  });
});

describe('a change of the view', () => {
  it('clears the selection but leaves the mode on', () => {
    let selection = selectionAfter(started(), { type: 'allOnPage', ids: page });
    selection = selectionAfter(selection, { type: 'viewChanged' });
    expect(selection.active).toBe(true);
    expect(selectedCount(selection, page)).toBe(0);
  });

  it('changes nothing while the mode is off', () => {
    expect(selectionAfter(NO_SELECTION, { type: 'viewChanged' })).toEqual(NO_SELECTION);
  });
});

describe('Dives that leave the page', () => {
  it('does not count or act on ids that are not on the page', () => {
    let selection = selectionAfter(started(), { type: 'toggle', id: 'gone' });
    selection = selectionAfter(selection, { type: 'toggle', id: 'a' });
    expect(selectedCount(selection, page)).toBe(1);
    expect([...selectedOnPage(selection, page)]).toEqual(['a']);
    expect(allSelectedOnPage(selection, page)).toBe(false);
  });

  it('still selects all of the page when a marked Dive has left it', () => {
    let selection = selectionAfter(started(), { type: 'toggle', id: 'gone' });
    selection = selectionAfter(selection, { type: 'allOnPage', ids: page });
    expect(selectedOnPage(selection, page)).toEqual(new Set(page));
  });
});
