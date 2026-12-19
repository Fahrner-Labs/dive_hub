// Builds mockup.html from mockup.src.html (FAH-764, frames F1). Not product code.
// Inlines (1) the Lucide icons the sheet uses, read from the installed lucide-react (ISC), (2) Poppins 400/500/600 as data: URIs and (3) IBM Plex Sans
// (figures only, option C) from PLEX_WOFF2 = ibm-plex-sans-latin-wght-normal.woff2 of @fontsource-variable/ibm-plex-sans (OFL; not a dependency of the repository),
// so mockup.html opens by double click with no network and no other file.
// Run (from the repository root): node docs/design/FAH-764/build.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, '../../..');
const web = join(root, 'apps/web/node_modules');
const NAMES = ['chevron-left', 'funnel', 'check', 'cloud-off', 'refresh-cw', 'triangle-alert', 'info', 'octagon-alert', 'circle-check', 'book', 'wrench', 'settings',
  'chevron-right', 'chevron-up', 'chevron-down', 'pencil', 'ellipsis-vertical', 'table', 'cpu', 'map-pin', 'waves-horizontal'];
const icons = {};
for (const n of NAMES) {
  const src = readFileSync(join(web, 'lucide-react/dist/esm/icons', `${n}.mjs`), 'utf8');
  const m = src.match(/const __iconData = (\{[\s\S]*?\n\});/);
  const data = new Function(`return ${m[1]}`)();
  icons[n] = data.node.map(([tag, a]) => `<${tag} ${Object.entries(a).filter(([k]) => k !== 'key').map(([k, v]) => `${k}="${v}"`).join(' ')}/>`).join('');
}
const font = (w) => `@font-face{font-family:Poppins;font-weight:${w};src:url(data:font/woff2;base64,${readFileSync(join(web, `@fontsource/poppins/files/poppins-latin-${w}-normal.woff2`)).toString('base64')}) format('woff2')}`;
const html = readFileSync(join(here, 'mockup.src.html'), 'utf8')
  .replace('/*FONTS*/', [400, 500, 600].map(font).join('\n'))
  .replace('/*PLEX*/', readFileSync(process.env.PLEX_WOFF2 ?? (() => { throw new Error('set PLEX_WOFF2'); })()).toString('base64'))
  .replace('/*ICONS*/', `const ICONS=${JSON.stringify(icons)};`);
writeFileSync(join(here, 'mockup.html'), html);
console.log(`mockup.html: ${(html.length / 1024).toFixed(0)} KB, ${NAMES.length} icons`);
