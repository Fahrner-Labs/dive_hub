---
title: Android design system
summary: The web design system translated to the native Android client: 4 dp spacing, a Poppins type scale, one comfortable density, surfaces, components, dark theme and touch rules.
status: superseded in part by ADR 0093, ADR 0094 and DESIGN.md
date: 2026-12-22
---

# Android design system

> **Partly superseded.** Where this file contradicts the **Direction** and **Decisions** in
> [DESIGN.md](../../DESIGN.md), or [ADR 0093](../decisions/0093-one-surface-model-tiles.md) (one surface model,
> tiles with soft shadow) and [ADR 0094](../decisions/0094-exceeded-limit-is-danger.md) (an exceeded user-set limit
> is danger), those win. The [Android plan](../design/ANDROID-PLAN.md) decisions and [kit](../design/components.md)
> already fold in several decisions (radii, palette, notice levels, touch targets, Dive title, bottom bar); until
> the Android redesign replaces the rest, the surface and elevation rules below (framed sheet, hairline sections,
> no shadows) are superseded. Current rules and mockups: [DESIGN.md](../../DESIGN.md),
> [docs/design/](../design/README.md) (mockup, [contrast](../design/contrast.md) and
> [touch-target](../design/touch-targets.md) reports).

The Android client is the same product and the same visual identity as the web client, on a phone. This brief
translates [the web design system](design-system.md) into Android and Compose terms; it is binding for every Android
screen. [ADR 0064](../decisions/0064-ui-overhaul.md) fixed the look (framed sheet, ink button, water blue only for
links, focus and data), partly superseded by
[ADR 0093](../decisions/0093-one-surface-model-tiles.md) (one surface model, tiles with soft shadow);
[ADR 0094](../decisions/0094-exceeded-limit-is-danger.md) makes an exceeded user-set limit danger; and
[ADR 0073](../decisions/0073-android-app-in-monorepo-kotlin-compose.md) fixes the stack
(Kotlin, Jetpack Compose, Material 3). Material 3 is the base, not the look: the rules below replace its default
colour, type, shape and density.

Code today: `apps/android/app/src/main/kotlin/dev/divehub/android/ui/Theme.kt` (colour) and `Type.kt` (type).
The token and component work adds `Spacing.kt` (spacing) and `ui/components/` (the shared components); the brief
names them where they are planned. The brand does not change here; the token values follow the approved kit palette
(Q4, K1).

## Direction

**Subject:** a logbook that a family, club or dive centre hosts for itself. Its main job is reading and keeping dive
records: dense numbers, profiles, lists.

**One sheet, the water face and the profile as the signature.** On Android the scrolling content is the white sheet;
the frame is the background behind the top bar and the system bars; the bottom bar is a `card` strip at the edge. Sections are parts of the sheet, not
cards. The depth profile is the one bold element. The diver-down flag is the brand mark. The primary button is ink
(near-black, inverted in the dark); the accent colour means only "link, focus or data". One UI typeface, Poppins
(`DiveHubFont`), with a separate tabular figure role (`DiveHubFigures`, IBM Plex Sans) in the profile table and the
scrub readout (Q8 option C).

> **Superseded by [ADR 0093](../decisions/0093-one-surface-model-tiles.md):** the framed sheet is rejected; see
> [DESIGN.md](../../DESIGN.md) for the one surface model (tiles with soft shadow).

Checked against generic defaults: no Material purple, no default pill-shaped buttons, no identical elevated cards,
no gradients as decoration (only the depth profile), no monospace for data (Poppins figures, right-aligned, except
the figure role), no all-caps labels except the summary card's small-caps figure label (Q5).

## Spacing and density

### The 4 dp grid

All spacing is a step on the same 4 dp grid as the web's `--space-*` scale. The token number is the web token's
number, so a value is found the same way in both codebases.

| Token | dp | Web token | Use |
|---|---|---|---|
| `Spacing.s1` | 4 | `--space-1` | hairline gaps, icon-to-label, tight pairs |
| `Spacing.s2` | 8 | `--space-2` | heading to content, chip gaps, between adjacent targets |
| `Spacing.s3` | 12 | `--space-3` | row vertical padding, control inner padding |
| `Spacing.s4` | 16 | `--space-4` | screen gutter, field gaps, section padding on a phone |
| `Spacing.s5` | 24 | `--space-5` | above a section hairline, dialog and sheet padding, empty states |
| `Spacing.s6` | 32 | `--space-6` | large separation, tablet gutter |
| `Spacing.s7` | 48 | `--space-7` | a page's largest separation, empty-state blocks |

Rules:

- Every padding, margin, gap and spacer comes from `Spacing`; a screen does not use a literal `.dp` for spacing.
- Fixed dimensions that are not spacing — a 24 dp icon, a chart height, a label column — are named constants in
  that component. They are not `Spacing` steps and do not drift into other components.
- The screen gutter is `s4` (16 dp). A dialog or bottom sheet pads `s5` (24 dp). A section puts `s5` above its
  hairline and `s2` between its heading and its content. A row keeps `s3` (12 dp) above and below.
- Content is not squeezed to fit. If a screen needs more room, it pages or scrolls.

**One comfortable density — binding for every Android screen.** There is no compact mode, density setting or
per-screen tightening. List, table and fact rows keep `s3` (12 dp) vertical padding; a screen that wants more rows
pages, scrolls or splits into another screen. This is the web rule from ADR 0019: a logbook is read, not scanned in a
spreadsheet.

## Type

One UI typeface, Poppins (`DiveHubFont`), weights 400, 500 and 600. The web's six sizes are the Android scale. The
profile table's cells and the live scrub readout use the separate figure role (`DiveHubFigures`, IBM Plex Sans 400, 500
and 600) so their digits are tabular (Q8 option C). Every style lives in `DiveHubText`; no screen or component names a
font family. Material's default type scale is not used.

| Role | Size / line | Weight | Use | Material slot |
|---|---|---|---|---|
| `hero` | 32 / 40 sp | 600 | a Dive's headline facts, a screen's one big number | `displaySmall` |
| `title` | 28 / 36 sp | 600 | a screen title where there is no top app bar; an empty-state title | `headlineLarge` |
| `section` | 20 / 28 sp | 600 | a section heading | `titleLarge` |
| `topBarTitle` | 20 / 24 sp | 500 | a top app bar title (kit sheet and approved frames; K4) | none |
| `body` | 16 / 24 sp | 400 | body, inputs, fact values | `bodyLarge` |
| `bodyStrong` | 16 / 24 sp | 500 | a row title, an emphasised value | `titleMedium` |
| `label` | 14 / 20 sp | 500 | buttons, field labels, chips | `labelLarge` |
| `labelCaps` | 12 / 16 sp, 0.06 em | 400 | the summary card's figure labels: uppercase, summary card only (Q5) | none |
| `metaStrong` | 12 / 16 sp | 500 | counts, badges, a short state | `labelMedium` |
| `meta` | 12 / 16 sp | 400 | dates, supporting text, secondary detail | `labelSmall` |
| `figure` | 12 / 16 sp | 400 | profile-table cells in the figure role (`DiveHubFigures`) | none |
| `figureStrong` | 16 / 24 sp | 500 | scrub-readout values in the figure role (`DiveHubFigures`) | none |

Rules:

- Every Material slot is set. `displayLarge` and `displayMedium` alias `hero`; `headlineMedium` and
  `headlineSmall` alias `title` and `section`; `titleSmall` aliases `bodyStrong`; `bodyMedium` aliases `body`;
  `bodySmall` aliases `meta`. No slot falls back to a Material default. Screens use the semantic styles
  (`DiveHubText.*`), not Material slot names. `labelCaps`, `topBarTitle`, `figure` and `figureStrong` are semantic
  roles, not Material slots.
- The sizes are the web's, not Material's defaults: `hero` 32 (not `displaySmall` 36), `title` 28 (not
  `headlineLarge` 32), `section` 20 (not `titleLarge` 22). A screen title is `title`, never a Material slot name.
- Large headings use −0.01em tracking, except `topBarTitle` (the kit sheet's 20 sp / 500 top bar title). Line height belongs to the style; a screen does not override it.
- 700 is not part of the scale. Emphasis is 600 plus size, not a fourth weight. Do not use Poppins Bold for UI
  text.
- Numbers in data (depths, durations, times, counts, temperatures, pressures, SAC and profile samples) line up by
  being end-aligned in their column. Never a monospace font. The profile table's cells and the live scrub readout
  use the figure role (`DiveHubFigures`, IBM Plex Sans), whose digits are tabular by default (Q8 option C). Poppins,
  the UI face, has no tabular (`tnum`) feature in its 400/500/600 builds, so `fontFeatureSettings = "tnum"` is a no-op
  there and there is no tabular helper; elsewhere figures are end-aligned.
- Body text is 16 sp. The smallest UI text is 12 sp (`meta`) and is never used for body text or inputs. This keeps
  the web's floors and keeps German legible.
- Muted is a colour, not a size. A lead sentence stays at `body`; `meta` is for secondary text only.
- Use `sp` for text. Support font scale up to 200% without clipping: a row grows, it does not truncate a label to
  fit.
- **At 150 % and above, text takes the full width instead of keeping a two-column geometry.** A top app bar title
  stacks under its icons, left-aligned to the gutter; a `FactRow` puts its value under its label, start-aligned.
  Below 150 % the Dive title starts after the back arrow, `s2` from the back target, and stays in that place
  between loading and loaded; facts keep their label/value columns.
  The run of text grows instead of breaking inside a word ([ADR 0018](../decisions/0018-icons-and-motion.md),
  2026-11-21 amendment, as amended 2026-12-21).

## Shape and surfaces

### Radius by hierarchy

| Token | dp | Use |
|---|---|---|
| `Radius.sm` | 2 | small marks, the diver-down flag's inner detail, hairline ends |
| `Radius.control` | 12 | buttons, text fields, selects, segmented controls, the profile chart's frame |
| `Radius.box` | 12 | boxes inside the sheet: a notice, attention, an inset block |
| `Radius.tile` | 20 | tiles: the summary card, list rows, a tile on the screen |
| `Radius.sheet` | 16 | the sheet where its corner is visible, dialogs, bottom sheets |
| fully round | 50% | chips, badges, avatars, a floating count pill |

Tiles are 20 dp, notices and controls 12 dp (Q3); 14 dp is not a radius. Material's fully rounded button is replaced
with `Radius.control`; a chip stays a pill because it is a chip.

### Surfaces

Adapted from the web's "one sheet, panels as sections divided by hairlines":

- The app is one sheet on the frame. The scrolling content is `surface`; the frame is `background`. The top app bar
  sits on the frame, not on a second sheet; the bottom bar is a `card` strip with a 1 dp `line` on top.
- A `Section` is a part of the sheet, not a box. It has no card, outline, elevation or horizontal padding of its own.
  It is a heading, its content, and a hairline with `s5` above it, separating it from the section before. The first
  section on a screen has no hairline. The screen's content column owns the `s4` gutter.
- A box inside the sheet is one tone step (`surface-sunken`) with `Radius.box`. Something waiting for the User uses
  `accent-soft` (`Section attention`). Do not nest boxes: a box inside a box is a new section or a plain row.
- Elevation is only for things floating above the page: dialogs, bottom sheets and popovers. Sections, bars and rows
  are flat. Do not use `Card` or `ElevatedCard` for a section.
- On a phone the sheet is edge-to-edge; its 16 dp radius is not drawn on a full-bleed screen. It appears on dialogs,
  bottom sheets and larger windows where the sheet's edge is visible.
- A hairline is 1 dp of `border` and is decorative. Anything that marks a control's boundary uses `border-strong`.
  Never use `border` for a control outline.

> **Superseded by [ADR 0093](../decisions/0093-one-surface-model-tiles.md):** sections are tiles with a soft shadow,
> not hairlines; the framed sheet and "no shadows" no longer hold; see [DESIGN.md](../../DESIGN.md).

## Colour and dark theme

The palette is fixed by ADR 0064 and the approved kit (Q4); this section maps it to Android roles. The web's
`tokens.css` remains the semantic reference; `DiveHubColors` mirrors every kit token the app uses. Dark mode follows
the system and is a near-neutral with a faint cool tint, not navy.

| Role | Light | Dark | Web / kit token |
|---|---|---|---|
| Frame | `#F2F4F6` | `#12171B` | `--color-bg` / `--bg` |
| Sheet | `#FFFFFF` | `#1B2229` | `--color-surface` / `--card` |
| Sunken box | `#F4F7F9` | `#1A1E22` | `--color-surface-sunken` |
| Text | `#141A1F` | `#EAEFF2` | `--color-text` / `--text` |
| Muted text | `#5D6B76` | `#9AA8B3` | `--color-text-muted` / `--muted` |
| Hairline | `#E3E8EC` | `#2A333B` | `--color-border` / `--line` |
| Control border | `#6E8497` | `#7D8E9C` | `--color-border-strong` / `--border-strong` |
| Primary (ink) | `#141A1F` | `#EAEFF2` | `--color-primary` / `--text` |
| On primary / on ink | `#FFFFFF` | `#12171B` | `--color-on-primary` / `--on-ink` |
| Accent | `#1B6FA8` | `#5EAEE0` | `--color-accent` / `--accent` (K0 light) |
| On accent | `#FFFFFF` | `#08141D` | `--color-on-accent` / `--on-accent` |
| Accent soft | `#E1EEF6` | `#14303F` | `--color-accent-soft` |
| Focus | `#1F78B4` | `#5EAEE0` | `--focus` |
| Data | `#2A8F86` | `#4FBDB2` | `--data` (K1) |
| Info | `#3F5A70` | `#AEBDC9` | `--info` |
| Info background | `#EAEFF3` | `#252F38` | `--info-bg` |
| Good / success | `#1F7A4A` | `#5FC58A` | `--good` |
| Good background / success soft | `#E4F4EB` | `#14301F` | `--good-bg` |
| Warning | `#8A5300` | `#F2B44A` | `--warn` |
| Warning background | `#FFF1D6` | `#3A2B10` | `--warn-bg` |
| Warning background (loud) | `#FFD98A` | `#5E4207` | `--warn-bg-loud` |
| Danger | `#B3122B` | `#FF8A97` | `--color-danger` / `--danger` |
| On danger | `#FFFFFF` | `#3D151C` | `--color-on-danger` / `--on-danger` |
| Danger background | `#FDEAED` | `#3D151C` | `--color-danger-soft` / `--danger-bg` |
| Danger background (loud) | `#F9C3CB` | `#661A26` | `--danger-bg-loud` |
| Disabled background | `#E9EDF0` | `#242C33` | `--dis-bg` |
| Disabled text | `#5D6B76` | `#9AA8B3` | `--dis-fg` |
| Pressed overlay | `rgba(0,0,0,.10)` | `rgba(255,255,255,.12)` | `--press` |
| Skeleton | `#E3E8EC` | `#2C363F` | `--skeleton` |
| Scrim | `rgba(10,16,22,.5)` | `rgba(0,0,0,.6)` | `--scrim` |
| Brand flag | `#C8102E` | `#C8102E` | `--color-brand-flag` |
| Tile shadow | `0 1px 2px rgba(16,24,40,.06), 0 8px 24px rgba(16,24,40,.07)` | inset `0 1px 0 rgba(255,255,255,.04)` + `0 10px 28px rgba(0,0,0,.4)` | `--shadow` / `DiveHubColors.tileShadow` |

**The ink button and the accent are different roles.** The web's `--color-primary` is ink (the filled button), and
`--color-accent` is water blue (links, focus, data). The current `Theme.kt` maps Material's `primary` slot to the
accent, which does not match ADR 0064's ink primary. This brief treats that as a role-mapping correction, not a
palette change. In this brief:

- `ColorScheme.primary` / `onPrimary` are the ink button and its text.
- `secondary` / `onSecondary` carry the accent and its text; `primaryContainer` / `secondaryContainer` carry
  `accent-soft` for selected controls.
- Our own components read `DiveHubColors.good`, `.focus`, `.border`, `.data` and the notice tokens. A Material widget
  that would colour a link or a focus ring with `primary` is re-coloured or replaced.
- The brand flag (`tertiary` today) is used only by `BrandMark`, never as a UI accent.

Other rules:

- **Contrast.** The web's measured WCAG 2.2 AA pairs are the gate; the same hex values give the same ratios.
  `ThemeContrastTest` checks every kit pair in both schemes (text at 4.5:1, non-text at 3:1), including the notice,
  disabled and focus pairs; a value change is re-measured there. A new palette step is derived with Adobe Leonardo,
  never invented. The web's `contrast.test.ts` is the model.
- **Mockup palette (Q4).** The Android tokens carry the approved kit sheet's values, with the K0 light accent
  `#1B6FA8`; the palette is `Theme.kt`'s `DiveHubPalette`. The notice tones and backgrounds, data tone, disabled pair,
  focus and tile shadow are `DiveHubColors` tokens (or the matching Material role). The depth ramp and ascent bands
  remain the web's data tokens; the profile line's single data tone is `DiveHubColors.data` (`#2A8F86` / `#4FBDB2`).
- **Dark is not a tint of light.** Use the dark column, including the dark danger (`#FF8A97`), good (`#5FC58A`)
  and accent (`#5EAEE0`). Never use a light-mode hex on a dark surface.
- **Data colours are web tokens, plus the kit's data tone.** The depth ramp is `#8FD3E8` → `#0F5E8C` in the light and
  `#62B6E6` → `#1B4867` in the dark. Ascent by speed is `#9A7400`, `#C2570C`, `#8A2F0A` in the light and
  `#E6C04A`, `#F29A4A`, `#FFB9A3` in the dark. The profile line's single data tone is `DiveHubColors.data`
  (`#2A8F86` / `#4FBDB2`). The logbook's `ProfileSketch` reads `DiveHubColors.depthShallow` / `.depthDeep` and
  `.ascent1`–`.ascent3`; the profile chart's depth ramp and ascent colours move onto these tokens with the chart
  component ([how this brief lands](#how-this-brief-lands)).
- **System bars.** The status bar and navigation bar use the frame colour; icon appearance follows the scheme. The
  app draws edge to edge; the bars' backgrounds may extend under the system bars, content does not.
- **No hardcoded colour.** A `Color(0x…)` outside `Theme.kt` is a bug. A screen reads `MaterialTheme.colorScheme` or
  `DiveHubColors`.
- **No Material default surfaces.** Set the `surfaceContainer*` roles to the sheet and sunken tones and turn off the
  surface tint; a `Card`, `BottomSheet` or dialog must not introduce a third tone.
- **Success has no Material slot.** It is `DiveHubColors.good` (the kit sheet's `--good`), also exposed through
  `successColor()` for existing callers.

## Components

These live in `apps/android/app/src/main/kotlin/dev/divehub/android/ui/components/` once the component work lands;
until then the screens keep their current local composables. A screen then uses these, not a hand-rolled row,
heading or empty state. The table maps each one to the web component it translates.

| Android component | Web counterpart | Rules |
|---|---|---|
| `Section` | `Panel` | A titled section of the sheet: heading, optional action, content. A hairline with `s5` above separates it from the section before. No card, outline or elevation. `attention` paints it with `accent-soft` for something waiting for the User; a single form uses the same section with a narrow content width. An action ends on the column's outer edge while it shares the heading's line, and starts the line below once it wraps; the heading's measured width and the action's 48 dp target decide it. *(Superseded by [ADR 0093](../decisions/0093-one-surface-model-tiles.md): sections are tiles with a soft shadow; see [DESIGN.md](../../DESIGN.md).)* |
| `FactRow` | facts in `PageHeader`, table rows | A label–value line: label in `label` and muted, value in `body` and end-aligned. An edited mark and a note sit under the value in `meta`. Vertical padding `s3`. At 150 % and above the value starts under the label, so neither column has to break inside a word. |
| `DiveRow` | `DiveList` | The logbook's row: title in `bodyStrong`, aligned depth, duration and facts, participant avatars. The whole row is the target; month headings sit above the rows. |
| `EmptyState` | the empty and not-found rule | Says why it is empty and offers the way on. No dead end. Start-aligned as the kit sheet draws it: optional title in `bodyStrong` (a heading), muted `body` message, and one kit `Button` (`Primary` or `Quiet`) below whose visible look (or quiet label) shares the text edge while its 48 dp target and focus ring extend into the gutter. A long primary label wraps at 320 dp and 200% and the button grows. |
| `Button` | `Button` | `Primary` is ink; `Secondary` is the sheet tone with a 1 px `border-strong` outline on the button role, the same `label` type and 40 dp look as the primary (field-like actions use `Secondary`; the old `FieldButton` is replaced); `Quiet` is text-like in the accent label; `Danger` confirms a destructive action. A 12 dp rectangle (`Radius.control`), a 48 dp target and a 40 dp look; `small` is 13 sp / 500 with 12 dp side padding and the same 40 dp look, keeping the 48 dp target; icon 20 dp at start. Pending shows an 18 dp spinner at start (270° arc in the button's content colour) and keeps the label, size and focus; it is never disabled. Focus is a 2 dp `focus` ring with a 2 dp offset; pressing shows ripple, 0.97 scale and the `press` overlay on every variant (kit sheet). Disabled uses `dis-bg` / `dis-fg` at 4.5:1 plus a reason as text where not obvious (Q7). One primary per section. No Material pill. |
| `IconButton` | the icon-only exceptions | Icon-only is the exception, and this brief owns the Android ones: the top app bar's back and ⋮ menu are platform navigation, alongside a dialog's close, a password field's eye and a search field's clear from the ADR 0018 amendments, the logbook's filter action, the settings account row's sign-out, the Dive page's Previous/Next dive controls and edit action (the editor's pencil, from the FAH-501 reversal of the FAH-366 placement), and the live scanner's close and torch actions over the camera. Full accessible names and a 48 dp target. The Dive page keeps `s2` between its Previous/Next chevrons and its Edit pencil; it has no ⋮ (owner decision 2026-12-21), and an unavailable chevron at an end of the list is disabled, muted (`dis-fg`), with its list-neutral state as text ("No previous dive in this list"/"No next dive in this list", ADR 0042). The ⋮ menu opens a bottom sheet where a screen uses it, with the unavailable row disabled and carrying its reason. A selected-filter count sits on the filter action as a `Badge`, never colour alone; it counts the filters the Diver selected, and when a server-only filter cannot be applied offline the sheet's note says the list shows the stored Dives without it. |
| `TextField` | `TextField` | Label, supporting text and error. `body` 16 sp, `Radius.control`, a visible focus ring. No floating-label-only field. |
| `NumberField` | `NumberField` | Numeric keyboard, unit suffix, the UI language's format, value committed on blur. Figures end-aligned. |
| `PasswordField` | `PasswordField` | A field with an eye toggle inside it, a full accessible name and autofill intact. Never a plain password field. |
| `SearchField` | `SearchList` | A search field with a named clear control inside it, results under it, the typed part marked, a status line, and a way on when nothing matches. Picking a row saves. |
| `ChoiceRow` | `Checkbox`, `RadioGroup`, `Switch` | A full-row target with label and supporting text. A switch takes effect at once; a checkbox is a form choice; radios are for up to five fixed options. 48 dp. |
| `FilterChip` | `ToggleChip` | A pill with its count, pressed with a check mark and `selected`, never colour alone. The group wraps; a zero count is not offered unless pressed. |
| `Badge` | `Badge` | A short state: neutral, success or danger. States never use the accent colour. |
| `Avatar` | `Avatar` | Initials in one of three tones that tell people apart and mean nothing. Decorative: the name stands beside it as text. |
| `Notice` | `Notice` | What just happened or what a result means: `info`, `good`, `warning` or `danger`, with an icon shape and colour per level (the icon scales up to 28 dp with the font scale), a text line, an optional tone-coloured title and an accent quiet action at the end of the row. A live region only when it appears or changes while the user is on the page, after a user action or a data change (`status`; danger is the assertive alert), never for a notice already on the loaded page. |
| `Dialog` | `Dialog`, `ConfirmDialog` | `Radius.sheet`, a scrim, focus kept inside, a close button with a name. A destructive action asks first and says what will happen. |
| `BottomSheet` | `ActionMenu` on a phone | Secondary actions in a sheet: 16 dp top corners, 48 dp rows, a hairline, a drag handle. The panel keeps only its main action. The logbook's filter panel is the other use: a heading with wrapped `FilterChip`s, padded `s5`, scrolling when the content is taller than the sheet, with no rows or hairline. |
| `TopAppBar` | the web shell's top bar | 56 dp on the frame tone, flat, no shadow. Title in `topBarTitle` (20 sp / 500; kit sheet and approved frames; the older `section` 600 is replaced); a screen without a top bar uses `title` (28 sp). Back arrow at the start and the trailing ⋮ action slot (`onMenu`, 48 dp, `muted`) with an avatar slot, each opening the screen's bottom sheet (owner decision 2026-12-19: menus are bottom sheets, not dropdowns); 48 dp targets carry the 2 dp `focus` ring and the `press` overlay. The main action does not live here, except the Dive page's edit pencil as a trailing action (ADR 0018, 2026-11-25 amendment). The Dive page's bar (owner decision 2026-12-21, overriding the F1 frame's overflow menu): the title is left-aligned after the back arrow, Previous and Next dive are visible 48 dp ‹ › controls in the trailing actions, then the Edit pencil when the server takes writes, and there is no ⋮; at an end of the list the unavailable arrow is disabled, muted, and says "No previous dive in this list"/"No next dive in this list" as its TalkBack state (list-neutral, ADR 0042); the arrows are absent when the Dive has no list position. At 150 % and above the title stacks under the icons, left-aligned to the gutter (ADR 0018, 2026-11-21 amendment). A stacked title reserves two lines and sits centred in them, so the one line it does not use reads as padding: a Dive with no number is titled by its start date, which wraps on a phone, and the bar must not change height when the title arrives. An empty state without a title (loading is not one: it keeps the slot for its skeleton) has no title row at all, so an error or offline bar ends at its icon row. |
| `BottomBar` | the web shell's bottom bar | The signed-in top-level places (Home, Logbook, Plan today; Settings is pushed from the account menu, Places and Gear join with S8), flat 72 dp `card` bar with a 1 dp `line` on top, no pill, 5-item capable, labels always visible at 11 sp capped at 1.2×; current item in `text` with label weight 600, others `muted`; inset-aware. |
| `Skeleton` | `Skeleton` | Flat bars in the final layout, with the layout reserved while hidden during the 150 ms delay, shown after 150 ms and kept at least 400 ms once shown (Q6), pulsing over 1 600 ms and still with reduced motion. No visible "Loading…": a hidden label and a busy state for TalkBack. Static labels render as real text; content fades in over the bars. Pre-kit screen layouts may size bars to their content's line heights until S1. |
| `ProfileChart` | the depth profile | The one bold element: depth ramp, ascent colours, a text summary and a "profile as a table" view. Scrubbable, with the scrub readout as text. |
| `SyncLine` | the web's live-arrivals and sync rules | A quiet `meta` line for syncing, offline or cached. No badge, connection dot or toast. |
| `BrandMark` | `BrandMark` | The diver-down flag. The mark only; never a UI accent. |
| `Icon` | `Icon` | One set, 24 dp, 2 dp stroke where drawn, beside a visible label except the named exceptions. Decorative icons are hidden from TalkBack. |

The web table's `Form`, `PageHeader`, `Table`, `Disclosure`, `CopyField`, `Select`, `TextArea`, `DateTimeField` and
`ErrorBoundary` have no Android component yet; they are deferred until a screen needs them and are then built from
the primitives above (a form is a `Section` with a narrow content width, a page header is the top app bar or the
screen's `title`, and a table becomes `FactRow`/`DiveRow` lines or a card per row at phone width).

## Rules every Android screen follows

1. **One title per screen.** It is the top app bar's title or the one `Section` heading that names the screen. It
   is marked as a heading for TalkBack. Headings inside a section go one level down.
2. **One sheet, sections not cards.** Sections are separated by hairlines and `s5`; no `Card`, no outline, no
   elevation. A box is one tone step and never nests. *(Superseded by
   [ADR 0093](../decisions/0093-one-surface-model-tiles.md): sections are tiles with a soft shadow; see
   [DESIGN.md](../../DESIGN.md).)*
3. **Tokens only.** Spacing from `Spacing`, type from `DiveHubText`, colour from `DiveHubColors` (or the Material
   role that carries it). No literal `.dp` for spacing, no `TextStyle` left at a Material default, no `Color(0x…)`.
4. **One comfortable density.** Rows keep `s3`; no compact mode and no tightening to fit. Page, scroll or split.
5. **Touch targets are 48 × 48 dp.** A control may look smaller but keeps a 48 dp target; adjacent targets keep
   `s2` (8 dp) between them; a whole row that opens a detail is one target. The top app bar's back and ⋮ menu are
   platform navigation; the Dive page's Previous/Next chevrons sit in its trailing actions and keep `s2` before the
   edit pencil.
6. **One main action per section.** The rest go behind an overflow menu or a bottom sheet. A destructive action is
   never the primary action of a section.
7. **States are designed.** A screen that loads data shows skeleton bars in the final layout, not a centred
   spinner; a determinate background sync may keep a progress indicator. An empty or not-found screen says why and
   offers the way on; an error says what happened and what to do.
8. **Destructive actions ask first.** Split, revoke, disable, sign out everywhere and demoting yourself use a
   confirmation that says what will happen. An easily undone action offers Undo instead.
9. **Dark mode follows the system.** There is no separate dark layout and no in-app theme switch. Both schemes are
   checked for every screen.
10. **Text scales to 200%.** Use `sp`; let rows and headings grow; never fix a text container's height or truncate a
    label to fit.
11. **Everything works at 320 dp wide.** No horizontal scroll. Long names, e-mail addresses and device serials wrap
    or truncate with the full value reachable in the detail. Test 320, 360, 390 and 412 dp.
12. **TalkBack is part of the screen.** Every control has a name, role and state; a field has its label and hint; a
    notice that appears or changes while the User is on the page, after a user action or a data change, is announced
    (danger as an alert), one already on the loaded page is not; a heading is a heading; decorative art is hidden.

## Touch and phone rules

The web's Touch section is the model, adapted to Android:

- **Safe areas.** Draw edge to edge, then pad content with `WindowInsets.safeDrawing` for the bars and the cutout,
  and `imePadding()` on a form. No text or control sits under the status bar, a notch or the gesture bar. A background
  may extend under a bar; content may not.
- **Keyboard.** A form scrolls the focused field above the keyboard. Set `KeyboardOptions` for the field's type
  (number, decimal, e-mail, password) and its `imeAction` (Next, Done, Search, Send). A field is never hidden behind
  the keyboard, and editable text is never below `body` 16 sp.
- **Back.** The system back gesture and predictive back work. A top bar's back arrow is named "Back" and does what
  the system back does. Unsaved edits use the leave guard, not a surprise confirmation on every back.
- **Reach.** The main action sits in the bottom half of the screen or in the bottom bar, within a thumb's reach. The
  top bar holds the title and navigation, not the main action. A destructive action sits at the bottom of its sheet.
- **Scrolling.** One vertical scroll per screen; the logbook keeps pull-to-refresh. No nested vertical scroll. The
  content scrolls beneath the bars and is padded by the insets, so no content is obscured.
- **No hover, no tooltip.** Press feedback is immediate (ripple or pressed state); information is text, never a
  long-press tooltip. Control labels do not select on a long press; content text stays selectable.
- **Motion.** Platform transitions, 120–200 ms, only where they explain where something came from. Respect the
  system's reduced-motion setting; no essential information depends on motion. Pages, rows, the profile and focus
  never animate.
- **Hardware.** Touch feel, the keyboard, insets and predictive back are checked on a real phone. Emulation does not
  show them.

## Writing, localization and units

The web brief's [Writing](design-system.md#writing), [Localization](design-system.md#localization) and
[Units](design-system.md#units) sections are binding for the Android client too. In addition:

- Every user-facing string is an Android string resource (`res/values/strings.xml`, `values-de/strings.xml`); no
  hardcoded user text in a composable. German uses informal **du**.
- API refusals are shown by their `code`, translated under `errors.*`, `import.reason.*` and `import.errorCode.*`.
- Dates, numbers and units come from the shared formatting code, not from `String.format` in a screen. The unit
  system is the User's preference; unset follows the region.
- A button says what happens; the result uses the same verb. Sentence case. Errors say what happened and what to
  do, and do not apologize.

## Accessibility baseline

WCAG 2.2 AA, as on the web, plus the Android platform rules:

- Visible focus on everything interactive, with a `focus`-coloured indicator on both schemes.
- 48 × 48 dp touch targets; 200% font scale; no sideways scroll at 320 dp.
- TalkBack names, roles and states on every control; headings marked; errors and notices that appear or change while
  the User is on the page announced; decorative icons hidden.
- Contrast measured for both schemes; control boundaries at least 3:1.
- Reduced motion respected; nothing moves that carries meaning.

## Checking the look

Roborazzi goldens are the regression floor, not the design review. For every Android UI change:

- Update only the affected goldens, never bulk re-record. Re-record after an intended visual change is the
  sanctioned flow (`apps/android/README.md`).
- Put the updated goldens through a Design Consultant critique before the PR, as the Android design-critique gate
  requires.
- Check every screen at 320, 360, 390 and 412 dp, in light and dark, in English and German, with crowded data (long
  names and e-mail addresses) and at 200% font scale.
- Check touch, the keyboard, insets and back on a real phone before calling it done.

## How this brief lands

This is a specification, not a big-bang rewrite. The Android code moves onto it as its screens are touched:

- `Theme.kt`: the ink `primary`, the accent as its own role, the border, success and surface-container roles, the data
  colours, and no hardcoded colour outside the file.
- `Type.kt`: the scale above and every Material slot set.
- `Spacing.kt`: `s1`…`s7` on the 4 dp grid.
- `ui/components/`: `Section`, `FactRow`, `DiveRow`, `EmptyState` first, then the other components as a screen
  needs them.
- Existing screens: replace hardcoded `dp` with `Spacing`, Material default text with `DiveHubText`, and direct
  colours with the token roles, as each screen is redesigned or next touched. The logbook's `ProfileSketch` depth
  gradient and ascent colours move onto the depth and ascent tokens in the same pass, before or with the ink
  `primary` remap.
- No new UI library, no change to the brand, and no ADR: ADR 0064 and ADR 0073 already govern this work; the
  palette values are the approved kit's (Q4, K1).

> **Partly superseded:** [ADR 0093](../decisions/0093-one-surface-model-tiles.md),
> [ADR 0094](../decisions/0094-exceeded-limit-is-danger.md) and [DESIGN.md](../../DESIGN.md) now govern the surface
> model, status colours and notices; the Android plan and kit record what has already landed.
