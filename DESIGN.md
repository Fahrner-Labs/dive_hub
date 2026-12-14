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

**Today's North Star: "The Wet-Notes Slate"** *(describes the code as scanned; superseded by the owner's
[Direction](#direction), which wins)*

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

> Inventory of today's app, **not rules**. Where an item contradicts the [Direction](#direction) (all-caps labels,
> shadows, the depth gradient, the typeface), the Direction wins. The same holds for the Overview and Components above.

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

**Status: the owner's direction of 2026-12-13 (relayed on [FAH-657](/FAH/issues/FAH-657)), written down by the Design
Consultant. Direction and signature move are provisional: the owner decides on the mockups in
[docs/design/](docs/design/README.md), not on this text.** Everything above this section describes today's
code, not a rule: tokens, typeface, surface model, components and screens are **open** and may be replaced, up to a
full rewrite of the UI. Reuse what holds up, but reuse never closes a decision. Mockups come before implementation, in
light and dark, dark checked first (the owner uses dark). Only ADRs stay owner-only; a change that contradicts one
needs a new ADR from the owner.

**Tone:** calm, clear, modern, trustworthy. Colour only for meaning. Light and dark are equal and follow the system.

### Rules

1. One background per screen; no gradient or background change.
2. One accent colour, only for actions. Category colours are muted, on icon and title only. Red only for danger.
3. At most one loud element per screen: what the user needs in that moment (a limit that is near, an out-of-range
   value). Loud means warning or danger, never category or brand. Everything else stays calm.
4. Weight steps: big number, medium title, small light label. Not everything bold.
5. Borders and pills only for things you tap, not for displays.
6. Navigation on phone and Android is fixed at the bottom edge: it does not float and overlays nothing. Web desktop
   (today a sidebar from 64 rem) is **open**; the owner has not ruled on it.
7. No advertising or upgrade banners in content. Empty states name the next action.
8. Images only when they carry information, and behind a readable surface.
9. Settings in groups with a heading: one card per group, rows with icon, title, subtitle, chevron.
10. Charts with axes and a reference line. A change shows the old value struck through next to the new one.
11. A short summary on top: three to four key figures in one card, one small caps label each.
12. Detail and settings sub-screens have a back arrow at the top left (44 px target; on Android a top app bar with a back
    arrow and the screen title; on wide web screens a breadcrumb link above the title). Top-level screens have none.

Where these rules contradict a "Don't" above (all-caps labels, shadows), the rules win; the Do's and Don'ts are
today's state.

### References (what to take)

| App | Take | Leave |
|---|---|---|
| **Oceanic+** (same genre) | Tiles with one big number and a small label; tidy dive data (profile curve with a value on a crosshair, segment switch, four-figure grid); soft rounded corners; muted palette; a modern look. | The background change from light to dark inside the dive screen. |
| **Strava** | Map on top with a pull-up sheet; two-column figure grid (small label, big number); one orange accent for actions plus a second colour for meaning (green better, gold record); chart with grid, axis labels and a dashed average line; outline icons, one stroke weight. | The big upsell button and the locked section. |
| **Apple Health** | White cards with large radii on a light grey ground; coloured icon and title per card, surface stays white; big number with small unit and a mini chart; simplicity and hierarchy. | Saturated colours (a bit harsh); floating pill navigation; colourful gradient header. |
| **byAir** | The profile summary card (four figures, small caps labels) as the model for the start-page summary; grouped settings cards; colour that means something (green good, one accent for actions); a photo behind a dark readable surface as atmosphere. | Floating pill navigation; ads at the top of the profile; the loud yellow block as a general style (justified only where it is the one thing needed at that moment). |

### Anti-references (what not to be)

- **SSI:** red as brand, category and status at once; hard black and white; a start page as poster wall with photos and
  advertising; a floating bar over content.
- **Country Tracker:** everything equally bold; every element in a border or pill; the accent on arrows, icons and
  navigation; settings without groups; a permanent promo banner; an empty state without an action.
- The floating pill navigation in any app.

### Signature move (open; the owner leans to the summary card)

Two candidates, mocked up on the same dive. **Leading option (owner, 2026-12-14): the four-figure summary card first**
on the dive page (max depth, bottom time, gas used, deco status; small caps labels), on tiles with soft shadow. The
deco status is the screen's one loud element when a limit is near (rule 3); the profile follows as a calm chart.
**Alternative: the dive profile as hero** (single data tone, flat fill, axes, dashed limit line, crosshair readout, the
line and readout go to warning near the limit), with the summary card beside it on desktop. The status stays **open**
until the owner has seen the desktop and tablet mockups.

**Impeccable mode:** Operate for every app screen; Read for long text; Persuade only for a marketing page, of which
there is none.

## Decisions

Statuses follow the owner's direction of 2026-12-13. **fixed**: critique against it, do not reopen. **reopened**: the
owner asked for a new decision; today's state is a finding. **open**: undecided; compare options in mockups first.
This file records status and link; **ADRs change only through the owner**. The owner confirms the statuses on
[FAH-657](/FAH/issues/FAH-657) before the pull request is final.

| Decision | Status | Today | Source |
|---|---|---|---|
| Surface model: tiles with soft shadows (Oceanic+) or the framed sheet | **open** | One white sheet on a tinted frame, hairline sections. The owner wants both shown in mockups and decides. | [ADR 0064](docs/decisions/0064-ui-overhaul.md), [ADR 0019](docs/decisions/0019-tonal-surfaces.md) |
| Tokens and palette (accent, status and category colours, both schemes) | **open** | Ink primary, water-blue accent, Material-like status tokens. Direction: one accent for actions only, muted categories, red only for danger. | `apps/web/src/design/tokens.css`, [design system](docs/spec/design-system.md) |
| Typeface | **open** | Poppins, bundled. Render tests decide: real `tnum` on the shipped Poppins build, and one dive page plus one table in a narrower UI face, at the same widths. | [ADR 0014](docs/decisions/0014-design-system-and-localization.md) |
| Logbook row and density | **open** | One comfortable density, hairline row list. | [ADR 0040](docs/decisions/0040-logbook-rows-and-filters.md) |
| Light and dark equal, following the system | **fixed** (owner direction) | Both exist; mockups in both, dark first. | owner, FAH-657 |
| Navigation fixed at the bottom edge, not floating (phone, Android) | **fixed** (owner direction) | Web phone uses a bottom bar; Android has `DiveHubBottomBar`. | rule 6 |
| Navigation on web desktop and tablet | **open** | Sidebar from 64 rem, six destinations. **Proposal in the mockups** ([docs/design](docs/design/README.md)): a fixed left sidebar (240 px desktop, an 88 px icon rail on tablet), nothing floating or overlaid; the same five destinations as the phone bar. The owner has not seen it ruled on. | `apps/web/src/ui/Shell.tsx` |
| One navigation set across web phone and Android | **reopened** | Proposal in the mockups: five destinations everywhere: Home, Logbook, Plan (today's Tools), Places (Dive sites and Dive centres as a segment), Gear (Equipment). Divers becomes a segment in Logbook; Settings and the account sit in the avatar menu (phone) or the sidebar foot (wide). Web: six destinations plus Settings in the user menu. Android: Logbook, Tools, Settings. At most five destinations rules out six tabs; needs a brief with a mockup. | `apps/web/src/ui/Shell.tsx`, `DiveHubBottomBar.kt` |
| Touch targets on coarse pointers | **reopened** | No `pointer: coarse` rule; chips and small buttons 32 px. Proposed: 44 px (web), 48 dp (Android). | [design system, Touch](docs/spec/design-system.md#type-space-shape), [Android rule 5](docs/spec/design-system-android.md#rules-every-android-screen-follows) |
| First-class warning notice for safety-relevant output | **reopened** | `Notice` has info, success, danger; limits can land in the info style. Proposed: info, warning, danger; safety-relevant output is never info, and warning or danger is the screen's one loud element. | [design system, Notice](docs/spec/design-system.md#components), [ADR 0032](docs/decisions/0032-mod-and-no-decompression-limits.md), [ADR 0033](docs/decisions/0033-gas-plans-rules-and-groups.md), [ADR 0036](docs/decisions/0036-dive-assessment.md) |
| Android colour: fixed palette, no dynamic colour (Material You) | **fixed** (owner, 2026-12-14) | `Theme.kt` uses fixed token objects. The palette itself (hues, tokens) stays open. | [Android design system](docs/spec/design-system-android.md) |
| Dive page hero: summary card (leading) or profile | **open** | Leading: summary card first on tiles. Alternative: profile hero. Open until the owner has seen desktop and tablet. | [Signature move](#signature-move-open-the-owner-leans-to-the-summary-card), mockups in [docs/design](docs/design/README.md) |
| Settings and logbook screens as mocked up | **leading** (owner likes them) | Grouped settings cards, month-grouped logbook list and, on wide screens, a table. Base for the next round; not yet a rule. | [docs/design](docs/design/README.md) |
| Framed sheet as a secondary surface (long text) | **open**, recommendation: no | One surface model per product (the Android audit found two models a problem). The long-text mockup shows almost no gain on phone; a single tile with a reading measure of about 680 px does the same job. | [docs/design](docs/design/README.md) |
| Settings icon | **open** | The mockup's old icon read as a sun. Replaced by a gear in the same outline style and stroke (Lucide's cog, ISC, as the closest fit). The icon set otherwise stays. | [ADR 0018](docs/decisions/0018-icons-and-motion.md) |
| Icons and motion | **open** | Outline icons, short entry motion. Direction: one stroke weight. | [ADR 0018](docs/decisions/0018-icons-and-motion.md) |
| Android stack (Compose) | **fixed** | Not a design question. | [ADR 0073](docs/decisions/0073-android-app-in-monorepo-kotlin-compose.md) |
