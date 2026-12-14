---
title: Design mockups
summary: Throwaway mockups for the Dive Hub design direction (FAH-657) - signature move and surface model compared on one dive.
status: draft
date: 2026-12-14
---

# Design mockups

Not product code. `mockup.html` takes `?screen=start|dive|logbook|places|settings&theme=dark|light&surface=tiles|sheet&sig=profile|summary`;
`render.mjs` renders contact sheets to `out/`: phone 390 px (dark row first; tiles left, framed sheet right), tablet
820 px and desktop 1280 px (dark and light tiles, plus one framed-sheet desktop dive page)
(`node docs/design/render.mjs`, Playwright Chromium). Typeface is today's Poppins, which is
still open. The screenshots are attached to FAH-657.

- Signature move: `dive-leading-summary-card` (owner's lean) against `dive-alt-profile-hero`, same dive and data.
- Back arrow and Android top bar: `web-vs-android-*`; screens `limits` (settings sub-screen) and `text` (long text, tiles against framed sheet).
- Surface model: tiles with soft shadows against the framed sheet, on every sheet.

## Open it without cloning

`node docs/design/bundle.mjs` writes `out/dive-hub-mockups.html`: one self-contained file (Poppins inlined), opened by
double click. Four toggle rows above the phone switch screen, theme (dark/light), surface (tiles with shadow / framed
sheet) and, on the dive screen, the hero (profile / summary card). `mockup.html` is the same file with the font
linked from `apps/web/node_modules`; `?bare=1` hides the toggles (used by `render.mjs`).

## Navigation proposal (status: open)

Five destinations on every device: Home, Logbook, Plan, Places, Gear. Phone and Android: fixed bottom bar. Tablet: icon rail
(88 px). Desktop: fixed sidebar (240 px). Divers is a segment in Logbook, Dive sites and Dive centres a segment in Places,
Tools is Plan, Equipment is Gear; Settings and the account are in the avatar menu (phone) or the sidebar foot (wide).
The dive page uses the width: profile and summary card side by side on desktop.
