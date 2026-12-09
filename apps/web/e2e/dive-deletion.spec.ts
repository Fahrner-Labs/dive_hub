// Deleting a Dive in a real browser (ADR 0026): asked first, back to the logbook with "Undo", restored from the
// deleted dives; and a Dive in SSI, kept there with a reminder and deleted there later, or deleted in both at once.
// Fixture: e2e/fixtures/deletable-computer.fit, dive 9 (apps/server/test/fixtures/write-deletion-fixture.ts).
import { expect, test, type Page } from '@playwright/test';
import { E2E_BASE_URL, deletableDive, diveNumber, diveRows, goToMore, sendToSsi, setPreferences } from './support.ts';

test.beforeAll(async ({ request }) => {
  await setPreferences(request, { language: null, units: null });
});

async function openDeleteDialog(page: Page, diveId: string, n: number) {
  await page.goto(`/#/dives/${diveId}`);
  await page.getByRole('button', { name: `More: Dive ${n}` }).click();
  await page.getByRole('menuitem', { name: 'Delete dive…' }).click();
  return page.getByRole('dialog', { name: `Delete Dive ${n}?` });
}
const logbookHeading = (page: Page) => page.getByRole('heading', { name: 'Logbook', level: 1 });
// A Dive's number is its place in the logbook (ADR 0048), so it is asked for; a deleted Dive has none and is named by its time.
const diveRow = (page: Page, n: number) => diveRows(page).filter({ hasText: new RegExp(`Number ${n}(?!\\d)`) });
const rowOf = (page: Page, id: string) => diveRows(page).filter({ has: page.locator(`a[href="#/dives/${id}"]`) });

test('deletes a dive after asking, offers Undo, and restores it from the deleted dives', { tag: ['@dives'] }, async ({ page, request }) => {
  const id = await deletableDive(request);
  const n = await diveNumber(request, id);
  let dialog = await openDeleteDialog(page, id, n);
  await expect(dialog).toContainText('You can restore it under “Deleted dives” on the logbook.');
  await expect(dialog.getByRole('button', { name: 'Delete here and in SSI' })).toHaveCount(0);
  // Cancel keeps it, and focus goes back to the menu that opened the dialog.
  await dialog.getByRole('button', { name: 'Cancel' }).click();
  await expect(page.getByRole('button', { name: `More: Dive ${n}` })).toBeFocused();

  dialog = await openDeleteDialog(page, id, n);
  await dialog.getByRole('button', { name: 'Delete dive' }).click();
  await expect(logbookHeading(page)).toBeFocused();
  await expect(page.locator('#main').getByText(`Dive ${n} deleted.`)).toBeVisible();
  // Its number goes to the next dive when a later one is in the logbook (the surface break pair): its link says it's gone.
  await expect(rowOf(page, id)).toHaveCount(0);
  await page.getByRole('button', { name: 'Undo' }).click();
  await expect(page.locator('#main').getByText(`Dive ${n} deleted.`)).toHaveCount(0);
  await expect(rowOf(page, id)).toBeVisible();
  await expect(logbookHeading(page)).toBeFocused();

  // Deleted elsewhere, then restored from the list; its history shows both.
  const { version } = await (await request.get(`/api/dives/${id}`)).json() as { version: number };
  await request.delete(`/api/dives/${id}`, { data: { version }, headers: { origin: E2E_BASE_URL } });
  await page.reload();
  await goToMore(page, 'Deleted dives (1)');
  const panel = page.locator('section', { has: page.getByRole('heading', { name: 'Deleted dives' }) });
  await expect(page.getByRole('heading', { name: 'Review', level: 1 })).toBeFocused();
  await expect(panel).toContainText(/Deleted .*2026/);
  await panel.getByRole('button', { name: /^Restore: .*2026/ }).click();
  await expect(panel).toHaveCount(0);
  await page.getByRole('main').getByRole('link', { name: 'Logbook' }).click();
  // The logbook may show its list from before the restore while it refreshes, where Number n is still the next dive.
  await expect(diveRow(page, n).locator(`a[href="#/dives/${id}"]`)).toBeVisible();
  await diveRow(page, n).click();
  await expect(page.locator('.history > li').first()).toContainText('Restored');
});

test('keeps a dive in SSI when asked to, reminds about it, and deletes it there later', { tag: ['@dives'] }, async ({ page, request }) => {
  const id = await deletableDive(request);
  const n = await diveNumber(request, id);
  await sendToSsi(request, id);
  const dialog = await openDeleteDialog(page, id, n);
  await expect(dialog).toContainText(/It is also in SSI, as dive \d+\. Delete it there too\? SSI’s app can’t bring it back\./);
  await dialog.getByRole('button', { name: 'Delete only here' }).click();
  await expect(page.locator('#main').getByText(new RegExp(`Dive ${n} deleted\\. It is still in SSI, as dive \\d+`))).toBeVisible();
  await page.getByRole('button', { name: 'Dismiss' }).click();
  await expect(logbookHeading(page)).toBeFocused();

  // Dismiss lasts for the visit; "Keep it in SSI" keeps the copy there on this client.
  await page.reload();
  await expect(page.locator('#main').getByText('A dive you deleted is still in SSI.')).toBeVisible();
  await page.getByRole('button', { name: 'Keep it in SSI' }).click();
  await expect(logbookHeading(page)).toBeFocused();
  await page.reload();
  await expect(page.locator('#main').getByText('A dive you deleted is still in SSI.')).toHaveCount(0);

  // The list still says where the dive is, and deletes it there.
  await goToMore(page, 'Deleted dives (1)');
  const panel = page.locator('section', { has: page.getByRole('heading', { name: 'Deleted dives' }) });
  await expect(page.getByRole('heading', { name: 'Review', level: 1 })).toBeFocused();
  await expect(panel).toContainText(/Still in SSI, as dive \d+\./);
  await panel.getByRole('button', { name: /^Delete in SSI: .*2026/ }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Delete in SSI' }).click();
  await expect(panel.getByText(/Still in SSI/)).toHaveCount(0);
  await expect(panel.getByRole('button', { name: /^Restore: .*2026/ })).toBeFocused();
  await expect(page.locator('#main').getByText('A dive you deleted is still in SSI.')).toHaveCount(0);
  await panel.getByRole('button', { name: /^Restore: .*2026/ }).click();
  await page.getByRole('main').getByRole('link', { name: 'Logbook' }).click();
  await expect(diveRow(page, n)).toBeVisible();
});

test('deletes a dive here and in SSI at once; Undo brings it back here only', { tag: ['@dives'] }, async ({ page, request }) => {
  const id = await deletableDive(request);
  const n = await diveNumber(request, id);
  await sendToSsi(request, id);
  const dialog = await openDeleteDialog(page, id, n);
  await dialog.getByRole('button', { name: 'Delete here and in SSI' }).click();
  await expect(page.locator('#main').getByText(`Dive ${n} deleted, here and in SSI. Undo brings it back here only.`)).toBeVisible();
  await expect(page.locator('#main').getByText('A dive you deleted is still in SSI.')).toHaveCount(0);
  await page.getByRole('button', { name: 'Undo' }).click();
  await diveRow(page, n).click();
  const ssi = page.locator('section', { has: page.getByRole('heading', { name: 'SSI', exact: true }) });
  await expect(ssi.getByText('Not in SSI yet.')).toBeVisible();
});

test('a deleted dive at two Providers keeps Restore and puts the "Delete in" actions in one menu', { tag: ['@dives'] }, async ({ page }) => {
  // Stubbed: one Dive deleted by hand, still at two Providers; the shared server holds no such data.
  const dive = {
    id: 'stub-a', diverId: 'stub-diver', version: 1, number: 101, startsAt: '2026-09-01T08:00:00.000Z', utcOffsetSeconds: 0, utcOffsetSource: 'device',
    durationSeconds: 1800, maxDepthM: 20, site: null, deletedAt: '2026-10-01T10:00:00.000Z', mergedInto: null, movedTo: null, continuedInto: null, appendedWith: [],
    stillAt: [{ provider: 'ssi', remoteNumber: 101 }, { provider: 'padi', remoteNumber: 42 }], waiting: [],
  };
  await page.route('**/api/dives/deleted', (route) => route.fulfill({
    json: {
      dives: [dive], total: 1,
      stillAt: [{ diveId: 'stub-a', provider: 'ssi', remoteNumber: 101 }, { diveId: 'stub-a', provider: 'padi', remoteNumber: 42 }],
    },
  }));
  let deleted = 0;
  await page.route('**/api/dives/stub-a/providers/*', (route) => {
    if (route.request().method() === 'DELETE') { deleted += 1; return route.fulfill({ status: 204 }); }
    return route.fallback();
  });
  await page.goto('/#/review?tab=deleted');
  const panel = page.locator('section', { has: page.getByRole('heading', { name: 'Deleted dives' }) });
  await expect(panel.getByRole('button', { name: /^Restore: / })).toBeVisible();
  // More than two actions: no loose "Delete in" buttons.
  await expect(panel.getByRole('button', { name: /^Delete in .*: / })).toHaveCount(0);
  await panel.getByRole('button', { name: /^Actions: / }).click();
  await expect(page.getByRole('menuitem', { name: /^Delete in / })).toHaveCount(2);
  await page.getByRole('menuitem', { name: /^Delete in / }).first().click();
  const dialog = page.getByRole('dialog');
  await dialog.getByRole('button', { name: /^Delete in / }).click();
  await expect.poll(() => deleted).toBe(1);
});

test('an appended dive whose copy Dive Hub linked is never offered, but a legacy waiting delete stays visible', { tag: ['@dives'] }, async ({ page }) => {
  // Stubbed as the server answers it now: an appended Dive with no stillAt, and a stopped delete queued before the fix (FAH-566).
  const dive = (id: string, number: number, startsAt: string) => ({
    id, diverId: 'stub-diver', version: 1, number, startsAt, utcOffsetSeconds: 0, utcOffsetSource: 'device', durationSeconds: 1800, maxDepthM: 20, site: null,
    deletedAt: '2026-10-01T10:00:00.000Z', mergedInto: null, movedTo: null, continuedInto: 'stub-kept', stillAt: [], waiting: [],
  });
  const first = { ...dive('stub-a', 101, '2026-09-01T08:00:00.000Z'), appendedWith: ['stub-b'] };
  const second = {
    ...dive('stub-b', 102, '2026-09-01T09:00:00.000Z'), appendedWith: ['stub-a'],
    waiting: [{ provider: 'ssi', action: 'delete', state: 'stopped', reason: 'provider_unavailable', dueAt: '2026-10-01T10:05:00.000Z' }],
  };
  await page.route('**/api/dives/deleted', (route) => route.fulfill({ json: { dives: [first, second], total: 2, stillAt: [] } }));
  await page.goto('/#/review?tab=deleted');
  const panel = page.locator('section', { has: page.getByRole('heading', { name: 'Deleted dives' }) });
  await expect(panel.getByRole('button', { name: /^Restore: / })).toBeVisible();
  await expect(panel.getByRole('button', { name: /^Delete in SSI: / })).toHaveCount(0);
  await expect(panel.getByRole('button', { name: /^Actions: / })).toHaveCount(0);
  await expect(panel.getByText(/Still in SSI/)).toHaveCount(0);
  await expect(panel.getByText(/Couldn’t delete it in SSI/)).toBeVisible();
});

test('pages the deleted dives with "Load more"', { tag: ['@dives'] }, async ({ page }) => {
  const dive = (id: string, number: number) => ({
    id, diverId: 'stub-diver', version: 1, number, startsAt: '2026-09-01T08:00:00.000Z', utcOffsetSeconds: 0, utcOffsetSource: 'device',
    durationSeconds: 1800, maxDepthM: 20, site: null, deletedAt: '2026-10-01T10:00:00.000Z',
    mergedInto: null, movedTo: null, continuedInto: null, appendedWith: [], stillAt: [], waiting: [],
  });
  await page.route('**/api/dives/deleted*', (route) => {
    const cursor = new URL(route.request().url()).searchParams.get('cursor');
    if (cursor === 'page-2') return route.fulfill({ json: { dives: [dive('stub-b', 202)], total: 2, stillAt: [] } });
    return route.fulfill({ json: { dives: [dive('stub-a', 201)], total: 2, nextCursor: 'page-2', stillAt: [] } });
  });
  await page.goto('/#/review?tab=deleted');
  const panel = page.locator('section', { has: page.getByRole('heading', { name: 'Deleted dives' }) });
  await expect(panel.getByText('Dive 201')).toBeVisible();
  await expect(panel.getByText('Dive 202')).toHaveCount(0);
  await panel.getByRole('button', { name: 'Load more' }).click();
  await expect(panel.getByText('Dive 202')).toBeVisible();
  await expect(panel.getByRole('button', { name: 'Load more' })).toHaveCount(0);
});
