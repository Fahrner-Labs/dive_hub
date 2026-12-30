// The web's colour tokens and the Android palettes carry the same approved kit values (FAH-1061).
// Reads tokens.css and Theme.kt; a shared token that differs fails here.
import { spawnSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';

const root = new URL('../../../', import.meta.url);
const css = readFileSync(new URL('apps/web/src/design/tokens.css', root), 'utf8');
const kt = readFileSync(new URL('apps/android/app/src/main/kotlin/dev/divehub/android/ui/Theme.kt', root), 'utf8');

// [web token, Android field]
const PAIRS: Array<[string, string]> = [
  ['bg', 'background'], ['surface', 'card'], ['surface-sunken', 'sunken'], ['text', 'text'], ['text-muted', 'muted'],
  ['border', 'line'], ['border-strong', 'borderStrong'], ['primary', 'text'], ['on-primary', 'onInk'],
  ['accent', 'accent'], ['on-accent', 'onAccent'], ['accent-soft', 'accentSoft'],
  ['danger', 'danger'], ['on-danger', 'onDanger'], ['danger-soft', 'dangerBg'], ['danger-loud', 'dangerBgLoud'],
  ['success', 'good'], ['success-soft', 'goodBg'], ['warning', 'warn'], ['warning-soft', 'warnBg'], ['warning-loud', 'warnBgLoud'],
  ['info', 'info'], ['info-soft', 'infoBg'], ['data', 'data'], ['focus', 'focus'], ['brand-flag', 'brandFlag'],
  ['depth-shallow', 'depthShallow'], ['depth-deep', 'depthDeep'], ['ascent-1', 'ascent1'], ['ascent-2', 'ascent2'], ['ascent-3', 'ascent3'],
  ['disabled-bg', 'disabledBg'], ['disabled-fg', 'disabledFg'], ['press', 'press'], ['skeleton', 'skeleton'], ['scrim', 'scrim'],
];

type Rgba = string;
const norm = (r: number, g: number, b: number, a = 1): Rgba => [r, g, b, Math.round(a * 255)].map((n) => n.toString(16).padStart(2, '0')).join('');
function parseColour(v: string): Rgba {
  const hex = /^#([0-9a-f]{6})$/i.exec(v.trim());
  if (hex) return `${hex[1]!.toLowerCase()}ff`;
  const fn = /^rgb\(\s*(\d+)\s+(\d+)\s+(\d+)\s*(?:\/\s*([\d.]+))?\s*\)$/.exec(v.trim());
  if (fn) return norm(+fn[1]!, +fn[2]!, +fn[3]!, fn[4] === undefined ? 1 : +fn[4]);
  throw new Error(`unreadable colour ${v}`);
}
const decls = (block: string) => Object.fromEntries([...block.matchAll(/--color-([\w-]+):\s*([^;]+?);/g)].map((m) => [m[1]!, m[2]!]));
function web(scheme: 'light' | 'dark') {
  const dark = css.indexOf('prefers-color-scheme: dark');
  const light = decls(css.slice(0, dark));
  const all = scheme === 'light' ? light : { ...light, ...decls(css.slice(dark)) };
  const palette = Object.fromEntries([...css.matchAll(/--palette-([\w-]+):\s*(#[0-9a-f]{6})/gi)].map((m) => [m[1]!, m[2]!]));
  const resolve = (v: string) => v.replace(/var\(--palette-([\w-]+)\)/, (_, k: string) => palette[k]!);
  return Object.fromEntries(Object.entries(all).map(([k, v]) => [k, resolve(v)]));
}
function android(name: 'LightPalette' | 'DarkPalette') {
  const start = kt.indexOf(`val ${name} = DiveHubPalette(`);
  const body = kt.slice(start, kt.indexOf('tileShadow', start));
  return Object.fromEntries([...body.matchAll(/(\w+) = Color\(0x([0-9A-Fa-f]{8})\)/g)].map((m) => {
    const argb = m[2]!.toLowerCase();
    return [m[1]!, argb.slice(2) + argb.slice(0, 2)];
  }));
}

describe.each([['light', 'LightPalette'], ['dark', 'DarkPalette']] as const)('%s palette', (scheme, ktName) => {
  const w = web(scheme);
  const a = android(ktName);
  it.each(PAIRS)('--color-%s matches Android %s', (token, field) => {
    expect(w[token], `--color-${token} missing in tokens.css`).toBeDefined();
    expect(a[field], `${field} missing in Theme.kt`).toBeDefined();
    expect(parseColour(w[token]!)).toBe(a[field]);
  });
});

it('every web colour pair passes WCAG AA in both schemes (docs/design/web-contrast.mjs)', () => {
  const run = spawnSync(process.execPath, [new URL('docs/design/web-contrast.mjs', root).pathname], { encoding: 'utf8' });
  expect(run.stdout).toBe('all pass\n');
  expect(run.status).toBe(0);
});
