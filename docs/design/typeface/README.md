---
title: Typeface comparison for Android
summary: Render tests for the open typeface decision - real tnum on the shipped Poppins, and one dive page plus one table in two narrower faces at 320, 360 and 412 dp, light and dark (FAH-746).
status: draft
date: 2026-12-19
---

# Typeface comparison (Android)

[DESIGN.md](../../../DESIGN.md) lists the typeface as **open** (Poppins today) and names two render tests that were not run.
This page runs them on the Android widths and recommends; **the app's font is not changed**, and the choice is the owner's
(a change of typeface also needs a new ADR, because [ADR 0014](../../decisions/0014-design-system-and-localization.md) names Poppins).

Material: [`compare.mjs`](compare.mjs) (Playwright Chromium, fonts embedded), sheets `type-<theme>-<width>.png` (6 sheets:
dark and light at 320, 360 and 412 dp; each shows four columns side by side: **A** Poppins only, **C** Poppins with a tabular face for figures in tables and the scrub readout, **B** Plex only, Roboto) and `metrics.json`, attached to the issue.
All figures on the sheets are **invented sample data** and say so on every sheet.

## Faces compared

| Face | Build | Licence | Why it is in |
|---|---|---|---|
| **Poppins** | the three TTFs the app ships (`res/font/poppins_{regular,medium,semibold}.ttf`) | OFL | today's face; the test is on the Android build, not the web woff2 |
| **IBM Plex Sans** | `@fontsource-variable/ibm-plex-sans` 5.3.0, variable weight | OFL | narrower, tabular figures, instrument-like; it was the project's first face ([ADR 0018](../../decisions/0018-icons-and-motion.md) mentions "IBM Plex's weight") |
| **Roboto** | Roboto Regular, Medium, **Bold** (Bold stands in for 600; Android has no Roboto 600) | Apache 2.0 | the platform face: no font in the APK, native feel. Taken from the Robolectric asset folder on this machine, not from a device |

Not tested: Inter, Source Sans, Noto Sans (not available offline here; any of them can be added to `compare.mjs`).

## Test 1: does the shipped Poppins have a real `tnum`?

**No** (*measured*). The GSUB feature list of all three shipped TTFs is `abvs, akhn, blwf, blws, half, haln, nukt, pres,
psts, rkrf, rphf, ss01 to ss04, vatu`; there is **no `tnum`, `pnum` or `lnum`**, and GPOS has no `kern` (only `abvm`, `blwm`).
Rendered: digit widths at 16 px are **5 to 11 px** (the "1" is 5 px, "0" is 11 px) with `tnum` on or off, so turning the
feature on changes nothing. Consequence on the sheets: in the profile table, `1:11` and `11:11` have different widths,
so time and depth columns are ragged unless every figure is end-aligned, and the 4-figure card cannot keep its digits
steady while a scrubbed value changes.
Plex and Roboto digits are **tabular by default** (10 px and 9 px for every digit); `tnum` is present and changes nothing
because the default is already tabular. (Roboto Bold, my stand-in for 600, is 9 to 10 px: not exactly tabular, a flaw of
the stand-in, not of Roboto's 600.)

## Test 2: one dive page and one table in a narrower face

Each sheet has the four-figure summary card (with a long German line: "Durchschnittstiefe … Dekompressionsstatus"), four
dive rows with end-aligned figures and a profile table. Measured at 16 px, 400 weight (Chromium):

| String | Poppins | IBM Plex Sans | Roboto |
|---|---|---|---|
| Durchschnittstiefe | 147 px | 134 (−9 %) | 134 (−9 %) |
| Dekompressionsstatus | 181 | 167 (−8 %) | 163 (−10 %) |
| Wassertemperatur 27 °C | 199 | 182 (−9 %) | 174 (−13 %) |
| Lighthouse Reef Marsa Alam | 222 | 206 (−7 %) | 203 (−9 %) |
| `41:41 38.2 104.0 118 bar` (figures) | 169 | 193 (+14 %) | 173 (+2 %) |
| `38.2 m` at 32 px / 600 | 107 | 103 | 99 |

Height of the same screen content (the sheets now include the scrub readout tile) with one line height for all faces (1.4, or the
explicit height of a style; the app sets line height per style in `Type.kt`, so a face does not change line boxes): at 360 dp
**A 1196 / C 1192 / B 1131 / Roboto 1113 px**, at 412 dp **1154 / 1150 / 1131 / 1113**, at 320 dp **1356 / 1347 / 1306 / 1155**.
The narrower faces save 2 to 5 % (Roboto up to 15 % at 320 dp), all of it from fewer wrapped lines (the German line, long names).
An earlier run with each face's own default line height showed 10 to 14 %; that was a line-box artefact and is **not** claimed.
Wider figures in Plex are the price of tabular digits; they do not cause a wrap on any sheet.

## Seen on the sheets

- **Poppins** is the friendliest and the most distinctive: geometric, round, generous. On data it is the weakest: ragged
  figure columns (above), the "1" so narrow that `11:11` looks like `1:11` stretched, and the card is the tallest.
- **IBM Plex Sans** reads as a logbook / instrument: tabular figures line up in the table without effort, German compounds are ~9 % narrower and the page 3 to 5 % shorter. It looks more technical and a little colder than the
  "calm, clear, modern, trustworthy" tone; the 32 px figures keep the "big number" step well.
- **Roboto** is the most compact and costs nothing in the APK, but it is the platform default and adds no identity; its 600
  stand-in is a Bold.

No contrast pair is new: the sheets use the mockup's tokens (already measured in [contrast.md](../contrast.md)), so no
new contrast check applies. Touch targets are not part of this comparison (no interactive element is drawn).

## Where tabular figures matter in this app

*Judged* from the code (`apps/android/.../ui/`) and the mockup; there is no live timer in the Android app today (searched).

**They matter** (several figures stacked in a column, or one figure that changes in place):

1. The **profile table** (`DiveDetailScreen.kt` `ProfileTable`): time, depth, temperature and pressure columns, 5 to hundreds of rows.
2. The **scrubbed crosshair readout** (`ScrubReadout`: time, depth, temperature, pressure of the sample under the finger, changing on every move).
3. **Dive-row columns** in the logbook (`LogbookDiveRow`: depth and duration end-aligned over many rows) and the wide-screen logbook table.
4. **Stacked fact lists** such as cylinder pressures and the tools' result lists (`Cylinders`, `LimitRow`, gas plan) when the eye compares lines.
5. The **four-figure card**, only when two dives or an old and a new value are compared (rule 10: old value struck through next to the new one).

**They matter little or not at all:** a single figure in running text or a label (dates such as "Thu 2 Apr 2026, 11:00", "9 dives",
notes), headings, version strings, a value typed into a field (end-aligned, not animated), a static figure that is not
compared with another.

## How far end-aligned Poppins gets for the scrubbed readout (measured)

Method: step the readout through depth 0.0 to 40.0 m in 0.1 steps (401 values) and time 0:00 to 52:59 in 1 s steps (3 180
values); right-align it; for every step measure how far each digit that keeps its place counted from the right edge moves
(canvas `measureText` on the text to the right of the digit; the last digit never moves when end-aligned). 0 px = steady.

| Readout | Poppins A / C-text | IBM Plex Sans (tnum) | Roboto |
|---|---|---|---|
| depth, 28 px / 600: largest digit shift per step | **8 px** (mean 2.7 px) | 0 | 0 |
| time m:ss, 28 px / 600: largest digit shift per step | **10 px** (mean 2.7 px) | 0 | 0 |
| depth, 16 px / 500: largest digit shift per step | **5 px** (mean 1.25 px) | 0 | 0 |
| total width range of the depth readout, 28 px | 35 px | 17 px | 16 px |

So end-alignment keeps the **right edge** and the unit still, but every digit to its left jumps by up to 8 to 10 px at 28 px
(about one third of a digit) each time the last digits change, because Poppins "1" is 5 px and "0" is 11 px at 16 px. Seen on
the sheets ("Scrub readout"): in A the middle digits shimmer; in C, B and Roboto they stay in their columns. A reserved
minimum width (as the sheet does with `min-width: 4.6em`) stops the neighbours moving but not this shimmer.
For the table the effect is smaller: with every column end-aligned and the same number of decimals, the decimal points line up;
only the tens and hundreds digits stack raggedly (`1:11` against `11:11` in A).

## Three options, on the same sheets

| | A: Poppins only | C: Poppins, tabular face only for figures in tables and live readouts | B: IBM Plex Sans only |
|---|---|---|---|
| Figures steady in table and scrub | no (measured above) | yes (Plex figures there) | yes |
| Look | the owner's preferred look everywhere | Poppins everywhere except the table cells and the readout, where the figures are Plex | one face, cooler |
| Faces in the app | 1 (3 TTFs) | **2** (Poppins 3 TTFs + Plex variable) | 1 (variable) |
| Cost | none | licence list gets IBM Plex Sans (OFL); one more font file (APK size, not measured); a rule for where each face applies; the web must mirror it later | new ADR (names Poppins); web follows |
| Downside seen on the sheets | ragged table digits, shimmering readout | the mix: Plex figures are squarer and a little colder than the Poppins labels beside them, and the unit ("m") stays Poppins next to a Plex number; the boundary between the two (card figures Poppins, table figures Plex) can look inconsistent | no Poppins character anywhere |
| ADR | none | none if Poppins stays the UI face (judged: a second face only for data needs no ADR; the owner confirms) | new ADR |
| Sheet column | A | C (the card and rows stay Poppins; the profile table and readout use Plex figures) | B |

## Recommendation (for the owner to choose; not decided)

The owner prefers the look of Poppins, and IBM Plex Sans is acceptable. Tabular figures **do** matter here, but in two places
only: the profile table and the scrubbed readout (measured shift of 8 to 10 px per step at 28 px). Everywhere else single
figures are fine in Poppins.

1. **Recommended: C, Poppins plus Plex figures in the profile table and the scrub readout only.** It keeps the look the owner
   prefers on every screen, fixes the two places where it is measurably wrong, and needs no ADR if Poppins stays the UI face.
   Costs: two faces, a clear rule for the exception (tables and live readouts only), the licence list, and the visible seam
   in those two places. Confirm the look of the seam on the test phone before building.
2. **If one face matters more than the seam: B, IBM Plex Sans only** (new ADR). Cleanest result, loses the Poppins look.
3. **If neither exception nor change is wanted: A.** Keep Poppins, accept ragged table digits and the shimmering readout.
   Roboto is not recommended: nothing distinctive.

Not decided here; the card asks it as [Q8](../ANDROID-PLAN.md#open-questions-and-requests).

## Limits of this test

Chromium renders on Linux, not the phone: Android's text shaping, hinting and font-weight mapping for a variable font
differ a little. The widths above are rounded to whole pixels by the browser. The faces are compared at the same CSS px
as sp at 1.0 font scale; 2.0× font scale was not run here and is part of the device capture request. A final choice should
be confirmed with one dive page rendered on the test phone in both faces.
