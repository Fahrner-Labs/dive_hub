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
dark and light at 320, 360 and 412 dp; each shows all three faces side by side) and `metrics.json`, attached to the issue.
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

Height of the same screen content with one line height for all three faces (1.4, or the explicit height of a style; the app
sets line height per style in `Type.kt`, so a face does not change line boxes): at 360 dp **911 / 864 / 851 px**, at 412 dp
**892 / 864 / 851**, at 320 dp **911 / 883 / 870** (Poppins / Plex / Roboto), that is 3 to 7 % less in the narrower faces,
all of it from fewer wrapped lines (the German line, long names). An earlier run with each face's own default line height
showed 10 to 14 %; that was a line-box artefact and is **not** claimed. Wider figures in Plex are the price of tabular
digits; they do not cause a wrap on any sheet.

## Seen on the sheets

- **Poppins** is the friendliest and the most distinctive: geometric, round, generous. On data it is the weakest: ragged
  figure columns (above), the "1" so narrow that `11:11` looks like `1:11` stretched, and the card is the tallest.
- **IBM Plex Sans** reads as a logbook / instrument: tabular figures line up in the table without effort, German compounds are ~9 % narrower and the page 3 to 5 % shorter. It looks more technical and a little colder than the
  "calm, clear, modern, trustworthy" tone; the 32 px figures keep the "big number" step well.
- **Roboto** is the most compact and costs nothing in the APK, but it is the platform default and adds no identity; its 600
  stand-in is a Bold.

No contrast pair is new: the sheets use the mockup's tokens (already measured in [contrast.md](../contrast.md)), so no
new contrast check applies. Touch targets are not part of this comparison (no interactive element is drawn).

## Recommendation (for the owner to choose)

1. **Recommended: IBM Plex Sans** (variable, 400 / 500 / 600), because the signature of the product is figures: a four-figure
   card, a dive table and a scrubbed readout that must not jitter, which Poppins cannot do on Android (no `tnum`), and it
   saves ~9 % width on German compounds (3 to 5 % page height). Costs: a new ADR (owner), one variable font in the APK (OFL,
   licence list update, `minSdk` 26 supports variable fonts), the web switches too when it follows (one face on both),
   and the look is cooler than Poppins.
2. **Alternative: keep Poppins** with end-aligned figures only (today's rule). Zero migration, strongest brand
   continuity, but ragged table columns and the taller layout stay. Choose this if identity outweighs figure quality.
3. **Roboto** only if "no extra font, feels native" outranks identity. Not recommended: nothing distinctive.

Not decided here; listed as [Q8](../ANDROID-PLAN.md#open-questions-and-requests).

## Limits of this test

Chromium renders on Linux, not the phone: Android's text shaping, hinting and font-weight mapping for a variable font
differ a little. The widths above are rounded to whole pixels by the browser. The faces are compared at the same CSS px
as sp at 1.0 font scale; 2.0× font scale was not run here and is part of the device capture request. A final choice should
be confirmed with one dive page rendered on the test phone in both faces.
