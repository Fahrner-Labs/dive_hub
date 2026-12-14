// Renders docs/design/mockup.html to contact sheets in docs/design/out/ (dark first, then light; tiles only).
//  phone 390, tablet 820, desktop 1280, Android top bar 390; dive states (within / near / exceeded); notices; squint test.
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
const TALL = { phone: 1960, android: 1960, tablet: 1900, desktop: 1380 };
const browser = await chromium.launch();

async function sheet(name, cells, cols) {
  const [w] = SIZE[cells[0].device];
  const html = `<style>body{margin:0;padding:20px;background:#777;font:14px sans-serif;display:grid;grid-template-columns:repeat(${cols},${w}px);gap:24px;align-items:start}
   figure{margin:0;color:#fff}figcaption{margin-bottom:6px}iframe{border:0;display:block;overflow:hidden}</style>` +
    cells.map((c) => {
      const h = c.p.tall ? TALL[c.device] : SIZE[c.device][1];
      const label = [c.device, c.theme, c.label].filter(Boolean).join(' · ');
      return `<figure><figcaption>${label}</figcaption><iframe src="${mock}?${new URLSearchParams({ surface: 'tiles', ...c.p, device: c.device, theme: c.theme, bare: '1' })}" width="${w}" height="${h}"></iframe></figure>`;
    }).join('');
  const f = join(out, `${name}.html`);
  writeFileSync(f, html);
  const page = await browser.newPage({ viewport: { width: cols * w + (cols + 1) * 24, height: 1000 } });
  await page.goto(pathToFileURL(f).href);
  await page.waitForTimeout(500);
  await page.screenshot({ path: join(out, `${name}.png`), fullPage: true });
  await page.close();
  unlinkSync(f);
}
const c = (device, theme, p, label) => ({ device, theme, p, label });
const pair = (device, p, label) => [c(device, 'dark', p, label), c(device, 'light', p, label)];
let i = 1;
const n = () => String(i++).padStart(2, '0');

const SCREENS = [['start', {}], ['dive-near-limit', { screen: 'dive', state: 'near' }], ['logbook', {}], ['places', {}], ['settings', {}], ['limits', {}], ['text', {}], ['notices', { tall: '1' }]]
  .map(([name, p]) => [name, { screen: name.split('-')[0], ...p }]);
for (const [name, p] of SCREENS) await sheet(`${n()}-phone-${name}`, pair('phone', p), 2);
for (const [name, p] of SCREENS.filter(([nm]) => nm !== 'limits' && nm !== 'text')) await sheet(`${n()}-tablet-${name}`, pair('tablet', p), 2);
for (const [name, p] of SCREENS) await sheet(`${n()}-desktop-${name}`, pair('desktop', p), 1);
// the one loud element: within limits, near, exceeded (phone); dark row, then light row
await sheet(`${n()}-dive-states-phone`, ['ok', 'near', 'over'].map((s) => c('phone', 'dark', { screen: 'dive', state: s }, s)).concat(['ok', 'near', 'over'].map((s) => c('phone', 'light', { screen: 'dive', state: s }, s))), 3);
await sheet(`${n()}-dive-states-desktop`, ['near', 'over'].flatMap((s) => pair('desktop', { screen: 'dive', state: s }, s)), 1);
// squint test: the same screens blurred; the loud element must still be the first thing seen
await sheet(`${n()}-squint-dive-near-over`, ['near', 'over'].flatMap((s) => pair('phone', { screen: 'dive', state: s, blur: '1' }, `${s}, blurred`)), 2);
// web phone next to the Android top bar (48 dp targets)
for (const s of ['dive', 'limits']) await sheet(`${n()}-web-vs-android-${s}`, [c('phone', 'dark', { screen: s, state: 'near' }, 'web'), c('android', 'dark', { screen: s, state: 'near' }, 'android'), c('phone', 'light', { screen: s, state: 'near' }, 'web'), c('android', 'light', { screen: s, state: 'near' }, 'android')], 2);
await browser.close();
