// Builds one self-contained file (fonts inlined as data URIs) for opening by double click.
// Run: node docs/design/bundle.mjs  ->  docs/design/out/dive-hub-mockups.html
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
let html = readFileSync(join(here, 'mockup.html'), 'utf8');
html = html.replace(/url\((\.\.\/\.\.\/apps\/web\/node_modules\/@fontsource\/poppins\/files\/[^)]+)\)/g, (_, p) => {
  const b = readFileSync(join(here, p)).toString('base64');
  return `url(data:font/woff2;base64,${b})`;
});
mkdirSync(join(here, 'out'), { recursive: true });
writeFileSync(join(here, 'out', 'dive-hub-mockups.html'), html);
