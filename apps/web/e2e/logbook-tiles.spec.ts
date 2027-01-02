// The Logbook as tiles (FAH-1095, brief P1, P2, P7, P8, P10, 3b): the toolbar is flat on the page, each month is a tile under its
// own heading, the columns line up across tiles, the row switches layout on the tile's width, and the skeleton is the loaded
// geometry. The list is stubbed so two months are there whatever the seed holds; the q in the address picks the state.
import { expect, test, type Page } from '@playwright/test';
import { guardedRoute, setPreferences } from './support.ts';

test.beforeEach(async ({ request }) => {
  await setPreferences(request, { language: null, units: null });
});

type Row = Record<string, unknown>;
let release = () => {};

/** Four Dives in two months. `q=hold` waits for `release()`, `q=none` finds nothing, `q=boom` fails. */
async function stubLogbook(page: Page, template: Row) {
  const at = (month: number, day: number) => new Date(Date.UTC(2026, month, day, 9)).toISOString();
  const dives = [[5, 20], [5, 3], [4, 28], [4, 2]].map(([m, d], i) => ({
    ...template, id: `stub-dive-${i}`, number: 2000 - i, startsAt: at(m!, d!), waiting: [],
  }));
  const months = [
    { month: '2026-06', dives: 2, durationSeconds: 7200 },
    { month: '2026-05', dives: 2, durationSeconds: 7200 },
  ];
  const held = new Promise<void>((resolve) => { release = resolve; });
  await page.route('**/api/dives*', guardedRoute(async (route) => {
    const url = new URL(route.request().url());
    if (url.pathname !== '/api/dives') return route.fallback();
    const q = url.searchParams.get('q');
    if (q === 'hold') await held;
    if (q === 'boom') return route.fulfill({ status: 500, json: { error: 'boom' } });
    const list = q === 'none' ? [] : dives;
    await route.fulfill({
      json: {
        dives: list, months: q === 'none' ? [] : months, total: list.length,
        totals: { dives: 4, durationSeconds: 14400, deepestM: 30 },
        counts: { noRecording: 0, noSite: 0, withFindings: 0, notAtProvider: 0, changedSinceSent: 0 },
      },
    });
  }));
}

async function template(page: Page): Promise<Row> {
  return ((await (await page.request.get('/api/dives?limit=1')).json()) as { dives: Row[] }).dives[0]!;
}

const box = async (page: Page, selector: string, index = 0) => {
  const b = await page.locator(selector).nth(index).boundingBox();
  if (!b) throw new Error(`${selector} has no box`);
  return b;
};

test.describe('Logbook tiles @dives', () => {
  test.use({ viewport: { width: 1280, height: 900 } });

  test('each month is a tile with its heading above; the toolbar, range line and pager are on the page', async ({ page }) => {
    await stubLogbook(page, await template(page));
    await page.goto('/#/?q=ok');
    await expect(page.locator('.dive-tile')).toHaveCount(2);
    for (const i of [0, 1]) {
      const tile = page.locator('.dive-tile').nth(i);
      const style = await tile.evaluate((el) => ({ radius: getComputedStyle(el).borderTopLeftRadius, shadow: getComputedStyle(el).boxShadow }));
      expect(style.radius).toBe('20px');
      expect(style.shadow).not.toBe('none');
      const head = await box(page, '.month-head', i);
      const tileBox = await box(page, '.dive-tile', i);
      expect(head.y + head.height).toBeLessThanOrEqual(tileBox.y);
      expect(await page.locator('.dive-tile').nth(i).locator('.month-head').count()).toBe(0);
    }
    for (const outside of ['.logbook-toolbar', '.logbook-range']) {
      await expect(page.locator(outside).first()).toBeVisible();
      expect(await page.locator(outside).first().evaluate((el) => el.closest('.panel') === null), outside).toBe(true);
    }
    expect(await page.locator('.panel .panel').count()).toBe(0);
  });

  test('the columns line up across months', async ({ page }) => {
    await stubLogbook(page, await template(page));
    await page.goto('/#/?q=ok');
    await expect(page.locator('.dive-tile')).toHaveCount(2);
    const rows = page.locator('.dive-row');
    for (const cell of ['.dive-no', '.sketch', '.dive-figures > .num:nth-of-type(1)', '.dive-figures > .num:nth-of-type(2)']) {
      const first = await rows.nth(0).locator(cell).first().boundingBox();
      const third = await rows.nth(2).locator(cell).first().boundingBox();
      expect(first, cell).not.toBeNull();
      expect(Math.round(third!.x), cell).toBe(Math.round(first!.x));
    }
  });

  // The row switches on the tile's inner width: six columns, three below 48 rem, the sketch on its own line below 26 rem.
  for (const [width, columns, sketch] of [[1280, 6, [9, 3]], [820, 3, [6.5, 2.5]], [390, 2, [9, 2.25]]] as const) {
    test(`at ${width} a row has ${columns} columns and a ${sketch[0]} × ${sketch[1]} rem sketch`, async ({ page }) => {
      await page.setViewportSize({ width, height: 900 });
      await stubLogbook(page, await template(page));
      await page.goto('/#/?q=ok');
      await expect(page.locator('.dive-tile')).toHaveCount(2);
      const row = page.locator('.dive-row').first();
      const tracks = await row.evaluate((el) => getComputedStyle(el.closest('.dive-grid')!).gridTemplateColumns.split(' ').length);
      expect(tracks).toBe(columns);
      const s = await box(page, '.dive-row .sketch');
      expect([s.width / 16, s.height / 16]).toEqual([...sketch]);
    });
  }

  for (const width of [820, 390]) {
    test(`at ${width} the circles of a row's buddies don't make it taller`, async ({ page }) => {
      await page.setViewportSize({ width, height: 900 });
      const base = await template(page);
      await stubLogbook(page, { ...base, participants: [{ diverId: 'b1', name: 'Kit Buddy', role: 'buddy' }] });
      await page.goto('/#/?q=ok');
      await expect(page.locator('.dive-tile')).toHaveCount(2);
      const row = page.locator('.dive-row').first();
      const withCircles = (await row.boundingBox())!.height;
      await row.locator('.dive-buddies').evaluate((el) => { el.style.display = 'none'; });
      expect(withCircles).toBe((await row.boundingBox())!.height);
    });
  }

  for (const width of [390, 1280]) {
    test(`at ${width} a skeleton row is as high as a loaded row, and its sketch has the loaded box`, async ({ page }) => {
      await page.setViewportSize({ width, height: 900 });
      await stubLogbook(page, await template(page));
      await page.goto('/#/?q=hold');
      await expect(page.locator('.skeleton-bar').first()).toBeVisible();
      const bar = await box(page, '.skeleton .dive-row .sketch');
      const skeletonRow = await box(page, '.skeleton .dive-row');
      const skeletonTile = await box(page, '.skeleton .dive-tile');
      release();
      await expect(page.locator('.dive-tile')).toHaveCount(2);
      const sketch = await box(page, '.dive-row .sketch');
      const row = await box(page, '.dive-row');
      expect([bar.width, bar.height]).toEqual([sketch.width, sketch.height]);
      expect(skeletonRow.height).toBe(row.height);
      const tile = await box(page, '.dive-tile');
      expect([skeletonTile.x, skeletonTile.width]).toEqual([tile.x, tile.width]);
      // The columns have the loaded widths too: the sketch stands where it will stand (brief P8).
      expect(Math.abs(bar.x - sketch.x)).toBeLessThanOrEqual(2);
    });

    test(`at ${width} the heading and the controls keep their place in every state`, async ({ page }) => {
      await page.setViewportSize({ width, height: 900 });
      await stubLogbook(page, await template(page));
      const anchors = ['h1', '.logbook-search', '.logbook-select button', '.logbook-choice >> nth=-1', '.logbook-filters > .disclosure-head', '.logbook-more > .disclosure-head'];
      const measure = async () => {
        const found: Record<string, [number, number]> = {};
        for (const a of anchors) {
          const loc = page.locator(a).first();
          if (await loc.count() && await loc.isVisible()) {
            const b = (await loc.boundingBox())!;
            found[a] = [Math.round(b.y), Math.round(b.height)];
          }
        }
        return found;
      };
      await page.goto('/#/?q=ok');
      await expect(page.locator('.dive-tile')).toHaveCount(2);
      const loaded = await measure();
      expect(Object.keys(loaded)).toContain('.logbook-search');
      const states: [string, () => Promise<void>][] = [
        ['loading', async () => { await page.goto('/#/?q=hold'); await expect(page.locator('.skeleton-bar').first()).toBeVisible(); }],
        ['no match', async () => { await page.goto('/#/?q=none'); await expect(page.locator('.logbook-nothing')).toBeVisible(); }],
        ['error', async () => { await page.goto('/#/?q=boom'); await expect(page.getByRole('alert').first()).toBeVisible(); }],
      ];
      for (const [name, enter] of states) {
        await page.goto('about:blank'); // a fresh load: a changed address keeps the old rows until the new ones come
        await enter();
        const now = await measure();
        expect(now['h1'], name).toEqual(loaded['h1']);
        expect(now['.logbook-search'], name).toEqual(loaded['.logbook-search']);
        for (const a of anchors) if (loaded[a]) expect(now[a], `${name} ${a}`).toEqual(loaded[a]);
      }
    });
  }
  test('a search that matches nothing keeps Select (dimmed) and Filters, and offers Show all', async ({ page }) => {
    await stubLogbook(page, await template(page));
    await page.goto('/#/?q=none');
    await expect(page.locator('.logbook-nothing')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Select', exact: true })).toBeDisabled();
    await expect(page.locator('.logbook-filters > .disclosure-head button')).toBeVisible();
    await expect(page.locator('.logbook-nothing').getByRole('button', { name: 'Show all' })).toBeVisible();
  });

  test('the toolbar keeps its state when the logbook finishes loading', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await stubLogbook(page, await template(page));
    let open = () => {};
    const gate = new Promise<void>((resolve) => { open = resolve; });
    await page.route('**/api/dives*', async (route) => {
      const url = new URL(route.request().url());
      if (url.pathname === '/api/dives' && !url.searchParams.get('q')) await gate;
      await route.fallback();
    });
    await page.goto('/#/?q=ok');
    const fold = page.locator('.logbook-more > .disclosure-head button');
    await fold.click();
    await expect(fold).toHaveAttribute('aria-expanded', 'true');
    open();
    // The import button shows once the whole logbook is known: the list has gone from its loading branch to its loaded one.
    await expect(page.getByRole('button', { name: 'Import files' })).toBeVisible();
    await expect(page.locator('.dive-tile')).toHaveCount(2);
    await expect(fold).toHaveAttribute('aria-expanded', 'true');
  });
});
