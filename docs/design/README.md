---
title: Design mockups
summary: Mockups for the Dive Hub design direction (FAH-657) - screens, devices, notices, contrast and touch-target reports.
status: draft
date: 2026-12-14
---

# Design mockups

Not product code. The owner approved the direction on these on 2026-12-14.
The owner confirmed status colours, notice levels and touch targets on 2026-12-14 (DESIGN.md, "Status colours and notices").

- `mockup.html`: one file. Toggles above the device: Device (phone 390, android 390, tablet 820, desktop 1280), Screen
  (start, dive, logbook, places, settings, limits, text, notices), Theme (dark, light), Surface (tiles; the framed sheet
  is kept only as the rejected option), Dive state (within limits, limit near, limit exceeded).
  URL form: `?screen=...&device=...&theme=dark|light&surface=tiles&state=ok|near|over&bare=1` (`bare` hides the toggles;
  `tall=1` lets the page grow; `blur=1` is the squint test).
- `node docs/design/bundle.mjs` writes `out/dive-hub-mockups.html`: the same file with Poppins inlined, openable by double click.
- `node docs/design/render.mjs` writes the contact sheets to `out/` (Playwright Chromium; dark first, then light).
- `node docs/design/contrast.mjs` writes [contrast.md](contrast.md) from the tokens; fails below 4.5:1 (text) or 3:1 (non-text).
- `node docs/design/touch.mjs` writes [touch-targets.md](touch-targets.md); fails below 44 px (web) or 48 dp (Android).
- The two ADRs these mockups led to: [ADR 0093](../decisions/0093-one-surface-model-tiles.md) and [ADR 0094](../decisions/0094-exceeded-limit-is-danger.md).

Typeface in the mockups is today's Poppins, which is still open. Navigation: five destinations (Home, Logbook, Plan,
Places, Gear); Divers is a segment in Logbook; Settings and the account are in the avatar menu (phone) or the sidebar foot.

## Android plan (FAH-746, draft)

- [ANDROID-PLAN.md](ANDROID-PLAN.md): decision log, open questions, foundation breakdown, approval scope.
- [screens.md](screens.md) (register), [components.md](components.md) and [states.md](states.md) (kit), [icons.md](icons.md) (mapping).
- [typeface/](typeface/README.md): render tests and the recommendation; `typeface/compare.mjs` and `icons/compare.mjs` write
  the comparison sheets (run instructions in their headers; sheets are attached to the issue, not committed).

## Kit sheet K0 (FAH-751)

[FAH-751/mockup.html](FAH-751/mockup.html) is the kit sheet: `node docs/design/FAH-751/build.mjs` inlines Poppins and the Lucide icons into it from
`mockup.src.html`; `node docs/design/FAH-751/render.mjs docs/design/FAH-751/mockup.html <out-dir>` writes the sheets and `report.md` (contrast,
touch targets, kit check). Sheets and report are attached to FAH-751, not committed. URL: `?screen=actions|fields|bars|feedback&theme=&lang=&variant=1.0x|2.0x&squint=1`.

## Frames F1: Logbook and Dive detail (FAH-764)

[FAH-764/mockup.html](FAH-764/mockup.html) draws A-11 to A-13e from the kit sheet: `PLEX_WOFF2=<ibm-plex-sans-latin-wght-normal.woff2> node docs/design/FAH-764/build.mjs`
inlines the fonts and icons from `mockup.src.html`; `node docs/design/FAH-764/render.mjs docs/design/FAH-764/mockup.html <out-dir>` writes the sheets and `report.md`.
URL: `?screen=logbook|filters|dive&state=<state>&theme=&lang=&variant=1.0x|2.0x&squint=1`. Sheets and report are attached to FAH-764, not committed.

## Frames F2 (FAH-765): Settings, account menu, Dive limits

[FAH-765/mockup.html](FAH-765/mockup.html): `node docs/design/FAH-765/build.mjs` builds it from `mockup.src.html`; `node docs/design/FAH-765/render.mjs docs/design/FAH-765/mockup.html <out-dir>`
writes sheets and `report.md` (attached to FAH-765, not committed). URL: `?screen=settings|menu|dialogs|limits&theme=&lang=&state=&variant=1.0x|2.0x&squint=1`.
`MOCK.screenStates` lists the states each screen draws (the render script reads it).

## Frames F6 (FAH-769): Instance form, sign-in, system screens, conflicts

[FAH-769/mockup.html](FAH-769/mockup.html): `node docs/design/FAH-769/build.mjs` builds it from `mockup.src.html`; `node docs/design/FAH-769/render.mjs docs/design/FAH-769/mockup.html <out-dir>`
writes sheets and `report.md` (attached to FAH-769, not committed). URL: `?screen=instance|signin|system|conflicts&theme=&lang=&state=&variant=1.0x|2.0x&squint=1`.

## Frames F5 (FAH-768): Tools

[FAH-768/mockup.html](FAH-768/mockup.html) draws A-16 to A-19: `node docs/design/FAH-768/build.mjs` builds it from `mockup.src.html`; `node docs/design/FAH-768/render.mjs docs/design/FAH-768/mockup.html <out-dir>`
writes sheets and `report.md` (attached to FAH-768, not committed). URL: `?screen=gas|plan|lead|loadings&theme=&lang=&state=&variant=1.0x|2.0x&squint=1`.

## Frames F8 (FAH-771): Places and Gear

[FAH-771/mockup.html](FAH-771/mockup.html): `node docs/design/FAH-771/build.mjs` builds it from `mockup.src.html`; `node docs/design/FAH-771/render.mjs docs/design/FAH-771/mockup.html <out-dir>`
writes sheets and `report.md` (attached to FAH-771, not committed). URL: `?screen=places|gear&theme=&lang=&state=&variant=1.0x|2.0x&squint=1`.
