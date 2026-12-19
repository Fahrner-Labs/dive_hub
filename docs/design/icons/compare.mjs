// Icon comparison for the Android kit (FAH-746, updated by K2 FAH-753). Not product code.
// For each row of docs/design/icons.md: the mockup's drawing (stroke 1.75 as drawn) | Lucide at stroke 2 (the
// approved drawing, ADR 0018) | the converted Android VectorDrawable (ic_*.xml) rendered from its XML in light and
// dark, with a pixel comparison of the Lucide drawing against the drawable. Writes <out>/icons.png and
// <out>/icons.json (one entry per row with its verdict).
// Run: node docs/design/icons/compare.mjs <out-dir>
import { chromium } from '../../../apps/web/node_modules/playwright-core/index.mjs';
import { readFileSync, writeFileSync, mkdirSync, existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const out = process.argv[2];
if (!out) throw new Error('usage: compare.mjs <out-dir>');
mkdirSync(out, { recursive: true });
const root = join(dirname(fileURLToPath(import.meta.url)), '../../..');
const mock = readFileSync(join(root, 'docs/design/mockup.html'), 'utf8');
const lucideDir = join(root, 'apps/web/node_modules/lucide-react/dist/esm/icons');
const drawDir = join(root, 'apps/android/app/src/main/res/drawable');

// mockup symbol / Android-only row -> [lucide name, android drawable or null]
const ROWS = [
  ['home', 'house', 'ic_house'], ['book', 'book', 'ic_book'], ['tools', 'wrench', 'ic_wrench'],
  ['gear', 'backpack', 'ic_backpack'], ['settings', 'settings', 'ic_settings'],
  ['back', 'chevron-left', 'ic_chevron_left'], ['more', 'ellipsis-vertical', 'ic_ellipsis_vertical'],
  ['chev', 'chevron-right', 'ic_chevron_right'], ['depth', 'arrow-down-to-line', 'ic_arrow_down_to_line'],
  ['clock', 'clock', 'ic_clock'], ['temp', 'thermometer', 'ic_thermometer'], ['user', 'user', 'ic_user'],
  ['bell', 'bell', 'ic_bell'], ['ruler', 'ruler', 'ic_ruler'], ['shield', 'shield-check', 'ic_shield_check'],
  ['down', 'download', 'ic_download'], ['moon', 'moon', 'ic_moon'], ['globe', 'globe', 'ic_globe'],
  ['warn', 'triangle-alert', 'ic_triangle_alert'], ['plus', 'plus', 'ic_plus'], ['pin', 'map-pin', 'ic_map_pin'],
  ['flag', 'flag', null], ['info', 'info', 'ic_info'], ['check', 'circle-check', 'ic_circle_check'],
  ['octagon', 'octagon-alert', 'ic_octagon_alert'], ['wave', 'waves-horizontal', 'ic_waves_horizontal'],
  ['filter', 'funnel', 'ic_funnel'], ['camera', 'camera', 'ic_camera'], ['image', 'image', 'ic_image'],
  ['torch on', 'flashlight', 'ic_flashlight'], ['torch off', 'flashlight-off', 'ic_flashlight_off'],
  ['edit', 'pencil', 'ic_pencil'], ['check (chip)', 'check', 'ic_check'], ['close', 'x', 'ic_x'],
  ['disclosure', 'chevron-down', 'ic_chevron_down'], ['sign out', 'log-out', 'ic_log_out'],
];

const attrs = (s) => [...s.matchAll(/(\w+):\s*"([^"]*)"/g)].filter(([, k]) => k !== 'key').map(([, k, v]) => `${k}="${v}"`).join(' ');
function lucide(name) {
  const f = join(lucideDir, `${name}.mjs`);
  if (!existsSync(f)) return null;
  const src = readFileSync(f, 'utf8');
  return [...src.matchAll(/\[\s*"(path|circle|rect|line|polyline|ellipse|polygon)",\s*\{([^}]*)\}/g)].map(([, t, a]) => `<${t} ${attrs(a)}/>`).join('');
}
function mockSym(name) {
  const m = mock.match(new RegExp(`<symbol id="i-${name}"[^>]*>(.*?)</symbol>`, 's'));
  return m ? m[1] : null;
}
function android(name) {
  const file = join(drawDir, `${name}.xml`);
  if (!existsSync(file)) return null;
  const x = readFileSync(file, 'utf8');
  const paths = [...x.matchAll(/<path\b([\s\S]*?)\/>/g)].map(([, body]) => {
    const attr = (n) => (body.match(new RegExp(`android:${n}="([^"]*)"`)) || [])[1];
    const fill = attr('fillColor');
    const stroke = attr('strokeColor');
    return `<path d="${attr('pathData')}" fill="${!fill || fill === '#00000000' ? 'none' : 'currentColor'}"` +
      ` stroke="${stroke ? 'currentColor' : 'none'}" stroke-width="${attr('strokeWidth')}"` +
      ` stroke-linecap="${attr('strokeLineCap')}" stroke-linejoin="${attr('strokeLineJoin')}"/>`;
  }).join('');
  return paths || null;
}
const svg = (inner, stroke = true, sw = 2) => `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="48" height="48" ${stroke ? `fill="none" stroke="currentColor" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round"` : ''}>${inner}</svg>`;

const browser = await chromium.launch();
const page = await (await browser.newContext({ viewport: { width: 1200, height: 800 } })).newPage();

async function comparePixels(lucideSvg, drawableSvg) {
  const diff = await page.evaluate(async ([a, b]) => {
    const load = async (svg) => {
      const img = new Image();
      img.src = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg);
      await img.decode();
      const c = document.createElement('canvas'); c.width = 96; c.height = 96;
      const ctx = c.getContext('2d'); ctx.drawImage(img, 0, 0);
      return ctx.getImageData(0, 0, 96, 96).data;
    };
    const A = await load(a), B = await load(b);
    let channels = 0, max = 0;
    for (let i = 0; i < A.length; i++) {
      const d = Math.abs(A[i] - B[i]);
      if (d) { channels++; max = Math.max(max, d); }
    }
    return { channels, max };
  }, [`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="96" height="96" fill="none" stroke="#000" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${lucideSvg}</svg>`, `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="96" height="96">${drawableSvg}</svg>`]);
  return diff;
}

const rows = [];
const html = [];
for (const [id, ml, an] of ROWS) {
  const mo = mockSym(id);
  const lu = lucide(ml);
  const ad = an ? android(an) : null;
  let verdict;
  let pixels = null;
  if (!lu) verdict = 'lucide name not found';
  else if (!an) verdict = 'n/a: brand mark kept';
  else if (!ad) verdict = 'missing drawable';
  else {
    pixels = await comparePixels(lu, ad);
    verdict = pixels.max <= 8 && pixels.channels <= 200 ? 'exact' : `different (pixel max ${pixels.max}, ${pixels.channels} channels)`;
  }
  rows.push({ mockup: mo ? id : null, row: id, lucide: ml, android: an, verdict, pixels });
  html.push(`<tr><td>${id}</td><td>${mo ? svg(mo, true, 1.75) : '–'}</td><td>${lu ? svg(lu, true, 2) : '?'}<br><small>${ml}</small></td>` +
    `<td>${ad ? svg(ad, false) : '–'}<br><small>${an || 'brand mark kept'}</small></td><td>${verdict}</td></tr>`);
}
writeFileSync(join(out, 'icons.json'), JSON.stringify(rows, null, 1));
for (const theme of ['light', 'dark']) {
  const p = await (await browser.newContext({ viewport: { width: 760, height: 400 } })).newPage();
  await p.setContent(`<style>body{margin:0;padding:16px;font:13px sans-serif;background:${theme === 'dark' ? '#12171b' : '#fff'};color:${theme === 'dark' ? '#eaeff2' : '#141a1f'}}table{border-collapse:collapse}td,th{border-bottom:1px solid #8884;padding:6px 14px;text-align:left;vertical-align:middle}small{opacity:.7}</style>
  <h3 style="margin:0 0 8px">Icons (K2): mockup drawing (as drawn, stroke 1.75) | Lucide at stroke 2 (the approved drawing) | converted VectorDrawable (res/drawable) — ${theme}</h3>
  <table><tr><th>row</th><th>mockup</th><th>Lucide, stroke 2</th><th>VectorDrawable</th><th>verdict</th></tr>${html.join('')}</table>`);
  await p.screenshot({ path: join(out, `icons-${theme}.png`), fullPage: true });
  await p.close();
}
await browser.close();
console.log(rows.map((r) => `${r.row}\t${r.lucide}\t${r.android ?? '-'}\t${r.verdict}`).join('\n'));
