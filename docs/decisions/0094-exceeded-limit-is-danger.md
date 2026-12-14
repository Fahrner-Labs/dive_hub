---
title: "ADR 0094: A limit the user set that is exceeded is danger"
summary: An exceeded user-set limit uses the danger level everywhere, also on a logged dive's page; assessment findings stay neutral and never danger. Amends ADR 0036.
status: accepted
date: 2026-12-14
---

# ADR 0094: A limit the user set that is exceeded is danger

## Status
Accepted – 2026-12-14 (owner), by merging the pull request of [FAH-657](/FAH/issues/FAH-657). Amends
[ADR 0036](0036-dive-assessment.md) (its presentation: "neutral wording, no alarm red"); the findings and their
thresholds are unchanged.

## Context
ADR 0036 presents findings (`info`, `note`, `caution`) in neutral wording with no alarm red, and colours the profile by
ascent speed in warm bands, never danger red. The design contract ([DESIGN.md](../../DESIGN.md), "Status colours and
notices") adds notice levels info, good, warning and danger. On a logged dive's page the limits a user set (depth 40 m,
ppO₂ 1.4 in Settings, Dive limits) can be exceeded by what the dive measured. The owner decided on 2026-12-14 that
exceeding a limit is the highest escalation, so it is danger wherever it appears.

## Decision
- **A limit the user set that is exceeded uses the danger level (red), wherever it appears**, including the page of a
  logged dive (for example the Limits figure when the measured depth is deeper than the depth limit set in Settings).
  Near a limit is warning. The notice carries icon, text and colour, never colour alone.
- **Unchanged:** the findings of the assessment. `info` is info; `note` and `caution` are warning (the stronger one with
  the "Caution" tag); a finding is never danger. The ascent-speed bands stay a warm chart scale and never use the danger
  colour. The wording rules (facts, guidance with its source, no blame, no medical claims) stay.

## Consequences
- An exceeded limit is a fact about the user's own setting, not an opinion of the engine, so it looks the same in the
  planner and on the logged dive. Findings are retrospective guidance with evidence labels of varying strength; keeping
  them out of red keeps ADR 0036's reason (acceptance of the findings, no alarm).
- The dive page has three states for the Limits figure (within limits, near, exceeded); the exceeded state is the
  screen's one loud element (DESIGN.md, rule 3).
- No rule threshold changes; this is presentation only.

## Considered options
- **Danger only in the planner, a strong warning on the logged dive:** rejected by the owner; the same fact should look
  the same everywhere.
- **Findings of severity `caution` as danger:** rejected; ADR 0036's reason for neutral findings holds.
