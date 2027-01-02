// The dive page's depth profile, style C (FAH-1098, FAH-1059 brief 3d): the line and flat fill in the data colour, a dashed
// reference line at the average depth with its label, a marker on the deepest point, and a big readout above the chart
// that scrubs with the pointer.
import { expect, test } from '@playwright/test';
import { guardedRoute, resetDive, setPreferences } from './support.ts';

let diveId: string;

test.beforeEach(async ({ request }) => {
  diveId = (await resetDive(request)).id;
});

const chart = (page: import('@playwright/test').Page) => page.getByRole('img', { name: 'Depth profile' });

for (const scheme of ['light', 'dark'] as const) {
  test(`the line and fill are the data colour, the reference line the muted text colour (${scheme})`, { tag: ['@dives'] }, async ({ page }) => {
    await page.emulateMedia({ colorScheme: scheme });
    await page.goto(`/#/dives/${diveId}`);
    await expect(chart(page).locator('canvas').first()).toBeVisible();
    const token = (name: string) => page.evaluate((n) => getComputedStyle(document.documentElement).getPropertyValue(n).trim(), name);
    const data = await token('--color-data');
    const muted = await token('--color-text-muted');
    await expect(chart(page)).toHaveAttribute('data-line', data);
    await expect(chart(page)).toHaveAttribute('data-fill', new RegExp(`^${data}[0-9a-f]{2}$`, 'i'));
    await expect(chart(page)).toHaveAttribute('data-reference', muted);
    // No depth-ramp colour in the chart.
    for (const ramp of ['--color-depth-shallow', '--color-depth-deep']) {
      const colour = await token(ramp);
      await expect(chart(page)).not.toHaveAttribute('data-fill', new RegExp(colour.slice(0, 7), 'i'));
    }
  });
}

test('the reference line is labelled with the average depth; a dive without one has no line', { tag: ['@dives'] }, async ({ page }) => {
  await page.goto(`/#/dives/${diveId}`);
  const average = (await page.locator('dl.facts').first().locator('div', { hasText: 'Avg depth' }).locator('dd').innerText()).trim();
  await expect(chart(page)).toHaveAttribute('data-reference-label', `Average ${average}`);
  await page.route(`**/api/dives/${diveId}`, guardedRoute(async (route) => {
    if (route.request().method() !== 'GET') return route.fallback();
    const body = await (await route.fetch()).json();
    return route.fulfill({ json: { ...body, values: { ...body.values, avgDepthM: null } } });
  }));
  await page.reload();
  await expect(chart(page).locator('canvas').first()).toBeVisible();
  await expect(chart(page)).not.toHaveAttribute('data-reference-label', /.+/);
});

test('the reference label is German in German', { tag: ['@dives'] }, async ({ page, request }) => {
  await setPreferences(request, { language: 'de', units: null });
  await page.goto(`/#/dives/${diveId}`);
  await expect(page.getByRole('img', { name: 'Tiefenprofil' })).toHaveAttribute('data-reference-label', /^Mittlere Tiefe \d+,\d m$/);
});

test('the readout shows the deepest point at rest and the pointer\'s moment on the plot, in a box that keeps its size', { tag: ['@dives'] }, async ({ page }) => {
  await page.setViewportSize({ width: 1280, height: 1100 });
  await page.goto(`/#/dives/${diveId}`);
  const readout = page.locator('.profile-readout');
  await expect(chart(page).locator('canvas').first()).toBeVisible();
  await expect(readout).toHaveText(/^18\.5 m at \d+ min/);
  const rest = await readout.boundingBox();
  const box = (await chart(page).locator('canvas').first().boundingBox())!;
  await page.mouse.move(box.x + box.width * 0.85, box.y + box.height / 2);
  await expect(readout).toHaveText(/^\d+(\.\d)? m at \d+ min · -?\d+(\.\d)?°C$/);
  await expect(readout).not.toHaveText(/^18\.5 m at/);
  const hover = await readout.boundingBox();
  expect(hover!.height).toBe(rest!.height);
  expect(hover!.y).toBe(rest!.y);
  await page.mouse.move(box.x + box.width / 2, box.y - 60);
  await expect(readout).toHaveText(/^18\.5 m at \d+ min/);
  // The chart's own legend is gone, and the readout isn't a live region.
  await expect(page.locator('.dive-profile-tile .u-legend')).toBeHidden();
  await expect(readout).not.toHaveAttribute('aria-live', /.+/);
});

// FAH-1063: the figure role of typeface option C. Plex for the profile table's cells and the readout, Poppins elsewhere.
test('the profile table cells and the readout use the figures face, the rest Poppins', { tag: ['@dives'] }, async ({ page }) => {
  await page.goto(`/#/dives/${diveId}`);
  await expect(chart(page).locator('canvas').first()).toBeVisible();
  const table = page.locator('details.extras').filter({ hasText: 'Profile as a table' });
  await table.locator('summary').click();
  const family = (selector: string) => page.locator(selector).first().evaluate((el) => getComputedStyle(el).fontFamily);
  const cell = (tag: 'td' | 'th') => table.locator(tag).first().evaluate((el) => getComputedStyle(el).fontFamily);
  expect(await cell('td')).toMatch(/^"?IBM Plex Sans"?,/);
  expect(await family('.profile-readout')).toMatch(/^"?IBM Plex Sans"?,/);
  expect(await cell('th')).toMatch(/^"?Poppins"?,/);
  expect(await family('main p')).toMatch(/^"?Poppins"?,/);
});
