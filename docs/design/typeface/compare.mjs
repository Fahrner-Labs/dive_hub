// Typeface comparison for the Android widths (FAH-746). Not product code.
// Poppins (the TTFs Android ships) vs IBM Plex Sans (variable, OFL) vs Roboto (the Android platform face).
// Run: node docs/design/typeface/compare.mjs <out-dir> <plex-woff2> <roboto-dir>
//   <plex-woff2>  ibm-plex-sans-latin-wght-normal.woff2 from @fontsource-variable/ibm-plex-sans
//   <roboto-dir>  a folder with Roboto-Regular.ttf, Roboto-Medium.ttf, Roboto-Bold.ttf (Apache 2.0)
// Writes <out-dir>/type-<theme>-<width>.png, metrics.json and report.md. All data on the sheets is invented.
import { chromium } from '../../../apps/web/node_modules/playwright-core/index.mjs';
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const [out, plex, roboto] = process.argv.slice(2);
if (!out || !plex || !roboto) throw new Error('usage: compare.mjs <out-dir> <plex-woff2> <roboto-dir>');
mkdirSync(out, { recursive: true });
const here = dirname(fileURLToPath(import.meta.url));
const res = join(here, '../../../apps/android/app/src/main/res/font');
const uri = (f, mime) => `data:${mime};base64,${readFileSync(f).toString('base64')}`;
const ttf = (f) => uri(f, 'font/ttf');
const FACES = `
@font-face{font-family:PoppinsA;font-weight:400;src:url(${ttf(join(res, 'poppins_regular.ttf'))})}
@font-face{font-family:PoppinsA;font-weight:500;src:url(${ttf(join(res, 'poppins_medium.ttf'))})}
@font-face{font-family:PoppinsA;font-weight:600;src:url(${ttf(join(res, 'poppins_semibold.ttf'))})}
@font-face{font-family:PlexA;font-weight:100 700;src:url(${uri(plex, 'font/woff2')})}
@font-face{font-family:RobotoA;font-weight:400;src:url(${ttf(join(roboto, 'Roboto-Regular.ttf'))})}
@font-face{font-family:RobotoA;font-weight:500;src:url(${ttf(join(roboto, 'Roboto-Medium.ttf'))})}
@font-face{font-family:RobotoA;font-weight:600;src:url(${ttf(join(roboto, 'Roboto-Bold.ttf'))})}`;
// name, family, tnum on?, note
// 4th field: face used only for figures in tables and live readouts (option C: Poppins everywhere else, incl. the card and the rows)
const COLS = [
  ['A Poppins only (shipped TTF)', 'PoppinsA', false, 'no tnum: end-aligned only', null],
  ['C Poppins + Plex figures', 'PoppinsA', false, 'figures in Plex tnum', 'PlexA'],
  ['B Plex only', 'PlexA', true, 'tnum on', null],
  ['Roboto', 'RobotoA', true, 'tnum on', null],
];
const THEMES = {
  light: { bg: '#f2f4f6', card: '#fff', text: '#141a1f', muted: '#5d6b76', line: '#e3e8ec', warn: '#8a5300', warnbg: '#ffd98a', shadow: '0 1px 2px rgba(16,24,40,.06),0 8px 24px rgba(16,24,40,.07)' },
  dark: { bg: '#12171b', card: '#1b2229', text: '#eaeff2', muted: '#9aa8b3', line: '#2a333b', warn: '#f2b44a', warnbg: '#5e4207', shadow: '0 10px 28px rgba(0,0,0,.4)' },
};
const ROWS = [['Blue Hole, Dahab', '12 Dec · 11:05', '38.2', '52'], ['Canyon, Dahab', '11 Dec · 09:40', '27.4', '48'], ['Lighthouse Reef', '2 Dec · 11:00', '8.9', '112'], ['Ras Mohammed', '30 Nov · 14:15', '104.0', '9']];
const SCRUB = [['11:09', '37.9'], ['11:10', '38.2'], ['11:11', '38.1'], ['11:12', '11.1'], ['11:13', '1.1']];
const TAB = [['0:00', '0.0', '27', '200'], ['1:11', '11.1', '26', '188'], ['11:11', '38.2', '19', '141'], ['41:41', '14.1', '20', '112'], ['52:00', '0.0', '27', '96']];

function cell(theme, w, [name, fam, tn, note, figFam]) {
  const t = THEMES[theme];
  const F = (v) => figFam ? `<span style="font-family:${figFam},sans-serif;font-feature-settings:'tnum';font-variant-numeric:tabular-nums">${v}</span>` : v;
  const css = `font-family:${fam},sans-serif;${tn ? 'font-feature-settings:"tnum";font-variant-numeric:tabular-nums;' : ''}`;
  return `<section style="width:${w}px;background:${t.bg};color:${t.text};padding:12px;line-height:1.4;${css}box-sizing:border-box">
  <div style="font:500 11px sans-serif;color:${t.muted};margin-bottom:8px">${name} · ${note} · ${w} px · sample data, invented</div>
  <div style="background:${t.card};border-radius:20px;box-shadow:${t.shadow};padding:16px;margin-bottom:12px">
    <div style="font-weight:600;font-size:20px;line-height:28px">Blue Hole, Dahab</div>
    <div style="font-size:12px;color:${t.muted};margin-bottom:12px">12 Dec · 11:05</div>
    <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px 16px">
      ${[['Max depth', '38.2', 'm'], ['Bottom time', '52', 'min'], ['Gas used', '118', 'bar'], ['Deco status', '', '']].map(([l, v, u], i) => i < 3
        ? `<div><div style="font-size:12px;color:${t.muted}">${l}</div><div style="font-size:32px;font-weight:600;line-height:40px">${F(v)}<span style="font-size:14px;font-weight:400;color:${t.muted}"> ${u}</span></div></div>`
        : `<div><div style="font-size:12px;color:${t.muted}">${l}</div><div style="margin-top:6px;display:inline-block;background:${t.warnbg};color:${t.warn};border-radius:10px;padding:4px 10px;font-size:14px;font-weight:500">NDL 4 min</div></div>`).join('')}
    </div>
    <div style="margin-top:12px;font-size:14px;color:${t.muted}">Durchschnittstiefe 24,6 m · Wassertemperatur 27 °C · Dekompressionsstatus</div>
  </div>
  <div style="background:${t.card};border-radius:20px;box-shadow:${t.shadow};padding:4px 16px;margin-bottom:12px">
    ${ROWS.map(([a, b, d, m], i) => `<div style="display:flex;justify-content:space-between;align-items:center;padding:12px 0;${i ? `border-top:1px solid ${t.line}` : ''}">
      <div style="min-width:0"><div style="font-weight:500;font-size:16px">${a}</div><div style="font-size:12px;color:${t.muted}">${b}</div></div>
      <div style="text-align:right;flex:none;margin-left:12px"><div style="font-size:16px;font-weight:500">${F(d)} m</div><div style="font-size:12px;color:${t.muted}">${F(m)} min</div></div></div>`).join('')}
  </div>
  <div style="background:${t.card};border-radius:20px;box-shadow:${t.shadow};padding:12px 16px;margin-bottom:12px">
    <div style="font-weight:600;font-size:16px;margin-bottom:4px">Scrub readout (5 steps, end-aligned)</div>
    ${SCRUB.map(([a, b]) => `<div style="display:flex;justify-content:space-between;font-size:28px;font-weight:600;line-height:36px"><span style="font-size:12px;font-weight:400;color:${t.muted};align-self:center">Time / depth</span><span>${F(a)}</span><span style="min-width:4.6em;text-align:right">${F(b)}<span style="font-size:14px;font-weight:400"> m</span></span></div>`).join('')}
  </div>
  <div style="background:${t.card};border-radius:20px;box-shadow:${t.shadow};padding:12px 16px">
    <div style="font-weight:600;font-size:16px;margin-bottom:4px">Profile as a table</div>
    <table style="width:100%;border-collapse:collapse;font-size:14px"><thead><tr style="color:${t.muted};font-size:12px;font-weight:500">${['Time', 'Depth m', '°C', 'bar'].map((h, i) => `<th style="text-align:${i ? 'right' : 'left'};padding:6px 0;font-weight:500">${h}</th>`).join('')}</tr></thead>
    <tbody>${TAB.map((r) => `<tr style="border-top:1px solid ${t.line}">${r.map((v, i) => `<td style="text-align:${i ? 'right' : 'left'};padding:8px 0">${F(v)}</td>`).join('')}</tr>`).join('')}</tbody></table>
  </div></section>`;
}

const browser = await chromium.launch();
const metrics = {};
const heights = {};
for (const theme of ['dark', 'light']) for (const w of [320, 360, 412]) {
  const page = await browser.newPage({ viewport: { width: w * 4 + 36, height: 900 } });
  await page.setContent(`<style>${FACES}body{margin:0;display:flex;gap:12px;background:#777;align-items:flex-start}</style>${COLS.map((c) => cell(theme, w, c)).join('')}`);
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(300);
  heights[`${theme}-${w}`] = await page.evaluate(() => [...document.querySelectorAll('section')].map((e) => Math.round(e.getBoundingClientRect().height)));
  await page.screenshot({ path: join(out, `type-${theme}-${w}.png`), fullPage: true });
  await page.close();
}
// measurements
const page = await browser.newPage();
await page.setContent(`<style>${FACES}</style><body></body>`);
for (const [name, fam, , , figFam] of COLS) {
  if (figFam) continue; // option C reuses Poppins for text and Plex for figures: same numbers as A and B
  await page.evaluate(async (f) => { await document.fonts.load(`400 16px ${f}`); await document.fonts.load(`500 16px ${f}`); await document.fonts.load(`600 16px ${f}`); }, fam);
  metrics[name] = await page.evaluate((fam) => {
    const mk = (txt, w, feat, size = 16) => { const s = document.createElement('span'); s.style.cssText = `font:${w} ${size}px ${fam};white-space:nowrap;position:absolute;font-feature-settings:${feat}`; s.textContent = txt; document.body.append(s); const r = s.getBoundingClientRect().width; s.remove(); return +r.toFixed(2); };
    const spread = (w, feat) => { const ws = [...'0123456789'].map((d) => mk(d, w, feat)); return { min: Math.min(...ws), max: Math.max(...ws), tabular: Math.max(...ws) - Math.min(...ws) < 0.01 }; };
    // Scrub jitter: step a readout through depth 0.0..40.0 m in 0.1 steps and time 0:00..52:59 in 1 s steps; for each step measure how far
    // each digit that stays in the same place from the right edge moves (canvas measureText on suffixes). 0 = steady.
    const ctx = document.createElement('canvas').getContext('2d');
    const jitter = (font, strs) => {
      let max = 0, sum = 0, n = 0, widthMin = 1e9, widthMax = 0;
      const sufW = (str, i) => ctx.measureText(str.slice(i + 1)).width;
      for (let k = 1; k < strs.length; k++) {
        const a = strs[k - 1], b = strs[k]; ctx.font = font;
        widthMin = Math.min(widthMin, ctx.measureText(b).width); widthMax = Math.max(widthMax, ctx.measureText(b).width);
        const m = Math.min(a.length, b.length);
        for (let j = 1; j < m; j++) { // j-th character from the right; j = 0 is the last digit, which stays put when end-aligned
          const ca = a[a.length - 1 - j], cb = b[b.length - 1 - j];
          if (!/\d/.test(ca) || !/\d/.test(cb)) continue;
          const d = Math.abs(sufW(a, a.length - 1 - j) - sufW(b, b.length - 1 - j)); max = Math.max(max, d); sum += d; n++;
        }
      }
      return { maxShiftPx: +max.toFixed(2), meanShiftPx: +(sum / n).toFixed(2), widthRangePx: +(widthMax - widthMin).toFixed(2) };
    };
    const depths = Array.from({ length: 401 }, (_, i) => (i / 10).toFixed(1));
    const times = Array.from({ length: 53 * 60 }, (_, i) => `${Math.floor(i / 60)}:${String(i % 60).padStart(2, '0')}`);
    const scrub = { depth_28px_600: jitter(`600 28px ${fam}`, depths), time_28px_600: jitter(`600 28px ${fam}`, times), depth_16px_500: jitter(`500 16px ${fam}`, depths) };
    const strs = ['Durchschnittstiefe', 'Dekompressionsstatus', 'Wassertemperatur 27 °C', 'Lighthouse Reef Marsa Alam', '41:41 38.2 104.0 118 bar'];
    return {
      digits_default_400: spread(400, 'normal'), digits_tnum_400: spread(400, '"tnum"'), digits_tnum_600: spread(600, '"tnum"'),
      width_16px_400: Object.fromEntries(strs.map((s) => [s, mk(s, 400, 'normal')])),
      width_32px_600_depth: mk('38.2 m', 600, 'normal', 32),
      scrub_readout_jitter: scrub,
      tnum_changes_figure_widths: mk('1111', 400, '"tnum"') !== mk('1111', 400, 'normal') || mk('0000', 400, '"tnum"') !== mk('0000', 400, 'normal'),
    };
  }, fam);
}
await browser.close();
metrics.sheet_heights_px_A_C_B_roboto = heights;
writeFileSync(join(out, 'metrics.json'), JSON.stringify(metrics, null, 2));
console.log(JSON.stringify(metrics, null, 1));
