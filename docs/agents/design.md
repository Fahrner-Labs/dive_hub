---
title: Design review
summary: What the Design Consultant reviews Dive Hub's UI against and which material it uses - design rules, web review capture, Android goldens.
status: living
date: 2026-12-14
---

# Design review

Project rules for a design review of Dive Hub, plan or branch. The review method comes from the reviewer's skills
(`impeccable-design`: `critique` for a plan or screen, `audit` for web UI, `audit.native` for the Android app); this
page says what it checks against and where the material comes from.

## The design contract

Read these first; they are the project's design record, and the rest of this page only adds review rules.

- [PRODUCT.md](../../PRODUCT.md): who the users are, what the product is for, constraints, principles. No aesthetics.
- [DESIGN.md](../../DESIGN.md): tokens, shapes, components, the **Direction** (references, adjectives, signature move)
  and the **Decisions** with their status. A **fixed** decision is critiqued against, never reopened; a **reopened**
  one makes today's state a finding; an **open** one needs a brief first. Only the owner changes an ADR.

## What it checks against

- [DESIGN.md](../../DESIGN.md) (Direction and Decisions) first, then the [design system](../spec/design-system.md),
  its page rules and the [Android design system](../spec/design-system-android.md), which are partly superseded by
  DESIGN.md and [ADR 0093](../decisions/0093-one-surface-model-tiles.md) and
  [ADR 0094](../decisions/0094-exceeded-limit-is-danger.md) (with [ADR 0019](../decisions/0019-tonal-surfaces.md) and
  [ADR 0064](../decisions/0064-ui-overhaul.md) partly superseded by ADR 0093). The DESIGN.md **Direction** (the
  owner's rules, references and anti-references) comes before them. The surface model, working palette, navigation,
  status colours, notice levels and touch targets are **fixed**; the typeface, remaining tokens and components stay
  **open**: a review critiques a plan against the Direction and may propose a replacement, shown as a mockup in light
  and dark (dark first); only a decision marked **fixed** is not reopened.
- The overrides in [docs/skills.md](../skills.md#overrides) for `frontend-design` and `accessibility` (WCAG 2.2 AA, React
  Aria components in `apps/web/src/ui/`).

## Material

- **Web UI:** `pnpm --filter @dive-hub/web review:capture` with `REVIEW_AREAS` set to the affected areas: screenshots,
  axe results, accessibility trees and Tab order of every page, in `apps/web/review-output/`
  ([development.md](../development.md)).
- **Android UI:** the Roborazzi goldens the implementer attaches (`node scripts/check-android.mjs --review`). Goldens are
  recorded on the JVM; a review never asks for them to be re-recorded, and never takes them from the device.
- **Real hardware** (fonts, density, dark mode, edge-to-edge, keyboard): device screenshots from the QA Engineer
  ([qa.md](qa.md)).

## When a design review is required

Every change labelled `ui` gets the Design Consultant's review stage. A change under `apps/android/app/src/main/` also
needs the critique of its goldens before the pull request ([AGENTS.md](../../AGENTS.md#conventions)).
