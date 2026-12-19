// Builds mockup.html from mockup.src.html (FAH-751, kit sheet K0). Not product code.
// Inlines (1) the Lucide icons the sheet uses, read from the installed lucide-react (ISC), and (2) Poppins 400/500/600 as data: URIs,
// so mockup.html opens by double click with no network and no other file.
// Run (from the repository root): node docs/design/FAH-751/build.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, '../../..');
const web = join(root, 'apps/web/node_modules');
const NAMES = ['house', 'book', 'wrench', 'backpack', 'settings', 'chevron-left', 'chevron-right', 'chevron-down', 'ellipsis-vertical',
  'arrow-down-to-line', 'clock', 'thermometer', 'user', 'bell', 'ruler', 'shield-check', 'download', 'moon', 'globe', 'triangle-alert',
  'plus', 'map-pin', 'info', 'circle-check', 'octagon-alert', 'waves-horizontal', 'check', 'x', 'search', 'eye', 'eye-off', 'loader-circle',
  'pencil', 'funnel', 'circle-alert', 'refresh-cw', 'cloud-off', 'log-out', 'minus'];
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
  .replace('/*ICONS*/', `const ICONS=${JSON.stringify(icons)};`);
writeFileSync(join(here, 'mockup.html'), html);
console.log(`mockup.html: ${(html.length / 1024).toFixed(0)} KB, ${NAMES.length} icons`);
