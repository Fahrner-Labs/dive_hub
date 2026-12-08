---
title: Design review
summary: What the Design Consultant reviews Dive Hub's UI against and which material it uses - design rules, web review capture, Android goldens.
status: living
date: 2026-12-09
---

# Design review

Project rules for a design review of Dive Hub, plan or branch. The review method comes from the reviewer's skills
(`impeccable-design`: `critique` for a plan or screen, `audit` for web UI, `audit.native` for the Android app); this
page says what it checks against and where the material comes from.

## What it checks against

- The [design system](../spec/design-system.md) and its page rules, with [ADR 0019](../decisions/0019-tonal-surfaces.md)
  and [ADR 0064](../decisions/0064-ui-overhaul.md). Palette, typeface (Poppins) and tokens (`design/tokens.css`) are
  decided; a review critiques against them, it does not reopen them.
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
