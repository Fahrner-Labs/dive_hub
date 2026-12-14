---
title: "ADR 0093: One surface model - tiles with a soft shadow"
summary: One background per screen, content in tiles with a large radius and a soft shadow, on web and Android; the framed sheet is rejected; long text is one tile at reading width. Partly supersedes ADR 0064 and 0019 (surfaces).
status: accepted
date: 2026-12-14
---

# ADR 0093: One surface model - tiles with a soft shadow

## Status
Accepted – 2026-12-14 (owner), by merging the pull request of [FAH-657](/FAH/issues/FAH-657). Partly supersedes
[ADR 0064](0064-ui-overhaul.md) (the framed sheet and its hairline sections) and [ADR 0019](0019-tonal-surfaces.md)
(tonal surfaces, "no shadows"). The rest of both ADRs stands until a later decision replaces it. The design contract is
[DESIGN.md](../../DESIGN.md); the mockups are in [docs/design](../design/README.md).

## Context
ADR 0064 and ADR 0019 set one white sheet on a tinted frame, sections divided by hairlines, no shadows. The Android audit
found two opposing surface models in the product a problem. The owner compared tiles with soft shadows against the
framed sheet in mockups (phone, tablet, desktop, light and dark, plus one long-text page) and rejected the framed sheet on
2026-12-14. On the long-text page the two showed almost no difference on a phone.

## Decision
- **One surface model for web and Android:** one background per screen, content in tiles with a large radius and a soft
  shadow. In dark, the shadow is a faint top highlight plus a deeper drop shadow.
- **No framed sheet, no secondary surface model.** Long text is one tile at reading width (about 680 px).
- Borders and pills only on things you tap.
- Light and dark are equal and follow the system.

## Consequences
- The sheet-and-hairline rules of ADR 0064 and the "no shadows" rule of ADR 0019 (and of the design system page) no
  longer hold; DESIGN.md records the new state.
- Android Settings, Tools and gas screens align to tiles; the web logbook, dive and settings screens move to tiles.
- Elevation tokens return (one soft shadow level); the framed-sheet shell in `apps/web/src/ui/ui.css` goes with the web
  redesign.
- Other design decisions of the same round (navigation, palette, status colours, touch targets) are recorded in
  DESIGN.md, not in ADRs, until one of them is hard to reverse or surprising.

## Considered options
- **Framed sheet everywhere (today):** rejected by the owner.
- **Tiles for most screens, framed sheet for long text:** rejected; the mockup showed almost no gain and two models are
  a problem.
