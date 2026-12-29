// The CSS half of the web design gate (FAH-797): a `font-family` literal anywhere in apps/web/src outside
// design/tokens.css. `font-family: var(--font-…)` is allowed. The TSX half is in eslint.config.mjs.
import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

const TOKENS = 'apps/web/src/design/tokens.css';

/** The `font-family` declarations in CSS text whose value is not `var(--font-…)`, as `{ line, value }`. */
export function fontFamilyLiterals(css) {
  const found = [];
  css.split('\n').forEach((text, index) => {
    for (const match of text.matchAll(/(?<![\w-])font-family\s*:\s*([^;}]*)/gi)) {
      const value = match[1].trim();
      if (!/^var\(\s*--font-/.test(value)) found.push({ line: index + 1, value });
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
      .map(({ line, value }) => `${path}:${line}  font-family: ${value}; use var(--font-…) from design/tokens.css`));
}
