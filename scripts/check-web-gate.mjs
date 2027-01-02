// The CSS half of the web design gate (FAH-797): a `font-family` literal anywhere in apps/web/src outside
// design/tokens.css. `font-family: var(--font-…)` is allowed. The TSX half is in eslint.config.mjs.
import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

const TOKENS = 'apps/web/src/design/tokens.css';

/** The `font-family` and `font` shorthand declarations in CSS text that name a family other than `var(--font-…)`, as `{ line, value, property }`. `font: inherit` (a CSS-wide keyword) is fine. */
export function fontFamilyLiterals(css) {
  const found = [];
  css.split('\n').forEach((text, index) => {
    for (const match of text.matchAll(/(?<![\w-])(font-family|font)\s*:\s*([^;}]*)/gi)) {
      const value = match[2].trim();
      const shorthand = match[1].toLowerCase() === 'font';
      if (shorthand ? !/var\(\s*--font-/.test(value) && !/^(inherit|initial|unset|revert)$/i.test(value) : !/^var\(\s*--font-/.test(value)) found.push({ line: index + 1, value, property: match[1].toLowerCase() });
    }
  });
  return found;
}

const cssFiles = (dir) => readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
  const path = join(dir, entry.name);
  if (entry.isDirectory()) return cssFiles(path);
  return entry.name.endsWith('.css') ? [path] : [];
});

/** The problems of every CSS file under apps/web/src (or the given paths), as text lines; empty when none. */
export function webCssProblems(cwd = process.cwd(), paths = cssFiles(join(cwd, 'apps/web/src')).map((path) => path.slice(cwd.length + 1))) {
  return paths.filter((path) => path.replace(/\\/g, '/') !== TOKENS)
    .flatMap((path) => fontFamilyLiterals(readFileSync(join(cwd, path), 'utf8'))
      .map(({ line, value, property }) => `${path}:${line}  ${property}: ${value}; use var(--font-…) from design/tokens.css`));
}
