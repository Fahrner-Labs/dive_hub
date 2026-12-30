// Builds mockup.html from mockup.src.html (FAH-1059, web surfaces as tiles). Not product code.
// Inlines Poppins 400/500/600 as data: URIs so mockup.html opens by double click with no network.
// Run (from the repository root): node docs/design/FAH-1026/build.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const web = join(here, '../../../apps/web/node_modules');
const font = (w) => `@font-face{font-family:Poppins;font-weight:${w};src:url(data:font/woff2;base64,${readFileSync(join(web, `@fontsource/poppins/files/poppins-latin-${w}-normal.woff2`)).toString('base64')}) format('woff2')}`;
const html = readFileSync(join(here, 'mockup.src.html'), 'utf8').replace('/*FONTS*/', [400, 500, 600].map(font).join('\n'));
writeFileSync(join(here, 'mockup.html'), html);
console.log(`mockup.html: ${(html.length / 1024).toFixed(0)} KB`);
