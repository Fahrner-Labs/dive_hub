// Builds mockup.html from mockup.src.html (FAH-767, frames F4). Not product code.
// Inlines (1) the Lucide icons the sheet uses, read from the installed lucide-react (ISC), (2) Poppins 400/500/600 as data: URIs,
// and (3) every string the app has today for Dive edit, read from res/values and res/values-de, so the frames show the shipped text.
// Run (from the repository root): node docs/design/FAH-767/build.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, '../../..');
const web = join(root, 'apps/web/node_modules');
const NAMES = ['chevron-left', 'chevron-right', 'chevron-down', 'map-pin', 'info', 'circle-check', 'octagon-alert', 'triangle-alert', 'circle-alert', 'refresh-cw', 'cloud-off',
  'clock', 'calendar', 'user-plus', 'plus', 'minus', 'x', 'search', 'pencil', 'check'];
const icons = {};
for (const n of NAMES) {
  const src = readFileSync(join(web, 'lucide-react/dist/esm/icons', `${n}.mjs`), 'utf8');
  const m = src.match(/const __iconData = (\{[\s\S]*?\n\});/);
  const data = new Function(`return ${m[1]}`)();
  icons[n] = data.node.map(([tag, a]) => `<${tag} ${Object.entries(a).filter(([k]) => k !== 'key').map(([k, v]) => `${k}="${v}"`).join(' ')}/>`).join('');
}
const font = (w) => `@font-face{font-family:Poppins;font-weight:${w};src:url(data:font/woff2;base64,${readFileSync(join(web, `@fontsource/poppins/files/poppins-latin-${w}-normal.woff2`)).toString('base64')}) format('woff2')}`;
const res = join(root, 'apps/android/app/src/main/res');
const read = (dir) => {
  const out = {};
  for (const m of readFileSync(join(res, dir, 'strings.xml'), 'utf8').matchAll(/<string name="([^"]+)"[^>]*>([\s\S]*?)<\/string>/g)) {
    out[m[1]] = m[2].replace(/\\'/g, '’').replace(/\\"/g, '"').replace(/\\n/g, ' ').replace(/&amp;/g, '&').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/\\u([0-9a-f]{4})/gi, (_, h) => String.fromCharCode(parseInt(h, 16)));
  }
  return out;
};
const en = read('values'), de = read('values-de');
const KEY = /^(dive_|participant_role_|tools_suit_|tools_material_|loading$)/;
const app = {};
for (const k of Object.keys(en)) if (KEY.test(k)) app[k] = [en[k], de[k] ?? en[k]];
const html = readFileSync(join(here, 'mockup.src.html'), 'utf8')
  .replace('/*FONTS*/', [400, 500, 600].map(font).join('\n'))
  .replace('/*ICONS*/', `const ICONS=${JSON.stringify(icons)};`)
  .replace('/*APPSTR*/{}', JSON.stringify(app));
writeFileSync(join(here, 'mockup.html'), html);
console.log(`mockup.html: ${(html.length / 1024).toFixed(0)} KB, ${NAMES.length} icons, ${Object.keys(app).length} app strings`);
