---
title: "Draft ADR: a limit the user set that is exceeded is danger"
summary: Draft amendment to ADR 0036 for the owner to adopt; findings stay neutral, an exceeded user-set limit uses the danger level everywhere.
status: draft
date: 2026-12-14
---

# Draft ADR: a limit the user set that is exceeded is danger

Draft by the Design Consultant for the owner (FAH-657). **Not an accepted decision**; ADRs are changed only by the owner.
Either adopt it as an amendment to [ADR 0036](../decisions/0036-dive-assessment.md) or as a short new ADR from `template.md`.
Until then [DESIGN.md](../../DESIGN.md) records the decision as decided by the owner (2026-12-14) and marked "needs ADR".

## What ADR 0036 says

Presentation of the dive assessment: findings (`info`, `note`, `caution`) in "neutral wording, no alarm red"; the profile
is coloured by ascent speed in warm bands, never danger red.

## What changes

- **A limit the user set that is exceeded uses the danger level (red), wherever it appears**, including the page of a
  logged dive (for example the Limits figure when the measured depth is deeper than the depth limit set in Settings, Dive
  limits). Near a limit is warning. The notice carries icon, text and colour, never colour alone.
- **Unchanged:** the findings of the assessment. `info` is info; `note` and `caution` are warning (the stronger one with
  the "Caution" tag); a finding is never danger. The ascent-speed bands stay a warm chart scale and never use the
  danger colour. Wording rules (facts, guidance with its source, no blame, no medical claims) stay.

## Why

A limit exceeded is a fact about the user's own setting, not an opinion of the engine, and it is the highest escalation:
it should look the same on the planner and on the logged dive. Findings are retrospective guidance with evidence labels of
varying strength; keeping them out of red preserves ADR 0036's reason (acceptance of the findings, no alarm).

## Consequences

- The dive page shows three states for the Limits figure (within limits, near, exceeded); the exceeded state is the
  screen's one loud element (DESIGN.md, rule 3).
- ADR 0036's presentation line gets a pointer to this amendment; no rule thresholds change.

Discussion and mockups: [FAH-657](/FAH/issues/FAH-657), [docs/design](README.md).
