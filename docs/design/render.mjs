// Renders docs/design/mockup.html to contact sheets in docs/design/out/.
//  phone:   dark row, then light row; tiles left, framed sheet right (390 px).
//  tablet:  dark tiles left, light tiles right (820 px).
//  desktop: dark tiles over light tiles (1280 px), plus framed-sheet comparisons (dive page, long text); web phone vs Android top bar.
// Run: node docs/design/render.mjs   (needs the Playwright Chromium)
import { chromium } from '../../apps/web/node_modules/playwright-core/index.mjs';
import { mkdirSync, writeFileSync, readdirSync, unlinkSync } from 'node:fs';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const out = join(here, 'out');
mkdirSync(out, { recursive: true });
for (const f of readdirSync(out)) if (/\.(png|html)$/.test(f) && f !== 'dive-hub-mockups.html') unlinkSync(join(out, f));
const mock = pathToFileURL(join(here, 'mockup.html')).href;
const SIZE = { phone: [390, 844], android: [390, 844], tablet: [820, 1100], desktop: [1280, 800] };
const SCREENS = [
  ['start', {}], ['dive-leading-summary-card', { screen: 'dive', sig: 'summary' }], ['dive-alt-profile-hero', { screen: 'dive', sig: 'profile' }],
  ['logbook', {}], ['places', {}], ['settings', {}], ['limits', {}], ['text', {}],
].map(([name, p]) => [name, { screen: name.split('-')[0], ...p }]);
const browser = await chromium.launch();
async function sheet(name, cells, cols, width) {
  const [w, h] = SIZE[cells[0].device];
  const html = `<style>body{margin:0;padding:20px;background:#777;font:14px sans-serif;display:grid;grid-template-columns:repeat(${cols},${w}px);gap:24px}
   figure{margin:0;color:#fff}figcaption{margin-bottom:6px}iframe{border:0;display:block;overflow:hidden}</style>` +
    cells.map((c) => `<figure><figcaption>${c.device} · ${c.theme} · ${c.surface === 'tiles' ? 'tiles with soft shadows' : 'framed sheet'}</figcaption>` +
      `<iframe src="${mock}?${new URLSearchParams({ ...c.p, device: c.device, theme: c.theme, surface: c.surface, bare: '1' })}" width="${w}" height="${h}"></iframe></figure>`).join('');
  const f = join(out, `${name}.html`);
  writeFileSync(f, html);
  const page = await browser.newPage({ viewport: { width, height: 1000 } });
  await page.goto(pathToFileURL(f).href);
  await page.waitForTimeout(500);
  await page.screenshot({ path: join(out, `${name}.png`), fullPage: true });
  await page.close();
  unlinkSync(f);
}
const cell = (device, theme, surface, p) => ({ device, theme, surface, p });
let i = 1;
const n = () => String(i++).padStart(2, '0');
for (const [name, p] of SCREENS) {
  await sheet(`${n()}-phone-${name}`, [cell('phone', 'dark', 'tiles', p), cell('phone', 'dark', 'sheet', p), cell('phone', 'light', 'tiles', p), cell('phone', 'light', 'sheet', p)], 2, 860);
}
for (const [name, p] of SCREENS.slice(0, 6)) {
  await sheet(`${n()}-tablet-${name}`, [cell('tablet', 'dark', 'tiles', p), cell('tablet', 'light', 'tiles', p)], 2, 1720);
}
for (const [name, p] of SCREENS) {
  await sheet(`${n()}-desktop-${name}`, [cell('desktop', 'dark', 'tiles', p), cell('desktop', 'light', 'tiles', p)], 1, 1320);
}
for (const s of ['dive', 'text']) {
  await sheet(`${n()}-desktop-${s}-framed-sheet`, [cell('desktop', 'dark', 'sheet', { screen: s }), cell('desktop', 'light', 'sheet', { screen: s })], 1, 1320);
}
// web phone next to the Android-style top bar, tiles
for (const s of ['dive', 'limits']) {
  await sheet(`${n()}-web-vs-android-${s}`, [cell('phone', 'dark', 'tiles', { screen: s }), cell('android', 'dark', 'tiles', { screen: s }), cell('phone', 'light', 'tiles', { screen: s }), cell('android', 'light', 'tiles', { screen: s })], 2, 860);
}
await browser.close();
