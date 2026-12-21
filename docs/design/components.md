---
title: Android component kit
summary: The shared components for the Android app with name in code, values, today's Android composable and the web counterpart (FAH-746, proposal for approval).
status: draft
date: 2026-12-19
---

# Android component kit

Proposal for the kit that every Android screen uses ([plan](ANDROID-PLAN.md), [states](states.md), [icons](icons.md),
[register](screens.md)). Values come from the approved mockup ([`mockup.html`](mockup.html), CSS read on 2026-12-19:
*measured*) where it draws the component, and from [design-system-android.md](../spec/design-system-android.md) where it
does not (*spec*). Where the two differ the row says so and the difference is a [question](ANDROID-PLAN.md#open-questions-and-requests);
the mockup is the owner-approved source, the spec is older (2026-11-21).

**Naming.** "Name in code" is the proposed Kotlin name in `ui/components/` (package `dev.divehub.android.ui.components`).
"Today" is the existing composable, or `none`. Web counterparts are in `apps/web/src/ui/`. Colour tokens use the
`DiveHubColors` / `MaterialTheme.colorScheme` names that exist today; a token the mockup needs and the app lacks is marked `new token`.
Touch targets are 48 × 48 dp everywhere (fixed decision); adjacent targets keep 8 dp.

**The kit sheet (K0, [FAH-751](/FAH/issues/FAH-751), [`FAH-751/mockup.html`](FAH-751/mockup.html))** draws every component below in all
states, light and dark, English and German, font scale 1.0× and 2.0×, with the contrast and touch-target report. It fills the
rows the mockup left undrawn (text field, dialog, bottom sheet, checkbox and radio, skeleton, badge, avatar menu, button states).
Values marked *kit sheet* below are what it draws: a **proposal until the owner approves the sheet** (question card on FAH-751).

## Components

| # | Name in code | Values | Today (Android) | Web counterpart | Source of the values |
|---|---|---|---|---|---|
| 1 | `DiveHubIcon` (+ icon set, [icons.md](icons.md)) | 24 dp box; outline, round caps and joins; Lucide, stroke **2.0** (ADR 0018; owner 2026-12-19; the mockup drew 1.75, see "Changed from the mockup"); `currentColor`; decorative → hidden from TalkBack | `DiveHubIcon` (`ui/components/DiveHubIcon.kt`) + 39 Lucide 1.51.0 stroke-2 drawables (`res/drawable/ic_*.xml`); Material drawables and `Icons.Filled.*`/`Icons.AutoMirrored.Filled.*` removed, `material-icons-core` dropped (K2) | `Icon.tsx` (Lucide, names by meaning) | owner decision 2026-12-19 (Lucide, stroke 2, as in NomadTrack); [icons.md](icons.md) |
| 2 | `Button` (`Primary`, `Secondary`, `Quiet`, `Danger`; `small`) | **12 dp rectangle** (`Radius.control`; owner 2026-12-19, as in NomadTrack; not the mockup's pill, not the older spec's 8 dp); label 14 sp / 500 (`label`), `small` 13 sp / 500 with 12 dp side padding (narrower, same 40 dp look and 48 dp target); **one loud button per screen** (the primary; secondary and quiet are not loud); 48 dp target, 40 dp look; icon 20 dp at start. Colours: primary ink fill + `on-ink` label (decided (owner), card confirmation pending, owner via chat 2026-12-19; accent fill drawn as the alternative), secondary transparent with 1 px `border-strong` outline, quiet `accent` label, danger `danger` fill + `on-danger` label for destructive confirmation only. Pressed: ripple + scale 0.97 over 120 ms + `press` overlay; focus: 2 dp `focus` ring, 2 dp offset; disabled: `dis-bg` fill / `dis-fg` text (4.5:1), secondary transparent with 1 px `dis-fg` outline, quiet transparent, and a reason as text where not obvious; pending: spinner at start (18 dp, 270° arc in the button's content colour), label kept, size and focus kept, never disabled | `Button` (`ui/components/Button.kt`) with the four variants, `small`, icon, disclosure, pending state, focus ring and disabled reason; old `InkButton`, `SecondaryButton`, `FieldButton`, `DangerButton`, `QuietButton` and `DiveHubApp.kt` `PrimaryButton` removed (K3). 30 raw `TextButton` call sites in screens remain for a follow-up | `Button.tsx` | owner answer to Q1; mockup `.btn` (pill) is **changed**, see below |
| 3 | `DiveHubTopBar` (header) | Height **56 dp**; transparent on the screen background (no second sheet); title **500** 20 sp (mockup) vs 600 / `section` (spec); back arrow top left, target 48 dp (mockup draws 44 → 48 on Android); trailing ⋮ action menu 48 dp, `muted`; no shadow. Stacked title at ≥150 % font scale (spec) | `DiveHubTopBar.kt` (216 lines) | `Shell.tsx` top bar, `BackLink` | mockup `.appbar`; spec |
| 4 | `DiveHubBottomBar` | **72 dp**, fixed at the edge, not floating; tile tone `card` + 1 px `line` on top; 5 items, icon 22 dp, label 11 sp always visible; current = `text` colour, **label weight 600, icon stroke 2.0 like every icon** (decided (owner), card confirmation pending; option B stroke 2.5 drawn and rejected), **no pill indicator**; label scales with font size up to **1.2×** (decided (owner), card confirmation pending); the full name stays available to TalkBack; **check the cap on the device at 2.0× in the first device pass (D1)**; others `muted`. Item target ≥ 48 dp. Inset-aware (edge-to-edge) | `DiveHubBottomBar` (`ui/navigation/DiveHubBottomBar.kt`): custom flat bar, 72 dp, card tone + 1 dp `line` on top, no pill, Lucide icons via `DiveHubIcon` at stroke 2.0, 5-item capable with today's 3 destinations (Logbook, Tools, Settings; Q10), selected label weight 600 in `text`, others `muted`, edge-to-edge navigation-bar inset; replaces Material `NavigationBar`; goldens `bottom_bar_*` (light and dark, five-item layout, focus ring, 320 dp 2.0× German, scrolled 1.0×/2.0×; K5) | `Shell.tsx` (bottom bar below 64 rem) | mockup `nav` |
| 5 | `Tile` (surface) | Radius **20 dp** (`Radius.tile`, Q3 decided), padding 16 dp, `card` tone, soft shadow token `DiveHubColors.tileShadow` (`0 1 2 rgba(16,24,40,.06), 0 8 24 rgba(16,24,40,.07)`; dark: inset 1 px white 4 % + `0 10 28 rgba(0,0,0,.4)`), 14 dp between tiles, screen padding 12–14 dp; no nesting; rows inside divided by a 1 px `line` | `Section` (flat, hairline; **not** a tile); ToolsScreen `Card` (12 dp radius, sunken) | `Panel` | mockup `[data-surface=tiles] .card`; ADR 0093; K1 token |
| 6 | `SummaryCard` (four figures, signature) | One tile; 4 figures in a 2 × 2 grid; label = **small caps**: `labelCaps` 12 sp, uppercase, letter-spacing 0.06 em, `muted`; value `hero`-like big number with `unit` small; deco status is the loud element when near | none | facts in `PageHeader` | mockup `.fig4`, `.label`; Q5 decided: uppercase, letter-spaced, 12 sp, summary card only; K1 type role |
| 7 | `TextField`, `NumberField`, `PasswordField`, `SearchField` | Label above (13 sp / 500), `body` 16 sp, **radius 12 dp** (`Radius.control`, as the mockup's `.input`; spec said 8), 1.5 px `border-strong` (≥ 3:1), focus = `focus` border + 2 dp ring, error = `danger` border + icon + text below (`aria-invalid`), disabled = `dis-bg` + reason as help text, height ≥ 48 dp; number field has a unit suffix, password an eye toggle (48 dp), search a leading icon, a clear button and a spinner while searching (*kit sheet*) | `TextField`, `NumberField`, `PasswordField`, `SearchField` (`ui/components/Fields.kt`) with previews and goldens (K8); Material `OutlinedTextField` (9 call sites in screens) and the local `NumberField` (`ToolsScreen.kt:421`) / `PasswordField` (`DiveHubApp.kt:610`) remain for the S tickets | `TextField.tsx`, `Fields.tsx`, `SearchList.tsx` | mockup `.input`; kit sheet |
| 8 | `Dialog` | Radius 16 dp, padding 24 dp, scrim, title 18 sp / 500 with a named close button, buttons end-aligned (quiet cancel, danger or primary confirm), stacked when they do not fit with the quiet label aligned to the confirm edge; long body scrolls while title, error and actions stay visible; destructive confirm says what happens; confirm pending shows the spinner, error stays in the dialog as a danger notice (*kit sheet*; radius 16 and padding 24 stay *spec*) | `Dialog` (`ui/components/Dialog.kt`) with previews and goldens (K8); Material `AlertDialog` (8 call sites in screens) remains for the S tickets | `Overlay.tsx` (`Dialog`, `ConfirmDialog`) | spec |
| 9 | `BottomSheet` | 16 dp top radius, drag handle, 48 dp rows, padding 24 dp, scrim; search sheet shows a status line and the way on when nothing matches; loading = skeleton rows (*kit sheet*); also holds the account menu (A-09: header block, Settings, Sign out; *FAH-765*) and the Dive page menu (Previous and Next dive; owner decision 2026-12-19) | `BottomSheet` and `BottomSheetRow` (`ui/components/BottomSheet.kt`) with previews and goldens (K8); Material `ModalBottomSheet` (4 call sites in screens) remains for the S tickets | `Menu.tsx` (`ActionMenu` on a phone) | spec |
| 10 | `Notice` (`Info`, `Good`, `Warning`, `Danger`) | Radius **12 dp** (`Radius.box`, Q3 decided); padding 10 × 12; icon 20 dp **shape per level** (circle-i, circle-check, triangle, octagon-!), scaling with the font scale up to 28 dp at large text; text, with optional tone-coloured title and an accent quiet action at the end of the row (48 dp target, same row so it adds no stacked height; K7 design critique); fill `*-bg` (loud fill `*-bg-loud` on warning/danger for the one loud element; `loud` changes only the fill, keeping the 20 dp icon and the `bodyStrong`/`body` roles instead of the mockup's 26 dp/17 px loud specimen, a K7 deviation) from the K1 notice-background tokens; colours per the notice table in DESIGN.md; live region only when a notice appears or changes while the User is on the page, after a user action or a data change (`status`, danger `alert`; `announce = true`), never for one already on the loaded page | `Notice` (`ui/components/Notice.kt`, K7): four levels, icon shape and fill per level, font-scaled icon, loud fill on warning/danger, optional title and trailing action, live region only with `announce`; used by the Tools screens and `WriteQueueLine` | `Layout.tsx` `Notice` | DESIGN.md "Status colours and notices" (fixed); mockup `.loud`, `notices` frame; K1 tokens; K7 |
| 11 | `FilterChip` / `Segment` (chips, segmented control) | Chip: pill, 1 px `line`, `muted` text 13 sp, 16 dp side padding (kit sheet; original mockup 6 × 12), 48 dp target; selected = `accent` border + text **and a check mark** (never colour alone); optional count in 12 sp meta. Segment: pill, 1 px `line`, 3 dp inner padding, 48 dp options, selected = solid `accent` + `on-accent`, 13 sp | `FilterChip` and `Segment` (`ui/components/Chip.kt`, K6b): 48 dp target, 16 dp sides, 16 dp check, press overlay and 2 dp focus ring; chip disabled `dis-bg` / `dis-fg`, count in the label; segment is a `selectableGroup` of `Tab` options with 14 dp side padding. Goldens `chips_states_light/dark.png`, `chips_narrow_2x_de_light.png`. Material `FilterChip` (12 call sites) and `EditChip` (`DiveEditScreen.kt:1402`) stay until S1 | `Chip.tsx` (`ToggleChip`) | mockup `.chip`, `.seg`; kit sheet |
| 12 | `ListRow` (`DiveRow`, `SettingsRow`, `FactRow`) | Row padding 12 dp vertical, gap 12 dp, 1 px `line` between rows inside a tile. `DiveRow`: title 500, meta 12 sp `muted`, right: depth big (500) + unit, duration meta; whole row = target. `SettingsRow`: leading icon 22 dp `muted`, title + subtitle, chevron 18 dp `muted`; group = one tile with a heading | `DiveRow`, `FactRow` (`components/`), settings `Action` (`SettingsScreen.kt:448`, no icon) | `DiveList` (Layout), `Table` | mockup `.mrow`, `.setrow`; spec |
| 13 | `Switch` | 44 × 26 dp track, 3 dp inset; **on** = `accent` track + 20 dp `on-accent` thumb; **off** = 2 px `border-strong` outline + 16 dp thumb (shape differs, never colour alone); disabled = `dis-fg` outline; the switch itself is a 52 × 48 dp target (*kit sheet*) | `Switch` (`ui/components/Switch.kt`, K6b): 52 × 48 dp target, 44 × 26 dp track, on/off thumbs, 8 dp press halo, inset 2 dp focus ring, disabled `dis-fg`; failed change shown with the kit `Notice` in the specimen; goldens `switch_states_light/dark.png`, `switch_narrow_2x_de_light.png`. No screen call site yet; `ChoiceRow` planned | `Choice.tsx` | mockup `.switch`; kit sheet |
| 14 | `Badge`, `Avatar` | Avatar 34 dp, circle, 1 px `line`, `card` tone, 12 sp / 500 initials `muted`, capped at 1.2× font scale; F1 stack variant 26 dp (up to three, then +N; 3 dp overlap with a 2 dp page-background separator, initials capped at 1.2×), decorative; F2 account-menu target 48 dp around the 34 dp circle. Badge: short state, pill, 1 px `line` and 11 sp / 500 neutral text, success/danger tint, optional 12 dp icon, never accent | `Badge`, `Avatar`, `AvatarStack` and `AvatarButton` (`ui/components/Badge.kt`, `Avatar.kt`, K6b): neutral/success/danger badge with optional icon; 34 dp decorative avatar, 26 dp overlapping stack with 2 dp background separator and `+N`, 48 dp avatar button with press overlay and inset 2 dp focus ring; goldens `badge_avatar_light/dark.png`, `badge_avatar_narrow_2x_de_light.png`. `AvatarCircle` (`LogbookScreen.kt:832`) and Material `Badge` on the filter action stay until S1. The kit sheet draws one `card` avatar tone, replacing the older spec's three tones (recorded deviation) | `Avatar.tsx`, `Layout.tsx` `Badge` | mockup `.avatar`; kit sheet; F1, F2 |
| 15 | `ProfileChart` (signature) | Tile; **single data tone** (not the accent), flat low-opacity fill, axes with labels, dashed reference line (limit or average), crosshair readout in big-number style, text summary + "profile as a table"; ascent bands warm (`ascent-1..3`), never danger red; scrubbable on Android | `ProfileChart`, `ProfileTable`, `ScrubReadout` in `DiveDetailScreen.kt` (local); `ProfileSketch.kt` for logbook rows. Fill = depth gradient (old) | uPlot chart in the web dive page | DESIGN.md signature move; mockup `profile()` |
| 16 | `Skeleton` | Flat bars in the final layout, **delay 150 ms** and **minimum display 400 ms** once shown (Q6), pulse 1 600 ms, static with reduced motion, hidden "Loading…" label and busy state; static labels render as real text; bar 12 dp in `DiveHubColors.skeleton` | `Skeleton` (`ui/components/Skeleton.kt`, K6c) with `SkeletonBar`, `rememberSkeletonVisible`, `rememberSkeletonAlpha`, `rememberReducedMotion`, `SkeletonDelayMs = 150`, `SkeletonMinimumMs = 400`; pre-kit screen layouts use `SkeletonBar` with the shared delay and pulse but keep their own shapes until rebuilt in S1: Dive detail's loading blocks take its content line heights rather than the 12 dp bar | `Skeleton.tsx` | Q6 decided; kit sheet K0; spec |
| 17 | `EmptyState` | Says why, names the next action; optional title in `bodyStrong` (heading), message in `body` muted, start-aligned as the kit sheet's empty block; one kit `Button` (`Primary` or `Quiet`, caller-supplied), its visible look or quiet label on the same edge while the 48 dp target and focus ring extend into the gutter | `EmptyState` (`ui/components/EmptyState.kt`, K6c) | `Layout.tsx` `NotFoundPage` and empty rule | kit sheet K0 (compact block mapped to the Android scale); spec; F1 frames |
| 18 | `SyncLine` | Quiet `meta` line: syncing, offline, cached; no badge or toast | `SyncLine.kt` | live-arrivals rule | spec |
| 19 | `BrandMark` | The diver-down flag `#c8102e`, 22 dp in the mockup's brand lockup; mark only | `ic_launcher_foreground`, `ic_splash_mark` (no composable named `BrandMark`) | `BrandMark` | mockup `.brand` |

## Changed from the mockup (`docs/design/mockup.html`)

Each deviation from the approved mockup, with the reason, to be carried as `kitChanges` in the kit sheet (K0). Owner decisions
of 2026-12-19, relayed by Iris from chat and confirmed by the owner on the approval card.

| Kit value | Mockup | Kit | Because |
|---|---|---|---|
| Button radius | 999 dp (pill) | 12 dp rectangle | the two apps (Dive Hub, NomadTrack) share one product family and one button decision; the older spec's 8 dp is also replaced |
| Loud buttons | solid and outline accent buttons side by side | one loud button per screen | same decision as NomadTrack |
| Icon drawings | 26 hand-drawn symbols | Lucide | ADR 0018; the mockup's symbols are not a library ([icons.md](icons.md)) |
| Icon stroke | 1.75 (selected bar item 2.25) | 2.0 | ADR 0018 as written, no ADR change |
| Selected bar item | stroke 2.25, label 500 | stroke 2.0, label 600 and `text` colour (**decided (owner), card confirmation pending**; option B, stroke 2.5, rejected) | one stroke weight everywhere (DESIGN.md, ADR 0018); the label carries the mark. K0 decision 1 of 2 |
| Primary button fill | `accent` fill (solid) | ink (`text` fill, `on-ink` label) (**decided (owner), card confirmation pending**); accent stays for links, focus, selected states and data | the accent means "click" on chips, segments, switches and links; a second accent object that is also the loudest button reads as a selected state. K0 decision 2 of 2 (alternative B drawn) |
| Light accent (token) | `#1f78b4` (4.32:1 on `bg`) | `#1b6fa8` (**decided (owner), card confirmation pending**; K1 re-measures) (4.9:1 on `bg`, 5.4:1 on `card`) | text in accent (quiet button, link, selected chip) on the page background fails 4.5:1; Q4 lets K1 re-measure |

Decided and landed in K1 (tokens): tile radius 20 dp and notice radius 12 dp (Q3), the mockup's palette values with the
contrast test in both themes (Q4), and the uppercase letter-spaced 12 sp label on the summary card only (Q5). Skeleton
delay (Q6) landed with `Skeleton` (K6c) and disabled contrast (Q7) with `Button` (K3).

## Added or changed by the F1 frames (Logbook and Dive detail, [FAH-764](/FAH/issues/FAH-764), proposal until the owner approves the frames)

Drawn in [`FAH-764/mockup.html`](FAH-764/mockup.html); each row is a kit row used in a new way, not a new look.

| Kit row | What F1 adds | Because |
|---|---|---|
| 6 `SummaryCard` | The loud limit notice spans the full card width under the figures (near = warning loud, over = danger loud); within limits is a calm check line, not loud. Columns drop to one at font scale 2.0 (`minmax(150 dp x scale, 1fr)`). Logbook uses the same card with four totals (dives, under water, deepest, last dive). Until the client has the user's limits ([FAH-800](/FAH/issues/FAH-800)) the fourth dive figure is average depth | signature move; a half-width loud notice would squeeze at 2.0 and in German |
| 12 `ListRow` (`DiveRow`) | Second line under the title row: depth profile sketch (data tone, flat low-opacity fill, no gradient) and a participant stack; depth and duration wrap under the title at large font scale | the app's row today has both; the sketch loses the depth gradient |
| 14 `Avatar` | Stack variant 26 dp (up to three, then +N), decorative | recorded in the F1 `kitChanges` |
| 9 `BottomSheet` (filters) | Sheet gets a result line (`3 of 142 dives`, polite), a quiet "Clear all" and one primary "Show N dives" that closes it; chips with count 0 are not offered | immediate filtering stays; the explicit close is new |
| 15 `ProfileChart` | Reference line is the limit when known (muted, warning when near, danger when over), else the average; surface breaks are a shaded band plus a row; scrub readout and table use the figure face (Plex, tabular) | owner decision C; DESIGN.md signature move |
| 11 `FilterChip` | Applied filters also show as selected chips above the summary | the badge alone does not say which filters apply |
| new `ProgressBar` | 6 dp track, ink fill, text with the count ("40 of 142"); only for the first sync | long measurable job rule |
| 3 `DiveHubTopBar` (dive) | Edit (pencil) and a ⋮ menu holding Previous and Next dive (unavailable one disabled with its reason) | today's neighbour actions would be four icons at 2.0 |

## Used by the F2 frames (FAH-765)

[FAH-765/mockup.html](FAH-765/mockup.html) draws rows 3, 4, 7, 8, 10, 12, 14 and 16 in Settings, the account menu, its dialogs and Dive limits.
No kit value changed. Additions that are not new components: `SettingsRow` group headings are sentence case 13 sp / 500 `muted` above each tile
(not the uppercase label, which stays on the summary card); `Avatar` is the target of the account menu (48 dp target around the 34 dp circle, initials at most 1.2x font scale);
the account menu is a Material dropdown (`DropdownMenu`) styled as a 12 dp `card` surface with a 48 dp row target; `NumberField` carries its unit as a suffix.


No kit component names a font. `fontFamily` / `FontFamily(` occur only in `ui/Type.kt`: the UI token is `DiveHubFont`
(Poppins 400/500/600), the separate figure role is `DiveHubFigures` (IBM Plex Sans 400/500/600, used only by
`DiveHubText.figure` in the profile table and `DiveHubText.figureStrong` in the scrub readout, option C). The summary
card's small-caps label role is `DiveHubText.labelCaps`. On the web the literal is only in `design/tokens.css:46`
(`--font-sans`). The rule (one token, a separate figure role for option C, a gate row) is in the
[plan](ANDROID-PLAN.md#typeface-token-rule).

## Raw platform components the gate would flag

Material components that have a kit row above and are used directly in screens today (counts from `grep` outside
`ui/components/`, 2026-12-19): `OutlinedTextField` 9, `FilterChip` 12, `AlertDialog` 8, `ModalBottomSheet` 4, `RadioButton` 3,
`Checkbox` 1, `IconButton` 10, `TextButton` 30, `CircularProgressIndicator` 9,
`HorizontalDivider` 13, `Surface` 11. K3 removed the three raw `Button` calls; K5 removed the raw `NavigationBar`
call; the 30 `TextButton` calls remain for a follow-up. K8 added the kit field family, `Dialog` and `BottomSheet`; the `OutlinedTextField`, `AlertDialog` and `ModalBottomSheet` call sites remain for the screens' S tickets. Some of these are inside local wrappers that become kit components, so the count is an upper bound; the gate
ticket works from the real baseline.

## Not in the kit yet (deferred, as in the spec)

Select, date-time field, disclosure, table (becomes `ListRow` lines or a tile per row at phone width), copy field, error
boundary. They are built from the rows above when a screen needs them.
