---
title: Design review
summary: What the Design Consultant reviews Dive Hub's UI against and which material it uses - design rules, web review capture, Android goldens.
status: living
date: 2026-12-22
---

# Design review

Project rules for a design review of Dive Hub, plan or branch. The review method comes from the reviewer's skills
(`impeccable-design`: `critique` for a plan or screen, `audit` for web UI, `audit.native` for the Android app); this
page says what it checks against and where the material comes from.

## Design sources

Read these first; they are the project's design record, and the rest of this page only adds review rules.

- [PRODUCT.md](../../PRODUCT.md): who the users are, what the product is for, constraints, principles. No aesthetics.
- [DESIGN.md](../../DESIGN.md): tokens, shapes, components, the **Direction** (references, adjectives, signature move)
  and the **Decisions** with their status. A **fixed** decision is critiqued against, never reopened; a **reopened**
  one makes today's state a finding; an **open** one needs a brief first. Only the owner changes an ADR.

## Design contract

- Screen register (Android): [docs/design/screens.md](../design/screens.md) (draft until the owner approves
  [ANDROID-PLAN.md](../design/ANDROID-PLAN.md)). The web's gate is the lint rule for raw controls, raw svg and font literals.
- Kit (shared components, names as in code): the Android kit is proposed in [docs/design/components.md](../design/components.md)
  with its [states](../design/states.md); the implemented shared components are `apps/web/src/ui/` (web, exported from
  `ui/index.ts`) and `apps/android/app/src/main/kotlin/dev/divehub/android/ui/components/` (Android). The Android gate
  check that fails on raw platform components and literals in screens is `scripts/check-android.mjs` (the Android lane
  of `pnpm check`), driven by `apps/android/gate/kit-registry.json` and its shrinking baseline
  `apps/android/gate/baseline.json` (web: the lint rule in `eslint.config.mjs` and `scripts/check-web-gate.mjs`, see [development.md](../development.md)).
- Mappings from mockup to code: icons in [docs/design/icons.md](../design/icons.md) (proposed); tokens and components in
  the kit tables. A mapping row says what it was compared with; `exact` means equal to the approved mockup, side by side.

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
- The override in [docs/skills.md](../skills.md#overrides) for `frontend-design`, and WCAG 2.2 AA with the React
  Aria components in `apps/web/src/ui/` ([accessibility baseline](../spec/design-system.md#accessibility-baseline)).

## Material

- **Web UI:** `pnpm --filter @dive-hub/web review:capture` with `REVIEW_AREAS` set to the affected areas: screenshots,
  axe results, accessibility trees and Tab order of every page, in `apps/web/review-output/`
  ([development.md](../development.md)). A kit change (`apps/web/src/ui/`, tokens) uses `REVIEW_AREAS=kit`: the fixed
  `kit-<page>-<variant>.png` set (1280 and 390, light and dark, 320 German), attached once before and once after.
- **Android UI:** the Roborazzi goldens the implementer attaches (`node scripts/check-android.mjs --review`). Goldens are
  recorded on the JVM; a review never asks for them to be re-recorded, and never takes them from the device.
- **Real hardware** (fonts, density, dark mode, edge-to-edge, keyboard): device screenshots from the QA Engineer
  ([qa.md](qa.md)).
- **Fidelity captures** (of the running app; goldens and previews back details only): on the web,
  `pnpm --filter @dive-hub/web review:capture` with `REVIEW_AREAS` as above; on Android, the QA Engineer's device pass
  on the test phone ([qa.md](qa.md)). Both must include a scrolled state of every top-level screen.

## When a design review is required

Every change labelled `ui` gets the Design Consultant's review stage. A change under `apps/android/app/src/main/` also
needs the critique of its goldens before the pull request ([AGENTS.md](../../AGENTS.md#conventions)).
