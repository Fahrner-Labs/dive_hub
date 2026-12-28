// Measures the top (px = dp) of each control below the picker slot in every state, against the loading state.
// Run: node docs/design/FAH-1026/measure.mjs docs/design/FAH-1026/mockup.html  (not product code)
import { chromium } from '../../../apps/web/node_modules/playwright-core/index.mjs';
import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
const url = pathToFileURL(resolve(process.argv[2])).href;
const b = await chromium.launch(); const p = await (await b.newContext({ viewport: { width: 412, height: 915 } })).newPage();
const rows = [];
for (const variant of ['held', 'wrap', 'held-2x']) for (const lang of ['en', 'de']) {
  const at = {};
  for (const state of ['loading', 'one', 'default', 'many', 'none', 'error']) {
    await p.goto(`${url}?${new URLSearchParams({ state, variant, lang, bare: '1' })}`);
    at[state] = await p.evaluate(() => Object.fromEntries(['guest', 'rates', 'water', 'alt'].map(k => [k, Math.round(document.querySelector(`[data-anchor=${k}]`).getBoundingClientRect().top)])));
  }
  for (const state of ['one', 'default', 'many', 'none', 'error'])
    rows.push(`| ${variant} | ${lang} | ${state} | ${Object.keys(at[state]).map(k => at[state][k] - at.loading[k]).join(' | ')} |`);
}
console.log('| variant | lang | loaded state | Add a guest | Descent/Ascent | Water | Altitude |\n|---|---|---|---|---|---|---|\n' + rows.join('\n'));
await b.close();
