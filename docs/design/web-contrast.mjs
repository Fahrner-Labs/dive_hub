// Contrast of the web's colour pairs (apps/web/src/design/tokens.css), both schemes. Text >= 4.5:1, non-text >= 3:1 (WCAG 2.2 AA).
// Run: node docs/design/web-contrast.mjs   -> writes docs/design/web-contrast.md, exits 1 when a pair fails.
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const css = readFileSync(join(here, '../../apps/web/src/design/tokens.css'), 'utf8');
const darkAt = css.indexOf('prefers-color-scheme: dark');
const palette = Object.fromEntries([...css.matchAll(/--palette-([\w-]+):\s*(#[0-9a-f]{6})/gi)].map((m) => [m[1], m[2]]));
const vars = (b) => Object.fromEntries([...b.matchAll(/--color-([\w-]+):\s*(#[0-9a-fA-F]{6}|var\(--palette-[\w-]+\))\s*;/g)]
  .map((m) => [m[1], m[2].replace(/var\(--palette-([\w-]+)\)/, (_, k) => palette[k])]));
const light = vars(css.slice(0, darkAt));
const dark = { ...light, ...vars(css.slice(darkAt)) };

const lin = (c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4);
const L = (h) => { const [r, g, b] = [1, 3, 5].map((i) => lin(parseInt(h.slice(i, i + 2), 16) / 255)); return 0.2126 * r + 0.7152 * g + 0.0722 * b; };
const ratio = (a, b) => { const [x, y] = [L(a), L(b)].sort((p, q) => q - p); return (x + 0.05) / (y + 0.05); };

// [foreground, background, kind, what]
const PAIRS = [
  ['text', 'surface', 'text', 'Body text on a panel'],
  ['text', 'bg', 'text', 'Body text on the page'],
  ['text', 'surface-sunken', 'text', 'Body text on a read-only field'],
  ['text', 'active', 'text', 'Navigation: the current page'],
  ['text-muted', 'surface', 'text', 'Secondary text on a panel'],
  ['text-muted', 'bg', 'text', 'Secondary text on the page'],
  ['text-muted', 'surface-sunken', 'text', 'Secondary text on a sunken field'],
  ['accent', 'surface', 'text', 'Link and quiet button on a panel'],
  ['accent', 'bg', 'text', 'Link on the page'],
  ['accent', 'accent-soft', 'text', 'Link on a tint'],
  ['on-primary', 'primary', 'text', 'Primary (ink) button label'],
  ['on-accent', 'accent', 'text', 'Text on a solid accent (selected chip)'],
  ['on-danger', 'danger', 'text', 'Danger button label'],
  ['danger', 'surface', 'text', 'Danger text on a panel (form error)'],
  ['danger', 'danger-soft', 'text', 'Danger notice title'],
  ['danger', 'danger-loud', 'text', 'Danger title in the loud element'],
  ['text', 'danger-soft', 'text', 'Body text in a danger notice'],
  ['text', 'danger-loud', 'text', 'Body text in the loud danger element'],
  ['success', 'surface', 'text', 'Success text on a panel'],
  ['success', 'success-soft', 'text', 'Success notice title'],
  ['text', 'success-soft', 'text', 'Body text in a success notice'],
  ['warning', 'surface', 'text', 'Warning text on a panel'],
  ['warning', 'warning-soft', 'text', 'Warning notice title'],
  ['warning', 'warning-loud', 'text', 'Warning title in the loud element'],
  ['text', 'warning-soft', 'text', 'Body text in a warning notice'],
  ['text', 'warning-loud', 'text', 'Body text in the loud warning element'],
  ['info', 'surface', 'text', 'Info text on a panel'],
  ['info', 'info-soft', 'text', 'Info notice title'],
  ['text', 'info-soft', 'text', 'Body text in an info notice'],
  ['disabled-fg', 'disabled-bg', 'text', 'Disabled button, field and label text on the disabled fill'],
  ['disabled-fg', 'surface', 'text', 'Disabled secondary and quiet button text on a panel'],
  ['disabled-fg', 'bg', 'text', 'Disabled secondary and quiet button text on the page'],
  ['border-strong', 'surface', 'non-text', 'Input and control boundary on a panel'],
  ['border-strong', 'bg', 'non-text', 'Control boundary on the page'],
  ['border-strong', 'accent-soft', 'non-text', 'Control boundary on a tint'],
  ['disabled-fg', 'surface', 'non-text', 'Disabled outline (secondary button, checkbox, switch) on a panel'],
  ['disabled-fg', 'bg', 'non-text', 'Disabled outline on the page'],
  ['focus', 'surface', 'non-text', 'Focus ring on a panel'],
  ['focus', 'bg', 'non-text', 'Focus ring on the page'],
  ['data', 'surface', 'non-text', 'Profile line on a panel'],
  ['ascent-1', 'surface', 'non-text', 'Ascent band 4-9 m/min'],
  ['ascent-2', 'surface', 'non-text', 'Ascent band 9-18 m/min'],
  ['ascent-3', 'surface', 'non-text', 'Ascent band above 18 m/min'],
];
let fail = 0;
const rows = [];
for (const [fg, bg, kind, what] of PAIRS) {
  const cells = [];
  for (const [name, t] of [['light', light], ['dark', dark]]) {
    if (!t[fg] || !t[bg]) throw new Error(`missing token ${fg} or ${bg} in ${name}`);
    const r = ratio(t[fg], t[bg]);
    const ok = r >= (kind === 'text' ? 4.5 : 3);
    if (!ok) fail++;
    cells.push(`${r.toFixed(2)} ${ok ? 'pass' : '**FAIL**'}`);
  }
  rows.push(`| ${what} | \`${fg}\` on \`${bg}\` | ${kind} (${kind === 'text' ? '4.5' : '3'}:1) | ${cells[0]} | ${cells[1]} |`);
}
const md = `---
title: Web colour contrast
summary: Contrast ratios of the web's colour token pairs, light and dark (generated by web-contrast.mjs).
status: draft
date: 2026-12-30
---

# Web colour contrast

Generated by \`node docs/design/web-contrast.mjs\` from \`apps/web/src/design/tokens.css\`. WCAG 2.2 AA: text at least 4.5:1,
non-text (icons, lines, boundaries) at least 3:1. Decorative hairlines (\`--color-border\`) are not listed: they carry no meaning.

| What | Pair | Needs | Light | Dark |
|---|---|---|---|---|
${rows.join('\n')}

${fail ? `**${fail} pair(s) fail.**` : 'All pairs pass.'}
`;
writeFileSync(join(here, 'web-contrast.md'), md);
console.log(md.split('\n').filter((l) => l.includes('FAIL')).join('\n') || 'all pass');
process.exit(fail ? 1 : 0);
