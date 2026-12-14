---
title: "Draft ADR: one surface model, tiles with soft shadow"
summary: Draft text for the owner to adopt as a new ADR; supersedes the framed-sheet parts of ADR 0064 and 0019. Not an ADR until the owner adds it.
status: draft
date: 2026-12-14
---

# Draft ADR: one surface model, tiles with soft shadow

Draft by the Design Consultant for the owner (FAH-657). **Not an accepted decision**; ADRs are changed only by the owner.
Copy to `docs/decisions/NNNN-title.md` from `template.md` if adopted.

## Context

[ADR 0064](../decisions/0064-ui-overhaul.md) and [ADR 0019](../decisions/0019-tonal-surfaces.md) set one white sheet on a
tinted frame, sections divided by hairlines, no shadows. The Android audit found two opposing surface models a problem.
The owner compared tiles with soft shadows against the framed sheet in mockups (phone, tablet, desktop, light and dark,
plus one long-text page) and rejected the framed sheet on 2026-12-14.

## Decision

- One surface model for web and Android: one background per screen, content in tiles with a large radius and a soft shadow.
- No framed sheet, no secondary surface model. Long text is one tile at reading width (about 680 px).
- Light and dark are equal; in dark the shadow is a faint top highlight plus a deeper drop shadow.
- Borders and pills only on things you tap (rule 5 of the Direction in DESIGN.md).

## Consequences

- The sheet-and-hairline rules in ADR 0064 and 0019 (and the "no shadows" rule in the design system) no longer hold;
  [DESIGN.md](../../DESIGN.md) records the new state and links here.
- Android Settings, Tools and gas screens align to tiles; the web logbook, dive and settings screens move to tiles.
- Elevation tokens return (one soft shadow level); `ui.css` loses the framed-sheet shell.

## Alternatives considered

- Framed sheet everywhere (today): rejected by the owner.
- Tiles for most screens, framed sheet for long text: rejected; the mockup showed almost no gain and two models are a
  problem.

Discussion and mockups: [FAH-657](/FAH/issues/FAH-657), [docs/design](README.md).
