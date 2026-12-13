---
title: Design mockups
summary: Throwaway mockups for the Dive Hub design direction (FAH-657) - signature move and surface model compared on one dive.
status: draft
date: 2026-12-14
---

# Design mockups

Not product code. `mockup.html` takes `?screen=start|dive|logbook|settings&theme=dark|light&surface=tiles|sheet&sig=profile|summary`;
`render.mjs` renders five contact sheets (dark row first, light second; tiles left, framed sheet right) to `out/`
(`node docs/design/render.mjs`, Playwright Chromium, phone width 390 px). Typeface is today's Poppins, which is
still open. The screenshots are attached to FAH-657.

- Signature move: sheet 02 (dive profile as hero) against 03 (four-figure summary card), same dive and data.
- Surface model: tiles with soft shadows against the framed sheet, on every sheet.
