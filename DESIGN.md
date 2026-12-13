---
name: Dive Hub
description: A calm, exact logbook on one white sheet; the depth profile is the one bold element.
colors:
  slate-frame: "#eef3f6"
  wet-notes-sheet: "#ffffff"
  sunken-box: "#f4f7f9"
  active-pill: "#e2e9ee"
  abyss-ink: "#0e1a23"
  muted-ink: "#52626f"
  hairline: "#e1e7ec"
  control-border: "#6e8497"
  open-water: "#0f5e8c"
  open-water-soft: "#e1eef6"
  surface-light: "#8fd3e8"
  danger: "#b3122b"
  danger-soft: "#fbe9ec"
  kelp: "#2a7150"
  kelp-soft: "#e5f3ec"
  dive-flag: "#c8102e"
  ascent-1: "#9a7400"
  ascent-2: "#c2570c"
  ascent-3: "#8a2f0a"
  night-frame: "#0b0d0f"
  night-sheet: "#131619"
  night-sunken: "#1a1e22"
  night-text: "#e9eef2"
  night-muted: "#a1acb5"
  night-accent: "#62b6e6"
typography:
  hero:
    fontFamily: "Poppins, system-ui, -apple-system, 'Segoe UI', sans-serif"
    fontSize: "2rem"
    fontWeight: 600
    lineHeight: 1.25
    letterSpacing: "-0.01em"
  title:
    fontFamily: "Poppins, system-ui, -apple-system, 'Segoe UI', sans-serif"
    fontSize: "1.75rem"
    fontWeight: 600
    lineHeight: 1.25
    letterSpacing: "-0.01em"
  section:
    fontFamily: "Poppins, system-ui, -apple-system, 'Segoe UI', sans-serif"
    fontSize: "1.25rem"
    fontWeight: 600
    lineHeight: 1.25
  body:
    fontFamily: "Poppins, system-ui, -apple-system, 'Segoe UI', sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.5
  label:
    fontFamily: "Poppins, system-ui, -apple-system, 'Segoe UI', sans-serif"
    fontSize: "0.875rem"
    fontWeight: 500
    lineHeight: 1.25
  meta:
    fontFamily: "Poppins, system-ui, -apple-system, 'Segoe UI', sans-serif"
    fontSize: "0.75rem"
    fontWeight: 400
    lineHeight: 1.5
rounded:
  sm: "2px"
  control: "8px"
  box: "10px"
  sheet: "16px"
spacing:
  s1: "4px"
  s2: "8px"
  s3: "12px"
  s4: "16px"
  s5: "24px"
  s6: "32px"
  s7: "48px"
components:
  button-primary:
    backgroundColor: "{colors.abyss-ink}"
    textColor: "{colors.wet-notes-sheet}"
    typography: "{typography.label}"
    rounded: "{rounded.control}"
  button-small:
    height: "32px"
    typography: "{typography.label}"
    rounded: "{rounded.control}"
  chip:
    backgroundColor: "{colors.wet-notes-sheet}"
    textColor: "{colors.abyss-ink}"
    typography: "{typography.label}"
    height: "32px"
  chip-selected:
    backgroundColor: "{colors.open-water-soft}"
    textColor: "{colors.abyss-ink}"
  panel-attention:
    backgroundColor: "{colors.open-water-soft}"
    rounded: "{rounded.box}"
  sheet:
    backgroundColor: "{colors.wet-notes-sheet}"
    rounded: "{rounded.sheet}"
---

# Design System: Dive Hub

Scanned from the code on 2026-12-13: `apps/web/src/design/tokens.css`, `apps/web/src/design/base.css`,
`apps/web/src/ui/ui.css`, `apps/web/src/ui/*.tsx`, and by hand from the Android theme
(`apps/android/app/src/main/kotlin/dev/divehub/android/ui/Theme.kt`, `Type.kt`, `Spacing.kt`, `components/`).
The long-form rules stay in [docs/spec/design-system.md](docs/spec/design-system.md) and
[docs/spec/design-system-android.md](docs/spec/design-system-android.md); this file is the short, token-first
contract that skills and reviews read. Product truth is in [PRODUCT.md](PRODUCT.md). Where this file and an ADR
differ, the ADR wins and this file is wrong. The frontmatter is the scan of `tokens.css` (light values, the night
values it needs for the contrast pairs); the CSS stays the source of truth.

## Overview

**Creative North Star: "The Wet-Notes Slate"** *(drafted from the existing Direction in the design system; the owner
confirms it in [Direction](#direction))*

A logbook is read, kept and trusted. The app is one white sheet (16 px radius) on a pale cool frame; the logbook and
the dive page stand on it and everything else is calm. Sections are parts of the sheet divided by hairlines, not
boxes. The primary button is ink, the accent is water blue and means only "link, focus or data", and the depth
profile, whose fill darkens from the surface to the deepest point like the water column, is the one bold element.
The red-and-white diver-down flag is the brand mark and nothing else.

**Key Characteristics:**
- One typeface (Poppins), six sizes, three weights; numbers end-aligned or tabular, never monospace.
- Tonal layers instead of shadows; elevation only for what floats (dialogs, menus).
- One comfortable density on every screen (12 px row padding); a screen that needs more rows pages or scrolls.
- Semantic tokens only: `--color-*`, `--space-*`, `--text-*`, `--radius-*`; `--palette-*` is never used directly.
- Web and Android are the same identity: the Android token objects mirror the web names.

## Colors

A near-neutral cool palette named after the water column and the dive flag. Dark mode (`prefers-color-scheme`, no
in-app switch) is a near-neutral with a faint cool tint, not navy.

### Primary
- **Abyss Ink** (#0e1a23; dark #e9eef2): text and the primary button (`--color-primary`, `--color-text`).
- **Open Water** (#0f5e8c; dark #62b6e6): the accent (`--color-accent`, `--color-focus`). Links, focus and data only.
  Soft tint #e1eef6 (dark #14303f) marks something that waits for the User.

### Secondary
- **Kelp** (#2a7150; dark #5cc593): success, with its soft tint #e5f3ec.
- **Danger** (#b3122b; dark #ff7a7a): failure and destructive confirmation, soft tint #fbe9ec.

### Tertiary
- **Dive Flag** (#c8102e): the brand mark only (`--color-brand-flag`), never a UI accent.
- **Depth ramp**: Surface Light #8fd3e8 → Open Water #0f5e8c (dark #62b6e6 → #1b4867) fills the profile.
- **Ascent by speed**: #9a7400, #c2570c, #8a2f0a above 4, 9 and 18 m/min (dark #e6c04a, #f29a4a, #ffb9a3). Warm,
  never the danger red ([ADR 0036](docs/decisions/0036-dive-assessment.md)).

### Neutral
- **Slate Frame** #eef3f6 (dark #0b0d0f): the page around the sheet.
- **Wet Notes** #ffffff (dark #131619): the sheet and inputs. **Sunken** #f4f7f9 (dark #1a1e22): one tone step for a box.
- **Muted Ink** #52626f (dark #a1acb5): secondary text.
- **Hairline** #e1e7ec (dark #22272c): decorative dividers only. **Control Border** #6e8497 (dark #6b7782): the edge of
  anything interactive, at least 3:1.

### Named Rules
**The Accent Means Click Rule.** Water blue is link, focus or data. A state (done, failed, edited) never uses it.

**The One Meaning Rule.** A colour carries one meaning across the product and is never the only signal; every pair
is measured against WCAG 2.2 AA in both schemes (`apps/web/test/contrast.test.ts`). Status thresholds are named in
the decision that introduces them ([Decisions](#decisions)).

**The Derive, Don't Invent Rule.** A new palette step is derived with Adobe Leonardo from a target contrast, then
added to `tokens.css` and the test.

## Typography

**Display, Body and Label Font:** Poppins (OFL, bundled, never from a CDN) with the system stack as fallback
([ADR 0014](docs/decisions/0014-design-system-and-localization.md), fixed).

**Character:** One geometric family does everything; hierarchy comes from size and 600 weight, not from a second face.

### Hierarchy
- **Hero** (600, 2rem, 1.25): a Dive's headline facts.
- **Title** (600, 1.75rem, 1.25, −0.01em): the page's h1.
- **Section** (600, 1.25rem): a Panel heading.
- **Body** (400, 1rem, 1.5): text and inputs; never smaller than 16 px in an input (iOS zoom).
- **Label** (500, 0.875rem): buttons, field labels, chips.
- **Meta** (400, 0.75rem): counts, dates, secondary detail; never body text.

### Named Rules
**The Figures Line Up Rule.** Numbers in tables and facts use tabular figures on the web and are end-aligned on
Android (Poppins 400/500/600 has no `tnum` there). No monospace, no Bold 700.

**The No-Shouting Rule.** No all-caps labels. If a project rule ever adds them they are letter-spaced.

## Layout

Content up to 72 rem on the sheet, centred; single forms 28 rem. 4 px space steps (`--space-1` 4 … `--space-7` 48).
The shell is a sidebar from 64 rem; below it a top bar and a bottom bar. Settings is a list beside the view from
90 rem, tabs from 64 rem, its own views on a phone. Tables switch layout by their own width (container query):
`cards` below 48 rem, `stacked` below 40 rem. The logbook is a list of rows on one grid under month headings, with
depth and duration moving to a second line below 38 rem of its own width. Nothing scrolls sideways from 320 to
1440 px or at 200 % text. Android: 16 dp gutter, 24 dp for dialogs and sheets, 12 dp row padding, screens work at
320 dp and at 200 % font scale.

Navigation today: web has six destinations (Logbook, Divers, Equipment, Dive sites, Dive centres, Tools) plus Settings;
Android's bottom bar has Logbook, Tools and Settings. See [Decisions](#decisions).

## Elevation & Depth

Tonal layering, not shadows. The frame is the lowest tone, the sheet one step up, a box inside the sheet one step
down (`--color-surface-sunken`). Sections are flat and divided by a hairline with `--space-5` above it.

### Shadow Vocabulary
- **Overlay** (`box-shadow: 0 12px 32px rgb(14 26 35 / 0.2)`, dark `rgb(0 0 0 / 0.5)`; scrim `rgb(7 24 39 / 0.45)`): dialogs,
  popovers, bottom sheets. Nothing else floats.

### Named Rules
**The Flat-Sheet Rule.** A section is not a card. No outline, no shadow, no padding of its own; the sheet's padding holds it.

**The No-Nesting Rule.** A box inside a box is a new section or a plain row.

## Shapes

Radius by hierarchy: **2 px** small marks, **8 px** controls (buttons, fields, selects), **10 px** boxes inside the sheet
(notices, attention, `.terms`), **16 px** the sheet and dialogs. Chips, badges and avatars are fully round. No 12, 14
or 20 px radii; Material's pill button is replaced by the 8 px control radius on Android.

## Components

Built on React Aria Components with our CSS (`apps/web/src/ui/`); the Android counterparts are in the
[Android brief](docs/spec/design-system-android.md#components). Full inventory and rules: the
[design system's Components table](docs/spec/design-system.md#components).

### Buttons
- **Shape:** 8 px radius, label type (14 px, 500). Pressed scales to 0.97 over 120 ms.
- **Primary:** ink on the sheet, inverted in dark; one per form or panel. **Secondary:** sheet tone with a control border.
  **Quiet:** text-like, for row actions. **Danger:** destructive confirmation only. `size="small"` is 32 px tall (see Decisions).
- **Busy:** `isPending` keeps focus and dims; never `isDisabled`.

### Chips
- **Style:** fully round, 32 px tall, control border, count in muted tabular figures.
- **State:** selected is `accent-soft` with the accent border and a check mark (`aria-pressed`), never colour alone; a chip with count 0 is not offered unless pressed.

### Panels and boxes
- **Panel:** a titled section of the sheet; `attention` tints it `accent-soft` for something waiting for the User. A `terms` box (ODbL before an OSM import) uses the same tint and is not a `Notice`.

### Inputs / Fields
- **Style:** control border (≥ 3:1), 8 px radius, label above, hint as the field's description, 16 px text. Required fields get a muted `*` and the form says "* required" once; no "(optional)".
- **Focus:** 2 px outline in `--color-focus`, offset 2 px; always visible.
- **Error:** text under the field, announced; `role=alert` for submit errors.

### Navigation
- **Web:** sidebar from 64 rem, pill for the current page (`--color-active`), counts for what needs attention (to decide, equipment due); top bar and bottom bar below. Bottom-bar labels can have a shorter form on a narrow phone.
- **Android:** bottom bar on the frame tone, flat, labels always visible; top bar flat on the frame.

### Notice
- `info`, `success`, `danger` today, announced politely or as an alert. Safety-relevant output has no first-class level yet (see Decisions).

### The Depth Profile (signature)
The one bold element: an area chart whose fill darkens along the depth ramp, ascent coloured by speed, with a text
summary (`aria-describedby`) and "Profile as a table". On Android it is scrubbable with the readout as text. It is
`aria-hidden` decoration only where a text comparison carries the same values (decision cards).

### Dive rows
One row per Dive under month headings on one grid; the title is the row's link and the whole row is the target; avatars
stack to three then "+N". New live arrivals get a 2.4 s `accent-soft` overlay (opacity only), no toast, no live badge.

## Do's and Don'ts

### Do:
- **Do** use semantic tokens only, in both schemes, and check new pairs against WCAG 2.2 AA.
- **Do** keep one primary action per panel; secondary actions go in an `ActionMenu`.
- **Do** make state visible as text or a shape as well as colour; give every chart a text equivalent.
- **Do** animate only entries that explain where something came from (150–200 ms, `--ease-out`, `transform` and `opacity`); drop all `--duration-*` to 0 with reduced motion.
- **Do** keep target sizes at least 24 px (WCAG 2.5.8); the stronger coarse-pointer rule is a reopened decision.
- **Do** write sentence case, the glossary's words, and errors that say what happened and what to do.

### Don't:
- **Don't** use shadows, outlines or nested boxes to separate sections.
- **Don't** use a gradient except the depth ramp, a monospace face for data, all-caps labels, a second typeface, or `title` tooltips.
- **Don't** use the accent for a state, the dive-flag red as a UI colour, or Material purple and pill buttons on Android.
- **Don't** hardcode a colour, spacing or text style on Android outside `Theme.kt`, `Spacing.kt` and `Type.kt`.
- **Don't** add a compact density mode, a density setting or per-screen tightening.

## Direction

**Status: proposed by the Design Consultant (2026-12-13). The owner decides; until then this section is not binding.**
It sharpens the Direction already in the design system (a logbook, one sheet, the profile as the signature); it does
not reopen palette, typeface or surfaces.

**Reference apps** (what to take, and what not):

| App | Take | Leave |
|---|---|---|
| **Linear** | Restraint on a dense tool: one ink primary, one accent, hairlines instead of cards, quiet counts in the navigation, keyboard first. | Its dark-first mood; the app is a day-light logbook first. |
| **Strava** (activity page) | The activity's graph is the hero and the numbers wrap around it in a clear order: headline facts, profile, details. Rows that read as a list of efforts. | Social feed, kudos, competition. |
| **Apple Health** (detail and Trends) | Large, plain figures with a unit; a status that is text plus a shape; plain-language explanation of a value ("what this means"). | Bright category colours; Dive Hub keeps one accent. |

**Three adjectives:** *calm*, *exact*, *deep*. Calm: nothing decorates. Exact: figures, units and thresholds are shown
and sourced. Deep: depth is the only drama; it shows in the profile and in the tonal layers.

**Signature move:** the depth profile fills darkening from surface to deepest point, like the water column; the same
ramp is the only gradient anywhere. Spend the boldness there and nowhere else.

**Impeccable mode:** Operate for every app screen (the tool disappears into the task); Read for long text; Persuade
only for a marketing page, of which there is none.

## Decisions

Statuses from the owner's answers of 2026-12-13 ([FAH-644, plan D2](/FAH/issues/FAH-644#document-plan)). **fixed**:
critique against it, do not reopen. **reopened**: the owner has asked for a new decision; a review treats today's
state as a finding. **open**: not decided; needs a brief. This file records the status and the link; **ADRs change
only through the owner**. The owner confirms the statuses on [FAH-657](/FAH/issues/FAH-657) before the pull request is final.

| Decision | Status | Today | Source |
|---|---|---|---|
| Touch targets on coarse pointers | **reopened** | No `pointer: coarse` rule in any stylesheet. Quiet and `small` buttons and chips are 32 px (`.btn-small`, `.chip`), checkbox, radio and switch 40 px, shell links 36 px. The design system's floor is 24 px (WCAG 2.5.8); Android is already 48 dp. Proposed rule: at least 44 px under `@media (pointer: coarse)` (web), 48 dp (Android). | [design system, Touch](docs/spec/design-system.md#type-space-shape), [Android rule 5](docs/spec/design-system-android.md#rules-every-android-screen-follows), `apps/web/src/ui/ui.css` |
| First-class warning notice for safety-relevant output | **reopened** | `Notice` has `info`, `success`, `danger`. Limits and out-of-range values from the planning tools (MOD, NDL, gas) and assessment findings have no level of their own and can end up in the info style. Proposed: three distinct levels, info, warning, danger; safety-relevant output is never info. Needs a status colour and thresholds named here. | [design system, Notice](docs/spec/design-system.md#components), [ADR 0032](docs/decisions/0032-mod-and-no-decompression-limits.md), [ADR 0033](docs/decisions/0033-gas-plans-rules-and-groups.md), [ADR 0036](docs/decisions/0036-dive-assessment.md) |
| One navigation set across web phone and Android | **reopened** | Web: six destinations (Logbook, Divers, Equipment, Dive sites, Dive centres, Tools) plus Settings in the user menu on a phone. Android: Logbook, Tools, Settings. At most five destinations on every platform rules out the six web tabs. Owner decision; needs a brief with a mockup. | `apps/web/src/ui/Shell.tsx`, `DiveHubBottomBar.kt`, [ADR 0064](docs/decisions/0064-ui-overhaul.md) |
| Typeface | **fixed** | Poppins, one family, bundled. | [ADR 0014](docs/decisions/0014-design-system-and-localization.md) |
| Surface model, denser logbook row | **fixed** | One white sheet on a tinted frame, sections divided by hairlines, one comfortable density, the logbook as a row list. The Android Settings, Tools and gas screens are to be aligned to this model as bug tickets. | [ADR 0064](docs/decisions/0064-ui-overhaul.md), [ADR 0019](docs/decisions/0019-tonal-surfaces.md), [ADR 0040](docs/decisions/0040-logbook-rows-and-filters.md) |

Also fixed by the design system and not reopened here: palette and dark mode ([ADR 0064](docs/decisions/0064-ui-overhaul.md)),
icons and motion ([ADR 0018](docs/decisions/0018-icons-and-motion.md)), the Android stack
([ADR 0073](docs/decisions/0073-android-app-in-monorepo-kotlin-compose.md)). Open (no decision yet): the Direction above.
