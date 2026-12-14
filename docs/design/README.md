---
title: Design mockups
summary: Mockups for the Dive Hub design direction (FAH-657) - screens, devices, notices, contrast and touch-target reports.
status: draft
date: 2026-12-14
---

# Design mockups

Not product code. The owner approved the direction on these on 2026-12-14; status colours and notices are a proposal
(DESIGN.md, "Status colours and notices").

- `mockup.html`: one file. Toggles above the device: Device (phone 390, android 390, tablet 820, desktop 1280), Screen
  (start, dive, logbook, places, settings, limits, text, notices), Theme (dark, light), Surface (tiles; the framed sheet
  is kept only as the rejected option), Dive state (within limits, limit near, limit exceeded).
  URL form: `?screen=...&device=...&theme=dark|light&surface=tiles&state=ok|near|over&bare=1` (`bare` hides the toggles;
  `tall=1` lets the page grow; `blur=1` is the squint test).
- `node docs/design/bundle.mjs` writes `out/dive-hub-mockups.html`: the same file with Poppins inlined, openable by double click.
- `node docs/design/render.mjs` writes the contact sheets to `out/` (Playwright Chromium; dark first, then light).
- `node docs/design/contrast.mjs` writes [contrast.md](contrast.md) from the tokens; fails below 4.5:1 (text) or 3:1 (non-text).
- `node docs/design/touch.mjs` writes [touch-targets.md](touch-targets.md); fails below 44 px (web) or 48 dp (Android).
- [adr-draft-surface-model.md](adr-draft-surface-model.md): draft ADR text for the owner (tiles, one surface model).
- [adr-draft-limit-exceeded-danger.md](adr-draft-limit-exceeded-danger.md): draft amendment to ADR 0036 (an exceeded user-set limit is danger; findings unchanged).

Typeface in the mockups is today's Poppins, which is still open. Navigation: five destinations (Home, Logbook, Plan,
Places, Gear); Divers is a segment in Logbook; Settings and the account are in the avatar menu (phone) or the sidebar foot.
