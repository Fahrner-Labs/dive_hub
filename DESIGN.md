---
name: Dive Hub
description: A calm, exact logbook on one white sheet; the depth profile is the one bold element.
colors:
  slate-frame: "#f2f4f6"
  wet-notes-sheet: "#ffffff"
  sunken-box: "#f4f7f9"
  active-pill: "#e2e9ee"
  abyss-ink: "#141a1f"
  muted-ink: "#5d6b76"
  hairline: "#e3e8ec"
  control-border: "#6e8497"
  open-water: "#1b6fa8"
  open-water-soft: "#e1eef6"
  surface-light: "#8fd3e8"
  depth-deep: "#0f5e8c"
  data-teal: "#2a8f86"
  info: "#3f5a70"
  info-soft: "#eaeff3"
  danger: "#b3122b"
  danger-soft: "#fdeaed"
  danger-loud: "#f9c3cb"
  kelp: "#1f7a4a"
  kelp-soft: "#e4f4eb"
  warning: "#8a5300"
  warning-soft: "#fff1d6"
  warning-loud: "#ffd98a"
  disabled-bg: "#e9edf0"
  disabled-fg: "#5d6b76"
  dive-flag: "#c8102e"
  ascent-1: "#9a7400"
  ascent-2: "#c2570c"
  ascent-3: "#8a2f0a"
  night-frame: "#12171b"
  night-sheet: "#1b2229"
  night-sunken: "#1a1e22"
  night-text: "#eaeff2"
  night-muted: "#9aa8b3"
  night-accent: "#5eaee0"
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
  control: "12px"
  box: "12px"
  sheet: "16px"
  tile: "20px"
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
    rounded: "{rounded.tile}"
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

A logbook is read, kept and trusted. The app is a pale cool page with its sections as white tiles (20 px radius, soft shadow); the logbook and
the dive page stand on it and everything else is calm. Rows inside a tile are divided by hairlines; a box inside a
tile is a notice only. The primary button is ink, the accent is water blue and means only "link, focus or data", and the depth
profile, whose fill darkens from the surface to the deepest point like the water column, is the one bold element.
The red-and-white diver-down flag is the brand mark and nothing else.

**The web dive page in tiles (FAH-1097).** Under the flat header: the facts tile (four figures at hero size, the smaller ones
under them, or the edit form in edit mode), the profile tile (the chart, its recordings and what recorded it; "This dive has
no recording." when there is none), the details tile under its "Details" heading (hidden in edit mode), then the assessment and
"About this dive". No tile is inside another. While the dive loads, the title, the facts tile and the profile tile stand at
their loaded geometry with grey blocks for the values and real text for the labels.

**Key Characteristics:**
- One typeface (Poppins), six sizes, three weights; numbers end-aligned or tabular, never monospace.
- Tiles with a soft shadow on a flat page; the overlay shadow only for what floats (dialogs, menus).
- One comfortable density on every screen (12 px row padding); a screen that needs more rows pages or scrolls.
- Semantic tokens only: `--color-*`, `--space-*`, `--text-*`, `--radius-*`; `--palette-*` is never used directly.
- Web and Android are the same identity: the Android token objects mirror the web names.

## Colors

The palette is the approved kit's: the same values as the Android `LightPalette` and `DarkPalette` (`Theme.kt`), kept
equal by `apps/web/test/palette-parity.test.ts`. Names map by meaning: web `surface` = Android `card`, `border` =
`line`, `success` = `good`, `warning` = `warn`. Dark mode (`prefers-color-scheme`, no in-app switch) is a
near-neutral with a faint cool tint, not navy.

### Primary
- **Abyss Ink** (#141a1f; dark #eaeff2): text and the primary button (`--color-primary`, `--color-text`).
- **Open Water** (#1b6fa8; dark #5eaee0): the accent (`--color-accent`; focus `--color-focus` #1f78b4, dark #5eaee0).
  Links, focus and data only. Soft tint #e1eef6 (dark #14303f) marks something that waits for the User.

### Secondary
- **Kelp** (#1f7a4a; dark #5fc58a): success, with its soft tint #e4f4eb (dark #14301f).
- **Danger** (#b3122b; dark #ff8a97): failure and destructive confirmation, soft tint #fdeaed (dark #3d151c), loud
  #f9c3cb (dark #661a26).
- **Warning** (#8a5300; dark #f2b44a): soft #fff1d6 (dark #3a2b10), loud #ffd98a (dark #5e4207).
- **Info** (#3f5a70; dark #aebdc9): soft #eaeff3 (dark #252f38). **Data** (#2a8f86; dark #4fbdb2): a data line.

### Tertiary
- **Dive Flag** (#c8102e): the brand mark only (`--color-brand-flag`), never a UI accent.
- **Depth ramp**: Surface Light #8fd3e8 → #0f5e8c (dark #62b6e6 → #1b4867) fills the Logbook's profile sketch (the chart's fill is flat `data`).
- **Ascent by speed**: #9a7400, #c2570c, #8a2f0a above 4, 9 and 18 m/min (dark #e6c04a, #f29a4a, #ffb9a3). Warm,
  never the danger red ([ADR 0036](docs/decisions/0036-dive-assessment.md)).

### Neutral
- **Slate Frame** #f2f4f6 (dark #12171b): the page around the sheet.
- **Wet Notes** #ffffff (dark #1b2229): the sheet and inputs. **Sunken** #f4f7f9 (dark #1a1e22): one tone step for a box.
- **Muted Ink** #5d6b76 (dark #9aa8b3): secondary text.
- **Hairline** #e3e8ec (dark #2a333b): decorative dividers only. **Control Border** #6e8497 (dark #7d8e9c): the edge of
  anything interactive, at least 3:1. **Active pill** #e2e9ee (dark #23292e): the navigation's current page (web only).
- **Disabled** fill #e9edf0 (dark #242c33) with muted text #5d6b76 (dark #9aa8b3), 4.5:1: no opacity. A disabled
  primary button is that fill and text; a secondary is transparent with a muted outline; a quiet button is muted text.
  Where the reason is not obvious it shows as text next to it (`disabledReason` on `Button` and the text fields: muted,
  two lines at most, linked with `aria-describedby`, shown only while disabled).
- **Skeleton** #e3e8ec (dark #2c363f), **press** overlay black 10 % (dark white 12 %), **scrim** #0a1016 at 50 %.

### Named Rules
**The Accent Means Click Rule.** Water blue is link, focus or data. A state (done, failed, edited) never uses it.

**The One Meaning Rule.** A colour carries one meaning across the product and is never the only signal; every pair
is measured against WCAG 2.2 AA in both schemes (`apps/web/test/contrast.test.ts`, and `docs/design/web-contrast.mjs`, which writes [the report](docs/design/web-contrast.md)). Status thresholds are named in
the decision that introduces them ([Decisions](#decisions)).

**The Derive, Don't Invent Rule.** A new palette step is derived with Adobe Leonardo from a target contrast, then
added to `tokens.css` and the test.

## Typography

**Display, Body and Label Font:** Poppins (OFL, bundled, never from a CDN) with the system stack as fallback
([ADR 0014](docs/decisions/0014-design-system-and-localization.md), fixed).

**Figure Font:** IBM Plex Sans 400/500/600 (OFL, bundled), token `--font-figures`, used only by the profile table's cells and
the profile chart's live readout (typeface option C, FAH-1063). Everything else, table headers included, stays Poppins.

**Character:** One geometric family does everything; hierarchy comes from size and 600 weight, not from a second face. The figure role is the one exception.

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

Content up to 72 rem on the page, centred; single forms 28 rem. 4 px space steps (`--space-1` 4 … `--space-7` 48).
The shell is a sidebar from 64 rem; below it a top bar and a bottom bar. Settings is a list beside the view from
90 rem, tabs from 64 rem, its own views on a phone. Tables switch layout by their own width (container query):
`cards` below 48 rem, `stacked` below 40 rem. The logbook's toolbar sits flat on the page; each month is a tile under its heading (label type), the tiles subgrids
of one grid so the columns line up across months. A row has six columns; below 48 rem of the tile's inner width the sketch
becomes the third column, below 26 rem it gets a line of its own. Nothing scrolls sideways from 320 to
1440 px or at 200 % text. Android: 16 dp gutter, 24 dp for dialogs and sheets, 12 dp row padding, screens work at
320 dp and at 200 % font scale.

**The Fixed Anchor Rule.** Controls the user operates (segment, tab, chips, top bar) never move when their content or the
loading state changes; only what sits below them may. Conditional elements (notices, summaries, hints) go below the
controls. A placeholder has the loaded state's geometry, built from the same component. A looping animation runs without
a seam. Details: [states.md](docs/design/states.md#layout-shift-controls-are-fixed-anchors).

Navigation today: web has six destinations (Logbook, Divers, Equipment, Dive sites, Dive centres, Tools) plus Settings;
Android's bottom bar has Logbook, Tools and Settings. See [Decisions](#decisions).

## Elevation & Depth

One surface model ([ADR 0093](docs/decisions/0093-one-surface-model-tiles.md)): the page (`--color-bg`) is flat, and
each section is a tile (`Panel`: `--color-surface`, `--radius-tile`, `--shadow-tile`, no border, no hairline between
tiles). The top bar, sidebar and bottom bar stay flat on the page. Under `forced-colors: active` a tile has a 1 px
`CanvasText` border instead of the shadow. Page padding, tile padding and the gap between tiles are
`--page-padding` (16, 24, 32), `--tile-padding` (16, 20, 24) and `--tile-gap` (12, 16, 16) at under 40 rem, from 40 rem
and from 64 rem.

### Shadow Vocabulary
- **Tile** (`--shadow-tile`: `0 1px 2px rgb(16 24 40 / 0.06), 0 8px 24px rgb(16 24 40 / 0.07)`; dark inset 1 px
  `rgb(255 255 255 / 0.04)` and `0 10px 28px rgb(0 0 0 / 0.4)`): every `Panel`.
- **Overlay** (`box-shadow: 0 12px 32px rgb(14 26 35 / 0.2)`, dark `rgb(0 0 0 / 0.5)`; scrim `rgb(7 24 39 / 0.45)`): dialogs,
  popovers, bottom sheets. Nothing else floats.

### Named Rules
**The Tile Rule.** A section is a tile: no outline, no hover lift, no entrance animation.

**The No-Nesting Rule.** A tile inside a tile is a new tile or a plain row; the one box allowed inside a tile is a notice.

## Shapes

Radius by hierarchy: **2 px** small marks, **12 px** controls (buttons, fields, selects), **12 px** boxes inside the sheet
(notices, `.terms`), **16 px** dialogs and overlays, **20 px** tiles (panels, attention). Chips, badges and avatars are fully round. No 14 px
radius; the pill button is replaced by the 12 px rectangle control radius on web and Android.

## Components

Built on React Aria Components with our CSS (`apps/web/src/ui/`); the Android counterparts are in the
[Android brief](docs/spec/design-system-android.md#components). Full inventory and rules: the
[design system's Components table](docs/spec/design-system.md#components).

### Buttons
- **Shape:** 12 px radius, label type (14 px, 500). Pressed scales to 0.97 over 120 ms.
- **Primary:** ink on the sheet, inverted in dark; at most one per screen; a dialog or sheet is its own screen. A screen of peer forms (Connections) may have none: no form is the main action, and none is picked as a favourite. **Secondary:** sheet tone with a control border.
  **Quiet:** text-like, for row actions. **Danger:** destructive confirmation only. `size="small"` is 40 px tall like a normal button, with narrower sides and a 13 px label; on `pointer: coarse` every button has a 44 px target (see Decisions).
- **Busy:** `isPending` keeps focus and dims; never `isDisabled`.

### Chips
- **Style:** fully round, 40 px tall (44 px target on `pointer: coarse`), control border, count in muted tabular figures.
- **State:** selected is `accent-soft` with the accent border and a check mark (`aria-pressed`), never colour alone; a chip with count 0 is not offered unless pressed.

### Panels and boxes
- **Panel:** a titled tile; `attention` tints it `accent-soft` for something waiting for the User. A `terms` box (ODbL before an OSM import) uses the same tint and is not a `Notice`.
- **Sticky form bar:** a long form's Save and Cancel stay in view in a sticky bar (`form-actions-sticky`). Its background and hairline bleed to the edges of the tile or dialog that holds it (negative inline margin of the padding) and never paint over a rounded corner; in a dialog it ends flush with the dialog's bottom edge.

### Inputs / Fields
- **Style:** control border (≥ 3:1), 12 px radius, label above, hint as the field's description, 16 px text. Required fields get a muted `*` and the form says "* required" once; no "(optional)".
- **Focus:** 2 px outline in `--color-focus`, offset 2 px; always visible.
- **Error:** text under the field, announced; `role=alert` for submit errors.

### Navigation
- **Web:** sidebar from 64 rem, pill for the current page (`--color-active`), counts for what needs attention (to decide, equipment due); top bar and bottom bar below. Bottom-bar labels can have a shorter form on a narrow phone.
- **Android:** bottom bar on the frame tone, flat, labels always visible; top bar flat on the frame.

### Notice
- Four levels, `info`, `success`, `warning`, `danger`, each with its own icon (`info`, `circle-check`, `triangle-alert`, `octagon-alert`), a 12 px radius and the level's `*-soft` fill; `danger` is an alert, the others are announced politely. No call site uses `warning` yet; the thresholds in Levels say where it applies. No loud variant on the web yet. Safety-relevant output has no first-class level yet (see Decisions).
- **Text size (Android):** the notice body uses the 16 sp body style on every screen, also inside settings tiles. Frames that draw it smaller (F7: 13 px) are drawn small; build at body size. No compact variant (owner, 2026-12-26, FAH-937).

### The Depth Profile (signature)
The one bold element: a `data`-tone line over a flat low-opacity `data` fill, a dashed reference line (the average
depth, labelled), a marker on the deepest point, a big readout above it (the deepest point, or the pointer's moment),
ascent coloured by speed, with a text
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
- **Don't** use outlines, a shadow other than the tile and overlay ones, or nested boxes to separate sections.
- **Don't** use a gradient except the depth ramp, a monospace face for data, all-caps labels, a second typeface, or `title` tooltips.
- **Don't** use the accent for a state, the dive-flag red as a UI colour, or Material purple and pill buttons on Android.
- **Don't** hardcode a colour, spacing or text style on Android outside `Theme.kt`, `Spacing.kt` and `Type.kt`.
- **Don't** add a compact density mode, a density setting or per-screen tightening.

## Direction

**Status: the owner's direction of 2026-12-13 (relayed on [FAH-657](/FAH/issues/FAH-657)), written down by the Design
Consultant. The owner reviewed and approved the mockups in
[docs/design/](docs/design/README.md) on 2026-12-14 (phone, tablet, desktop, Android top bar, light and dark); where
this text and the mockups differ, say so on the issue.** Everything above this section describes today's
code, not a rule: tokens, typeface, surface model, components and screens are **open** and may be replaced, up to a
full rewrite of the UI. Reuse what holds up, but reuse never closes a decision. Mockups come before implementation, in
light and dark, dark checked first (the owner uses dark). Only ADRs stay owner-only; a change that contradicts one
needs a new ADR from the owner.

**Tone:** calm, clear, modern, trustworthy. Colour only for meaning. Light and dark are equal and follow the system.

### Rules

1. One background per screen; no gradient or background change.
2. One accent colour, only for actions. Category colours are muted, on icon and title only. Red only for danger. Green
   only for good (a state that is within limits), never for brand or category.
3. At most one loud element per screen, and it is what the user needs in that moment: a limit that is near or exceeded,
   an out-of-range value. Everything else stays calm. This rule is about **signal colour**: warning, danger, and the
   figure the user needs now. Loud means warning or danger, never category or brand. Content imagery (rule 8) is not
   signal colour and is not counted here, but it is bound by the test in rule 8.
4. Weight steps: big number, medium title, small light label. Not everything bold.
5. Borders and pills only for things you tap, not for displays.
6. Navigation on phone and Android is fixed at the bottom edge: it does not float and overlays nothing. Web desktop
   (today a sidebar from 64 rem) is **open**; the owner has not ruled on it.
7. No advertising or upgrade banners in content. Empty states name the next action.
8. Images only when they carry information, and behind a readable surface. **Content imagery** (an image that identifies
   something, such as a dive-site photo) may use colour, but it must never outweigh the loud element: if on any screen
   the loud element is no longer the first thing seen (squint test on the mockup: blur it until text is unreadable and
   see what stands out), the imagery is reduced to its neutral variant on that screen.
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

### Signature move (approved by the owner, 2026-12-14)

**The four-figure summary card first.** The first thing on every dive page is one card with four key figures (max depth,
bottom time, gas used, deco status), one small caps label each, on tiles with soft shadow. When a limit is near, the
deco status is the screen's one loud element (rule 3, warning level: icon and text, never colour alone). The depth
profile follows as a calm chart under the card, with these rules: a single data tone (not the accent), a flat
low-opacity fill (no gradient), axes, a dashed reference line (the limit or the average) and a crosshair readout of
depth and time in the big-number style. The profile is not the hero; the profile-hero variant is dropped. The same
card pattern leads the start page and other summary screens (rule 11).

**Impeccable mode:** Operate for every app screen; Read for long text; Persuade only for a marketing page, of which
there is none.

## Status colours and notices

**Status: fixed (confirmed by the owner, 2026-12-14).** Drawn in the mockups (screens `notices`, `dive` with its three
states, the squint sheet, and the generated [contrast](docs/design/contrast.md) and [touch targets](docs/design/touch-targets.md)
reports in [docs/design](docs/design/README.md)).

### Levels

Every notice carries **icon shape + text + colour, never colour alone**; the shape differs per level.

| Level | Icon | Tokens (light / dark) | ARIA when it appears after a user action or a data change | Used for |
|---|---|---|---|---|
| **info** | circle with "i" | `info` #3f5a70 / #aebdc9 on `info-bg` #eaeff3 / #252f38 (neutral, no hue) | `role="status"` | Information, tips, the "not a dive computer" note, assessment findings of severity `info` |
| **good** (success) | check in a circle | `good` #1f7a4a / #5fc58a on `good-bg` #e4f4eb / #14301f | `role="status"` | Within all limits; a saved dive. Calm, not loud |
| **warning** | triangle | `warn` #8a5300 / #f2b44a on `warn-bg` #fff1d6 / #3a2b10 (loud fill `warn-bg-loud` #ffd98a / #5e4207) | `role="status"` | A limit is near; assessment findings `note` and `caution`; planner results above a working limit |
| **danger** | octagon with "!" | `danger` #b3122b / #ff8a97 on `danger-bg` #fdeaed / #3d151c (loud fill `danger-bg-loud` #f9c3cb / #661a26) | `role="alert"` | A limit is exceeded; a planner result outside hard limits; form errors; destructive actions |

On a page that loads with a notice already in it, no live role is added; the live roles apply to notices that appear
or change while the user is on the page (planner results, form errors). A form error is a `role="alert"` message tied
to its field by `aria-describedby`, with `aria-invalid` on the field. The **loud element** is the warning or danger
notice (or figure) in its stronger fill; on a screen with none, nothing is loud. The squint test passed in dark and
light for the near and the exceeded dive page after the loud fill was added (the first version, in the plain tint, lost
to the white figures in dark).

### Thresholds: where info becomes warning and warning becomes danger

Two contexts, because [ADR 0036](docs/decisions/0036-dive-assessment.md) says findings use neutral wording and **no
alarm red**.

**A. Assessment findings on a logged dive (retrospective): never danger.** Severity maps `info` to info, `note` and
`caution` to warning (`caution` carries a "Caution" tag; the level is the same). All thresholds are ADR 0036's:

| Value | note (warning) | caution (warning, tagged) | Source |
|---|---|---|---|
| Ascent speed | above 10 m/min sustained 5 s in a 15 s window | above 18 m/min | ADR 0036 |
| Lowest NDL | 5 min or less | entered decompression (NDL reached zero) | ADR 0036 |
| Ceiling | | broken for more than 30 s | ADR 0036 |
| ppO₂ | above 1.4 for more than a minute | above 1.6 (5 s in all) | ADR 0036 |
| CNS | 80 % or more | 100 % | ADR 0036 |
| Gas at the end | under 50 bar | under 35 bar | ADR 0036 |
| Surfacing GF (ZHL-16C 100/100) | above 80 % | above 90 % | ADR 0036 (its own thresholds, said so) |

**Ascent-speed colours.** The profile is coloured by three ascent bands (above 4, 9 and 18 m/min, ADR 0036), warm and
never danger red. That stays: the bands are a **chart scale** (`asc-1`, `asc-2`, `asc-3`, amber to deep orange), not a
status level; the finding next to it is a warning notice. The scale never uses the `danger` token. Facts from the
ADR; the exact band colours are in the mockups.

**B. Planning tools and the user's own limits (live results): warning and danger.** From
[ADR 0032](docs/decisions/0032-mod-and-no-decompression-limits.md): working ppO₂ 1.4 and contingency 1.6 (both
editable), hypoxic below 0.18 at the surface, no-stop to 40 m only, "outside recreational limits" instead of a number
beyond it, never a decompression schedule.

| Value | warning | danger | Source |
|---|---|---|---|
| ppO₂ at the planned depth | above the working limit (1.4 by default), up to the contingency limit | above the contingency limit (1.6 by default); a hypoxic mix | ADR 0032 for the limits; the mapping to the levels confirmed with the notice levels |
| Depth | within a margin of the planned or set limit | deeper than the limit; deeper than 40 m ("outside recreational limits") | ADR 0032 for 40 m; the margin (2 m in the mockup) and a settable maximum depth are details the web redesign settles (**open**) |
| No-decompression time | 5 min or less (ADR 0036's note threshold) | no value: outside the limits | threshold from ADR 0036, mapping confirmed with the notice levels |
| Oxygen exposure (CNS) | 80 % or more | 100 % | ADR 0036 thresholds, mapping confirmed with the notice levels |
| Gas reserve | under 50 bar | under 35 bar | ADR 0036 thresholds, mapping confirmed with the notice levels |

**A limit the user set that is exceeded is danger, everywhere it appears, also on the page of a logged dive. Decided by the
owner (2026-12-14), recorded in [ADR 0094](docs/decisions/0094-exceeded-limit-is-danger.md).** Exceeding a limit is the highest
escalation, so it is danger wherever it shows. The limits a user set (depth 40 m, ppO₂ 1.4 in Settings, Dive limits) can be
near or exceeded by what the dive measured: the **Limits** figure shows warning when near and danger when exceeded. This is a
fact about the user's own setting, **not an assessment finding**. The findings stay as [ADR 0036](docs/decisions/0036-dive-assessment.md)
says: `info`, `note` and `caution` are never danger; `note` and `caution` are warning, with the "Caution" tag on the stronger
one. The ascent-speed bands stay a warm chart scale. Nothing here is safety logic: it is presentation of thresholds the ADRs
already set.

### Contrast and touch targets

Every pair in both themes is listed in [docs/design/contrast.md](docs/design/contrast.md) (generated; text at least 4.5:1,
non-text at least 3:1). Pairs that failed in the first draft and were fixed: category titles `cat-dive`, `cat-gas` and
`cat-gear` in light (4.30, 3.98, 3.73 before; darkened), and the ascent band `asc-1` in light (2.58; darkened). All pass
now. Touch targets: [docs/design/touch-targets.md](docs/design/touch-targets.md) measures every tappable element (chips,
buttons, segments, avatar, back, breadcrumb, navigation, rows) at 44 px on the web and 48 dp on Android, on every screen
and device: all pass. Before this round, chips, buttons and segments were 32 to 40 px in the mockups.

## Decisions

Statuses follow the owner's decisions of 2026-12-13 and 2026-12-14 on [FAH-657](/FAH/issues/FAH-657). **fixed**:
critique against it, do not reopen. **reopened**: the owner asked for a new decision; today's state is a finding.
**open**: undecided; compare options in mockups first. **ADRs change only through the owner**: the owner adopts
[ADR 0093](docs/decisions/0093-one-surface-model-tiles.md) (one surface model; partly supersedes ADR 0064 and 0019) and
[ADR 0094](docs/decisions/0094-exceeded-limit-is-danger.md) (an exceeded user-set limit is danger; amends ADR 0036) by merging
the pull request of FAH-657.

| Decision | Status | Detail | Source |
|---|---|---|---|
| Surface model: one model, tiles with soft shadow; framed sheet rejected | **fixed** | One background per screen; content in tiles (large radius, soft shadow); long text in a single tile at reading width (about 680 px). Supersedes the framed sheet in practice. Recorded in [ADR 0093](docs/decisions/0093-one-surface-model-tiles.md). | [ADR 0093](docs/decisions/0093-one-surface-model-tiles.md) (partly supersedes [ADR 0064](docs/decisions/0064-ui-overhaul.md) and [ADR 0019](docs/decisions/0019-tonal-surfaces.md)) |
| Dive page lead and signature move: summary card first | **fixed** | See [Signature move](#signature-move-approved-by-the-owner-2026-12-14). Profile chart stays under the card with axes, dashed reference line and crosshair readout. | owner, FAH-657 |
| Navigation: five destinations (Home, Logbook, Plan, Places, Gear); bottom bar on phone and Android, icon rail on tablet, sidebar on desktop | **fixed** | As in the mockups. Divers is a segment in Logbook, Dive sites and Dive centres a segment in Places, Settings and the account in the avatar menu (phone) or the sidebar foot (wide). One set across web phone and Android. | `apps/web/src/ui/Shell.tsx`, `DiveHubBottomBar.kt`, [docs/design](docs/design/README.md) |
| Back arrow and rule 12 | **fixed** | Top left on detail and sub-screens; Android top app bar; breadcrumb on wide web. | rule 12 |
| Light and dark equal, following the system | **fixed** | Mockups in both, dark first. | owner, FAH-657 |
| Android: fixed palette, no dynamic colour (Material You) | **fixed** | `Theme.kt` keeps fixed token objects. | [Android design system](docs/spec/design-system-android.md) |
| Settings and logbook screens as mocked up | **fixed** | Grouped settings cards (icon, title, subtitle, chevron); month-grouped logbook list, a table on wide screens. | [docs/design](docs/design/README.md) |
| Settings icon: gear | **fixed** | Lucide's cog (ISC licence, attribution kept in the licence list). Outline, one stroke weight. | [lucide.dev](https://lucide.dev), [ADR 0018](docs/decisions/0018-icons-and-motion.md) |
| Working palette (accent blue for actions, data teal, warning amber, muted category tints, both schemes) | **fixed as the working palette** | Approved as in the mockups (`docs/design/mockup.html`, `:root` and `[data-theme=dark]`). Exact token values and contrast checks (WCAG 2.2 AA) are part of the web redesign. | [docs/design](docs/design/README.md) |
| Typeface | **open** | Poppins today. Render tests first, not yet run: real `tnum` on the shipped Poppins build, and one dive page plus one table in a narrower UI face, at the same widths (phone 390, tablet 820, desktop 1280). Proposed: run them in the first follow-up after this PR merges. | [ADR 0014](docs/decisions/0014-design-system-and-localization.md) |
| Touch targets: 44 px (web, `pointer: coarse`), 48 dp (Android) | **fixed** | Confirmed by the owner (2026-12-14). Applied in the mockups and measured on all screens and devices (446 measurements, all pass; [touch-targets.md](docs/design/touch-targets.md)). Web chips and small buttons are 40 px tall with every pointer (FAH-1060) and get a 44 px target on `pointer: coarse`. | [design system, Touch](docs/spec/design-system.md#type-space-shape), [Android rule 5](docs/spec/design-system-android.md#rules-every-android-screen-follows) |
| Notice levels and status colours: info, good, warning, danger with icon, text and colour; ARIA `status` and `alert` | **fixed** | Levels, tokens, thresholds and contrast in [Status colours and notices](#status-colours-and-notices). Confirmed by the owner (2026-12-14). An exceeded user-set limit is danger everywhere, also on a logged dive: [ADR 0094](docs/decisions/0094-exceeded-limit-is-danger.md). | [design system, Notice](docs/spec/design-system.md#components), [ADR 0032](docs/decisions/0032-mod-and-no-decompression-limits.md), [ADR 0033](docs/decisions/0033-gas-plans-rules-and-groups.md), [ADR 0036](docs/decisions/0036-dive-assessment.md), [ADR 0094](docs/decisions/0094-exceeded-limit-is-danger.md) |
| Android stack (Compose) | **fixed** | Not a design question. | [ADR 0073](docs/decisions/0073-android-app-in-monorepo-kotlin-compose.md) |

Tokens beyond the working palette, components and the remaining screens (Gear, Plan, forms) stay **open** for the
redesign issues; reuse of today's code does not close them.
