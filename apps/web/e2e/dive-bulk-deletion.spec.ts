// Deleting several Dives at once in the logbook (FAH-563) in a real browser: selection mode, the one shared Provider
// question, the result notice with one "Undo" for all, and a Dive changed meanwhile that fails alone and stays marked.
// Fixtures: e2e/fixtures/deletable-computer.fit (dive 9) and assessed-computer.fit, each sent to the fake SSI the
// deletion tests use.
import { expect, test, type APIRequestContext, type Page } from '@playwright/test';
import {
  assessedDive, deletableDive, diveNumber, diveRows, editElsewhere, guardedRoute, headers, sendToSsi, setPreferences, uniqueWord,
} from './support.ts';

test.beforeAll(async ({ request }) => {
  await setPreferences(request, { language: null, units: null });
});

const selection = (page: Page) => page.getByRole('region', { name: 'Selection' });
/** A row by its Dive, in or out of selection mode (where its title is not a link). */
const row = (page: Page, id: string) => page.locator(`.dive-row[data-dive-id="${id}"]`);

/** Sets a Dive's notes, so the logbook can be narrowed to the two Dives a run uses (their notes keep the marker). */
async function setNotes(api: APIRequestContext, id: string, notes: string) {
  const dive = await (await api.get(`/api/dives/${id}`)).json() as { version: number };
  const patched = await api.patch(`/api/dives/${id}`, { data: { version: dive.version, notes }, headers });
  expect(patched.ok(), await patched.text()).toBe(true);
}

/** What a run leaves behind: no deleted Dive, no copy at SSI, the site and notes as the fixtures have them. */
async function cleanUp(api: APIRequestContext, ids: readonly string[]) {
  for (const id of ids) {
    const deleted = ((await (await api.get('/api/dives/deleted?limit=200')).json()) as { dives: { id: string; version: number }[] }).dives;
    const gone = deleted.find((d) => d.id === id);
    if (gone) await api.post(`/api/dives/${id}/restore`, { data: { version: gone.version }, headers });
    const status = await (await api.get(`/api/dives/${id}/providers/ssi`)).json() as { current: unknown };
    if (status.current) await api.delete(`/api/dives/${id}/providers/ssi`, { headers });
    const dive = await (await api.get(`/api/dives/${id}`)).json() as { version: number };
    await api.patch(`/api/dives/${id}`, { data: { version: dive.version, notes: null, siteId: null }, headers });
  }
}

let used: string[] = [];
test.afterEach(async ({ request }) => {
  await cleanUp(request, used);
  used = [];
});

test('selects Dives by their rows and with "All on this page", and a page change clears the marks', { tag: ['@dives'] }, async ({ page, request }) => {
  // Selection and its clearing are the app's own behaviour, so the list is stubbed to 30 Dives: the seeded logbook is
  // shorter than a page, but the spec asks for "select a row, all on this page, and a page change clears the marks".
  // The deleting below runs against the real server and the SSI fake.
  const template = ((await (await request.get('/api/dives?limit=1')).json()) as { dives: Record<string, unknown>[] }).dives[0]!;
  const total = 30;
  const all = Array.from({ length: total }, (_, i) => ({
    ...template, id: `stub-dive-${i}`, number: 1000 + i, startsAt: new Date(Date.UTC(2026, 5, 1) - i * 3_600_000).toISOString(), waiting: [],
  }));
  await page.route('**/api/dives*', guardedRoute(async (route) => {
    if (new URL(route.request().url()).pathname !== '/api/dives') return route.fallback();
    const url = new URL(route.request().url());
    const limit = Number(url.searchParams.get('limit') ?? 25);
    const offset = Number(url.searchParams.get('offset') ?? 0);
    await route.fulfill({
      json: {
        dives: all.slice(offset, offset + limit), months: [], total,
        totals: { dives: total, durationSeconds: 0, deepestM: 0 },
        counts: { noRecording: 0, noSite: 0, withFindings: 0, notAtProvider: 0, changedSinceSent: 0 },
      },
    });
  }));

  await page.goto('/#/');
  await expect(diveRows(page)).toHaveCount(25);
  await page.getByRole('button', { name: 'Select' }).click();
  await expect(page.getByRole('checkbox', { name: 'All on this page' })).toBeVisible();

  // A click on a row marks that Dive (the row is not a link in selection mode).
  await diveRows(page).first().locator('.dive-title').click();
  await expect(selection(page).getByText('1 selected')).toBeVisible();

  // "All on this page" marks the whole page, and a second press takes them off again.
  await page.getByRole('checkbox', { name: 'All on this page' }).click({ force: true });
  await expect(selection(page).getByText('25 selected')).toBeVisible();
  await page.getByRole('checkbox', { name: 'All on this page' }).click({ force: true });
  await expect(selection(page).getByText('0 selected')).toBeVisible();
  await page.getByRole('checkbox', { name: 'All on this page' }).click({ force: true });
  await expect(selection(page).getByText('25 selected')).toBeVisible();

  // A page change clears the marked Dives; back on the first page nothing is marked.
  await page.getByRole('button', { name: 'Next page' }).click();
  await expect(page).toHaveURL(/page=2/);
  await expect(diveRows(page)).toHaveCount(5);
  await expect(selection(page).getByText('0 selected')).toBeVisible();
  await page.getByRole('button', { name: 'Previous page' }).click();
  await expect(selection(page).getByText('0 selected')).toBeVisible();
  await expect(page.getByRole('checkbox', { checked: true })).toHaveCount(0);
});

test('deletes several Dives with one SSI question and one Undo brings them all back', { tag: ['@dives'] }, async ({ page, request }) => {
  const marker = uniqueWord();
  const first = await deletableDive(request);
  const second = await assessedDive(request);
  used = [first, second];
  await setNotes(request, first, `${marker} first`);
  await setNotes(request, second, `${marker} second`);
  await sendToSsi(request, first);
  await sendToSsi(request, second);

  await page.goto(`/#/?q=${marker}`);
  await expect(diveRows(page)).toHaveCount(2);
  await page.getByRole('button', { name: 'Select' }).click();
  await page.getByRole('checkbox', { name: 'All on this page' }).click({ force: true });
  await expect(selection(page).getByText('2 selected')).toBeVisible();

  await selection(page).getByRole('button', { name: 'Delete' }).click();
  const dialog = page.getByRole('dialog', { name: 'Delete 2 dives?' });
  // The one shared question: both Dives are also at SSI, and one answer covers them.
  await expect(dialog.getByText('2 of them are also at SSI.')).toBeVisible();
  await expect(dialog.getByRole('button', { name: 'Delete here and in SSI' })).toBeVisible();
  await expect(dialog.getByRole('button', { name: 'Delete only here' })).toBeVisible();
  await dialog.getByRole('button', { name: 'Delete here and in SSI' }).click();

  // The result says what happened, including to the copies at SSI.
  const result = page.getByRole('dialog', { name: '2 dives deleted.' });
  await expect(result).toBeVisible();
  await expect(result.getByText('2 copies deleted at SSI.')).toBeVisible();
  await result.getByRole('button', { name: 'Close', exact: true }).click();

  // The logbook's notice repeats the outcome and offers one "Undo" for all of them.
  await expect(page.locator('#main').getByText('2 dives deleted.')).toBeVisible();
  await expect(page.locator('#main').getByText('2 copies deleted at SSI.')).toBeVisible();
  await expect(row(page, first)).toHaveCount(0);
  await expect(row(page, second)).toHaveCount(0);

  await page.getByRole('button', { name: 'Undo' }).click();
  await expect(row(page, first)).toBeVisible();
  await expect(row(page, second)).toBeVisible();
  await expect(page.locator('#main').getByText('2 dives deleted.')).toHaveCount(0);
});

test('a Dive changed meanwhile fails alone, stays marked, and the others are deleted and undone', { tag: ['@dives'] }, async ({ page, request }) => {
  const marker = uniqueWord();
  const first = await deletableDive(request);
  const second = await assessedDive(request);
  used = [first, second];
  await setNotes(request, first, `${marker} first`);
  await setNotes(request, second, `${marker} second`);
  await sendToSsi(request, first);
  await sendToSsi(request, second);
  const staleNumber = await diveNumber(request, second);

  await page.goto(`/#/?q=${marker}`);
  await expect(diveRows(page)).toHaveCount(2);
  await page.getByRole('button', { name: 'Select' }).click();
  await page.getByRole('checkbox', { name: 'All on this page' }).click({ force: true });
  await selection(page).getByRole('button', { name: 'Delete' }).click();
  const dialog = page.getByRole('dialog', { name: 'Delete 2 dives?' });
  await expect(dialog.getByText('2 of them are also at SSI.')).toBeVisible();

  // Somebody changes one of them after the dialog read its version: the delete of that Dive is refused as stale.
  await editElsewhere(request, second, `${marker} changed`);
  await dialog.getByRole('button', { name: 'Delete here and in SSI' }).click();

  const result = page.getByRole('dialog', { name: '1 of 2 dives deleted.' });
  await expect(result).toBeVisible();
  await expect(result.getByText('1 dive not deleted:')).toBeVisible();
  await expect(result.getByText(`Dive ${staleNumber}: This dive was changed meanwhile. Reload it and make your changes again.`)).toBeVisible();
  await result.getByRole('button', { name: 'Close', exact: true }).click();

  // The failed Dive stays marked with its reason said, the other is gone, and "Undo" still brings that one back.
  await expect(selection(page).getByText('1 selected')).toBeVisible();
  await expect(row(page, second).getByRole('checkbox')).toBeChecked();
  await expect(row(page, first)).toHaveCount(0);
  await page.getByRole('button', { name: 'Undo' }).click();
  await expect(row(page, first)).toBeVisible();
});
