// Icon comparison for the Android kit (FAH-746). Not product code.
// For each mockup icon: the mockup's drawing (stroke 1.75 as drawn) | the Lucide icon at stroke 2 (the installed lucide-react, ADR 0018) | the Android
// drawable in use today (Material, filled). Writes <out>/icons.png and <out>/icons.json (with an equality verdict).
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

// mockup symbol -> [lucide name, android drawable or null]
const MAP = {
  home: ['house', null], book: ['book', 'ic_bottom_bar_logbook'], tools: ['wrench', 'ic_bottom_bar_tools'], gear: ['backpack', null],
  settings: ['settings', 'ic_bottom_bar_settings'], back: ['chevron-left', 'ic_arrow_back'], more: ['ellipsis-vertical', null],
  chev: ['chevron-right', 'ic_chevron_right'], depth: ['arrow-down-to-line', null], clock: ['clock', null], temp: ['thermometer', null],
  user: ['user', null], bell: ['bell', null], ruler: ['ruler', null], shield: ['shield-check', null], down: ['download', null],
  moon: ['moon', null], globe: ['globe', null], warn: ['triangle-alert', null], plus: ['plus', null], pin: ['map-pin', null],
  flag: ['flag', null], info: ['info', null], check: ['circle-check', null], octagon: ['octagon-alert', null], wave: ['waves-horizontal', null],
};
const EXTRA_ANDROID = { filter: ['funnel', 'ic_filter'], camera: ['camera', 'ic_camera'], image: ['image', 'ic_image'], torch: ['flashlight', 'ic_torch_on'] };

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
const norm = (s) => s.replace(/\s+/g, ' ').replace(/ ?\/>/g, '/>').replace(/ ?, ?/g, ' ');
function android(name) {
  const x = readFileSync(join(drawDir, `${name}.xml`), 'utf8');
  return [...x.matchAll(/pathData="([^"]*)"/g)].map(([, d]) => `<path d="${d}" fill="currentColor" stroke="none"/>`).join('');
}
const svg = (inner, stroke = true, sw = 2) => `<svg viewBox="0 0 24 24" width="48" height="48" ${stroke ? `fill="none" stroke="currentColor" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round"` : ''}>${inner}</svg>`;

const rows = [];
const html = [];
const add = (id, ml, an) => {
  const mo = mockSym(id), lu = lucide(ml), ad = an ? android(an) : null;
  const dMock = mo && [...mo.matchAll(/ d="([^"]*)"/g)].map((x) => x[1]).join('|'), dLu = lu && [...lu.matchAll(/ d="([^"]*)"/g)].map((x) => x[1]).join('|');
  const verdict = !lu ? 'lucide name not found' : !mo ? 'no mockup drawing (Android only)' : norm(mo) === norm(lu) ? 'exact (same drawing)' : 'same meaning, different drawing';
  rows.push({ mockup: mo ? id : null, lucide: ml, android: an, verdict, samePathData: !!(dMock && dMock === dLu) });
  html.push(`<tr><td>${id}</td><td>${mo ? svg(mo, true, 1.75) : '–'}</td><td>${lu ? svg(lu, true, 2) : '?'}<br><small>${ml}</small></td><td>${ad ? svg(ad, false) : '–'}<br><small>${an || 'none'}</small></td><td>${verdict}</td></tr>`);
};
for (const [id, [ml, an]] of Object.entries(MAP)) add(id, ml, an);
for (const [id, [ml, an]] of Object.entries(EXTRA_ANDROID)) add(id, ml, an);
writeFileSync(join(out, 'icons.json'), JSON.stringify(rows, null, 1));
const b = await chromium.launch();
for (const theme of ['light', 'dark']) {
  const p = await b.newPage({ viewport: { width: 760, height: 400 } });
  await p.setContent(`<style>body{margin:0;padding:16px;font:13px sans-serif;background:${theme === 'dark' ? '#12171b' : '#fff'};color:${theme === 'dark' ? '#eaeff2' : '#141a1f'}}table{border-collapse:collapse}td,th{border-bottom:1px solid #8884;padding:6px 14px;text-align:left;vertical-align:middle}small{opacity:.7}</style>
  <h3 style="margin:0 0 8px">Icons: mockup drawing (as drawn, stroke 1.75) | Lucide at stroke 2 (ADR 0018, owner decision 2026-12-19) | Android drawable today (Material, filled) — ${theme}</h3>
  <table><tr><th>mockup id</th><th>mockup</th><th>Lucide, stroke 2</th><th>Android today</th><th>verdict</th></tr>${html.join('')}</table>`);
  await p.screenshot({ path: join(out, `icons-${theme}.png`), fullPage: true });
  await p.close();
}
await b.close();
console.log(rows.map((r) => `${r.mockup ?? '-'}\t${r.lucide}\t${r.android ?? '-'}\t${r.verdict}`).join('\n'));
