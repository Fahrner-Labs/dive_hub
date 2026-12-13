// Renders docs/design/mockup.html to contact sheets (dark row first, then light; tiles left, sheet right).
// Run: node docs/design/render.mjs   (needs the Playwright Chromium; output in docs/design/out/)
import { chromium } from '../../apps/web/node_modules/playwright-core/index.mjs';
import { mkdirSync, writeFileSync } from 'node:fs';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const out = join(here, 'out');
mkdirSync(out, { recursive: true });
const sheets = [
  ['01-start', { screen: 'start' }],
  ['02-dive-a-profile-hero', { screen: 'dive', sig: 'profile' }],
  ['03-dive-b-summary-card', { screen: 'dive', sig: 'summary' }],
  ['04-logbook', { screen: 'logbook' }],
  ['05-settings', { screen: 'settings' }],
];
const mock = pathToFileURL(join(here, 'mockup.html')).href;
const browser = await chromium.launch();
for (const [name, p] of sheets) {
  const cell = (theme, surface) =>
    `<figure><figcaption>${theme} · ${surface === 'tiles' ? 'tiles with soft shadows' : 'framed sheet'}</figcaption>` +
    `<iframe src="${mock}?${new URLSearchParams({ ...p, theme, surface, bare: '1' })}" width="390" height="844"></iframe></figure>`;
  const html = `<style>body{margin:0;padding:20px;background:#777;font:14px sans-serif;display:grid;grid-template-columns:390px 390px;gap:24px 24px}
   figure{margin:0;color:#fff}figcaption{margin-bottom:6px}iframe{border:0;display:block;overflow:hidden}</style>
   ${cell('dark', 'tiles')}${cell('dark', 'sheet')}${cell('light', 'tiles')}${cell('light', 'sheet')}`;
  const page = await browser.newPage({ viewport: { width: 860, height: 1900 } });
  const f = join(out, `${name}.html`);
  writeFileSync(f, html);
  await page.goto(pathToFileURL(f).href);
  await page.waitForTimeout(600);
  await page.screenshot({ path: join(out, `${name}.png`), fullPage: true });
  await page.close();
}
await browser.close();
