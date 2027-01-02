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

**Layout shift.** Controls (segment, tab, chips, top bar) are fixed anchors: they never move when the content or the loading state changes, conditional elements sit below them, and a placeholder is the real component with placeholder content. The Edit slot held in row 3 is the first case. Rule: [states.md](states.md#layout-shift-controls-are-fixed-anchors).

## Components

| # | Name in code | Values | Today (Android) | Web counterpart | Source of the values |
|---|---|---|---|---|---|
| 1 | `DiveHubIcon` (+ icon set, [icons.md](icons.md)) | 24 dp box; outline, round caps and joins; Lucide, stroke **2.0** (ADR 0018; owner 2026-12-19; the mockup drew 1.75, see "Changed from the mockup"); `currentColor`; decorative → hidden from TalkBack | `DiveHubIcon` (`ui/components/DiveHubIcon.kt`) + 53 Lucide 1.51.0 stroke-2 drawables (`res/drawable/ic_*.xml`); Material drawables and `Icons.Filled.*`/`Icons.AutoMirrored.Filled.*` removed, `material-icons-core` dropped (K2) | `Icon.tsx` (Lucide, names by meaning; `logbook` = `Book`, `more` = `EllipsisVertical`, `download` = `Download`, FAH-1060) | owner decision 2026-12-19 (Lucide, stroke 2, as in NomadTrack); [icons.md](icons.md) |
| 2 | `Button` (`Primary`, `Secondary`, `Quiet`, `Danger`; `small`) | **12 dp rectangle** (`Radius.control`; owner 2026-12-19, as in NomadTrack; not the mockup's pill, not the older spec's 8 dp); label 14 sp / 500 (`label`), `small` 13 sp / 500 with 12 dp side padding (narrower, same 40 dp look and 48 dp target); **one loud button per screen** (the primary; secondary and quiet are not loud); 48 dp target, 40 dp look; icon 20 dp at start; a quiet action inside a `Notice`'s actions row sits flush with no horizontal content padding (`LocalQuietActionFlush`, F7/FAH-790). Colours: primary ink fill + `on-ink` label (decided (owner), card confirmation pending, owner via chat 2026-12-19; accent fill drawn as the alternative), secondary transparent with 1 px `border-strong` outline, quiet `accent` label, danger `danger` fill + `on-danger` label for destructive confirmation only. Pressed: ripple + scale 0.97 over 120 ms + `press` overlay; focus: 2 dp `focus` ring, 2 dp offset; disabled: `dis-bg` fill / `dis-fg` text (4.5:1), secondary transparent with 1 px `dis-fg` outline, quiet transparent, and a reason as text where not obvious (at most two lines, using the row's width in a compact row; the quiet reason aligns to its label, and wrapped quiet labels start-align); pending: spinner at start (18 dp, 270° arc in the button's content colour, still with reduced motion), label kept, size and focus kept, never disabled | `Button` (`ui/components/Button.kt`) with the four variants, `small`, icon, disclosure, pending state, focus ring and disabled reason, plus edge alignment: `LocalButtonStartEdge` (an empty state's action) and `LocalButtonEndEdge` with it (a full-width action spans the column's start and end edges) move the visible look onto the parent's edges while the 48 dp target and focus ring extend outside; FAH-913 uses the pair for the Tools store error's Try again under its danger notice; no kit value changed; old `InkButton`, `SecondaryButton`, `FieldButton`, `DangerButton`, `QuietButton` and `DiveHubApp.kt` `PrimaryButton` removed (K3). 0 raw `TextButton` call sites remain in screens after S4b, S5a and S5b (FAH-776 removed the six in Settings; S6a removed the three in `DiveHubApp.kt`; S6b removed the five in `PendingWarningDialog.kt`; S4b removed the five in `DiveEditScreen.kt`; S5b removed the two in Loadings and the Plan index; S5a removed the five in `GasPlanScreen.kt` and four in `LeadEstimateScreen.kt`) | `Button.tsx`: 12 px rectangle; `small` 40 px tall with a mouse too, 44 px target on `pointer: coarse` (FAH-1060); at most one primary per screen, a dialog or sheet is its own screen (FAH-1064); disabled = `--color-disabled-bg` / `--color-disabled-fg` as in the kit, no opacity (FAH-1061); `disabledReason` shows the reason as muted text beside the button, 2 lines at most, `aria-describedby`, only while disabled (FAH-1065) | owner answer to Q1; mockup `.btn` (pill) is **changed**, see below |
| 3 | `DiveHubTopBar` (header) | Height **56 dp**; transparent on the screen background (frame tone, no second sheet, no shadow); title **20 sp / 500** (`DiveHubText.topBarTitle`, kit sheet and approved frames; the spec's `section` 600 replaced); back arrow top left, Lucide `chevron-left`, target 48 dp (mockup draws 44 → 48 on Android); title `s2` from the back target and the trailing slots; trailing ⋮ action menu slot 48 dp, `muted` (`ic_ellipsis_vertical`, named "More actions") and an avatar slot for the account menu, both kept while the title skeleton loads; focus 2 dp `focus` ring at 2 dp offset; pressed `press` overlay + ripple; title skeleton after 150 ms; stacked title at ≥150 % font scale (left-aligned to the gutter, two lines reserved, an empty title ends at the icon row; spec). Menus are bottom sheets, not dropdowns (owner decision 2026-12-19), so the kit has no `Menu` row. **Dive page (owner decision 2026-12-21):** the trailing actions hold Previous and Next dive as 48 dp ‹ › controls (named "Previous dive"/"Next dive") and Edit (pencil) `s2` after them when the server takes writes, with the Edit slot reserved while writability is loading so the arrows stay fixed on a switch and dropped after loading on a read-only server (FAH-840); there is no ⋮ on the Dive page. At an end of the list the unavailable arrow is disabled, `dis-fg`, and carries "No previous dive in this list"/"No next dive in this list" as its TalkBack state (list-neutral, ADR 0042); a Dive with no list position shows no arrows | `DiveHubTopBar` (`ui/DiveHubTopBar.kt`): custom 56 dp flat bar on the frame tone, Lucide back and ⋮ through `DiveHubIcon`, `topBarTitle`, 48 dp targets with focus ring and press overlay, stacked large-text title, loading skeleton; Material `TopAppBar` and `TopAppBarDefaults` removed (K4); goldens `top_bar_*`. S2 (FAH-776) adds the account menu from the avatar slot on top-level top bars (no back target): `LocalAccountMenu` supplies the account and the bar renders `AvatarButton` (or the `user` icon when no name) and opens the kit `BottomSheet`; a bar with a back arrow shows no account avatar. Goldens `account_menu_*`. The Dive page's `DiveTopBar` (`ui/dive/DiveDetailScreen.kt`) fills the actions slot with the ‹ › neighbours and Edit; goldens `dive_default`, `dive_dark`, `dive_first`, `dive_last`, `dive_edit_action_de_narrow_2x`, `dive_edit_slot_loading*` | `Shell.tsx` top bar, `BackLink` | mockup `.appbar`; spec; kit sheet; K4; owner decision 2026-12-21 |
| 4 | `DiveHubBottomBar` | **72 dp**, fixed at the edge, not floating; tile tone `card` + 1 px `line` on top; 5 items, icon 22 dp, label 11 sp always visible; current = `text` colour, **label weight 600, icon stroke 2.0 like every icon** (decided (owner), card confirmation pending; option B stroke 2.5 drawn and rejected), **no pill indicator**; focus ring 2 dp `focus` with 6 dp side and 3 dp vertical inset; label scales with font size up to **1.2×** (decided (owner), card confirmation pending); the full name stays available to TalkBack; **check the cap on the device at 2.0× in the first device pass (D1)**; others `muted`. Item target ≥ 48 dp. Inset-aware (edge-to-edge) | `DiveHubBottomBar` (`ui/navigation/DiveHubBottomBar.kt`): custom flat bar, 72 dp, card tone + 1 dp `line` on top, no pill, Lucide icons via `DiveHubIcon` at stroke 2.0, 5-item capable with today's 5 shipped destinations (Home, Logbook, Plan via the Tools route; T1, FAH-793; Places in S8a, FAH-794; Gear in S8b, FAH-795; Settings is pushed from the account menu in S2, FAH-776; Q10), selected label weight 600 in `text`, others `muted`, edge-to-edge navigation-bar inset; replaces Material `NavigationBar`; goldens `bottom_bar_*` (Home, Logbook, Plan, Places and Gear selected; Home and Logbook in dark; five-item layout; focus ring; 320 dp 2.0× German of the shipped five-item bar, where Gear's nav-only German label is **Material** and its full title Ausrüstung stays for TalkBack (FAH-955 critique); scrolled 1.0×/2.0×; K5/T1/S8a/S8b) | `Shell.tsx` (bottom bar below 64 rem) | mockup `nav` |
| 5 | `Tile` (surface) | Radius **20 dp** (`Radius.tile`, Q3 decided), padding 16 dp, `card` tone, soft shadow token `DiveHubColors.tileShadow` (`0 1 2 rgba(16,24,40,.06), 0 8 24 rgba(16,24,40,.07)`; dark: inset 1 px white 4 % + `0 10 28 rgba(0,0,0,.4)`), 14 dp between tiles, screen padding 12–14 dp; no nesting; rows inside divided by a 1 px `line` | `Tile` (`ui/components/Tile.kt`): 20 dp radius, 16 dp inset, `card` tone and `tileShadow` soft lift, 12 dp between children, optional `onClick` as one button target with ripple; rows inside use `showTopDivider = true` after the first (K6a). S1a uses it through `SummaryCard`; the Logbook month row groups use the same surface with the F1 frame's compact 4 dp vertical inset (`LogbookRowsTile`). The F2 grouped settings tile is the kit `SettingsTile` (`components/ListRow.kt`) on the same surface with a 2 dp top and bottom inset (FAH-875); `LogbookRowsTile` still carries its own 4 dp copy. `Section` stays the flat hairline section and ToolsScreen `Card` stays sunken until the screens switch in S1; goldens `tile_states_light/dark.png` | `Panel` (FAH-1066): `--radius-tile` 20 px, `--tile-padding` 16/20/24 px, `--shadow-tile` (light and dark as the Android token), `--tile-gap` 12/16/16 px between tiles, no border (1 px `CanvasText` under forced colors); top bar and sidebar stay flat. Lists and toolbar follow in FAH-1059's cut 2; the dive page is the facts, profile and details tiles (`dive-facts-tile`, `dive-profile-tile`, `dive-details`, FAH-1097) | mockup `[data-surface=tiles] .card`; ADR 0093; K1 token |
| 6 | `SummaryCard` (four figures, signature) | One tile; 4 figures in a 2 × 2 grid; label = **small caps**: `labelCaps` 12 sp, uppercase, letter-spacing 0.06 em, `muted`; value `hero`-like big number with `unit` small; deco status is the loud element when near | `SummaryCard` (`ui/components/SummaryCard.kt`): four `SummaryFigure`s in 2 × 2 (one column once a 150 dp × font-scale cell no longer fits, so one column at 200 %), 30 sp value + small muted unit, `labelCaps` uppercase labels; `loading` keeps the labels and grey bars (no digits, no all-clear); `SummaryStatus.Within` is the calm fourth figure, `Near`/`Over` the full-width loud warning/danger notice; F1 additions included (K6a). `summaryFigures` (`ui/components/SummaryCard.kt`, FAH-887) builds the four figures from the logbook read for Logbook and Home. Goldens `summary_card_states_light/dark.png`, `summary_card_narrow_2x_de_light.png`; used by the Logbook in S1a (four totals) and the Dive page in S1b | facts in `PageHeader` | mockup `.fig4`, `.label`; Q5 decided: uppercase, letter-spaced, 12 sp, summary card only; K1 type role |
| 7 | `TextField`, `NumberField`, `PasswordField`, `SearchField` | Label above (13 sp / 500), `body` 16 sp, **radius 12 dp** (`Radius.control`, as the mockup's `.input`; spec said 8), 1.5 px `border-strong` (≥ 3:1), focus = `focus` border + 2 dp ring, error = `danger` border + icon + text below (`aria-invalid`), disabled = `dis-bg` + reason as help text, height ≥ 48 dp; number field has a unit suffix and an optional placeholder hint, password an eye toggle (48 dp), search a leading icon, a clear button and a spinner while searching (*kit sheet*); a search placeholder stays on one line, shrinking at large text before ellipsis | `TextField`, `NumberField`, `PasswordField`, `SearchField` (`ui/components/Fields.kt`) with previews and goldens (K8); S4a (FAH-781) adds `PickerField` (a read-only field with a trailing icon and a button role) and a loading state on the field family for the Dive edit skeleton, and uses the kit fields for the Dive edit form; S4b (FAH-782) adds `SearchField` `showLabel` so the two Dive edit search sheets show only the placeholder (the label stays its TalkBack name), the kit `TimeField` (96 × 72 dp, centred 36 sp figures, same field chrome and states) and the shared `FieldError` row; Material `OutlinedTextField` (3 call sites in screens) remains for later S tickets; S5b (FAH-785) moved the gas screen's fields to the kit `NumberField`; S5a (FAH-784) moved the gas plan and lead estimate fields to the kit `NumberField` / `TextField` (the local `ToolsScreen.kt` one remains); S6a removed the onboarding `OutlinedTextField` and `PasswordField` calls and uses the kit fields; FAH-928 adds an optional `placeholder` to `NumberField`, drawn in the field's existing placeholder style (the gas plan's default descent and ascent hints); S8a (FAH-794) keeps a `SearchField` placeholder on one line by shrinking it at large text (10–16 sp, ellipsis below 10 sp) with the leading icon centred, instead of wrapping it to two lines (FAH-942 critique) | `TextField.tsx`, `Fields.tsx`, `SearchList.tsx`: 12 px radius (`--radius-control`, FAH-1060); `disabledReason` on `TextField` and `PasswordField` is the help text while disabled (FAH-1065) | mockup `.input`; kit sheet |
| 8 | `Dialog` | Radius 16 dp, padding 24 dp, scrim, title 18 sp / 500 with a named close button, buttons end-aligned (quiet cancel, danger or primary confirm), stacked full width with centred labels when they do not fit; long body scrolls while title, error and actions stay visible; destructive confirm says what happens; confirm pending shows the spinner, error stays in the dialog as a danger notice; an informational dialog omits the action row and closes through the named close button (S2) (*kit sheet*; radius 16 and padding 24 stay *spec*) | `Dialog` (`ui/components/Dialog.kt`) with previews and goldens (K8); S4b (FAH-782) uses the kit `Dialog` for the Dive edit date (Material `DatePicker` themed by kit tokens inside the chrome), time (two 96 × 72 dp number fields that reserve 4 dp for the focus ring, inline invalid-time error as the disabled Set's reason) and leave-with-unsaved-edits dialogs, and makes the stacked action row full width with centred labels (FAH-914 critique); Material `AlertDialog` is gone from screens (0 call sites) | `Overlay.tsx` (`Dialog`, `ConfirmDialog`) | spec |
| 9 | `BottomSheet` | 16 dp top radius, drag handle, 48 dp rows, padding 24 dp, scrim; search sheet shows a status line and the way on when nothing matches; loading = skeleton rows after 150 ms and for at least 400 ms once shown, like `Skeleton` (*kit sheet*); also holds the account menu (A-09: header block, Settings, Sign out; *FAH-765*) | `BottomSheet` and `BottomSheetRow` (`ui/components/BottomSheet.kt`) with previews and goldens (K8); used by the Logbook filter sheet in S1a (F1 result line, Clear all, Show N dives; server-only chips disabled offline with the note) and by the account menu in S2 (FAH-776: header block, Settings and Sign out as 48 dp rows, pending-changes line under Sign out); S4b (FAH-782) uses the kit `BottomSheet` for the Dive edit add-participant, role and site-picker sheets (role chips, `SearchField`, avatar diver rows, `SheetSearchSkeleton` rows, status lines/notices, radio rows, privacy footer); Material `ModalBottomSheet` is gone from screens (0 call sites) | `Menu.tsx` (`ActionMenu` on a phone) | spec |
| 10 | `Notice` (`Info`, `Good`, `Warning`, `Danger`) | Radius **12 dp** (`Radius.box`, Q3 decided); padding 10 × 12; icon 20 dp **shape per level** (circle-i, circle-check, triangle, octagon-!), scaling with the font scale up to 28 dp at large text; text, with optional tone-coloured title and an accent quiet action at the end of the row (48 dp target, same row so it adds no stacked height; K7 design critique); optional `footer` composable under the text inside the filled column for a quiet supporting sentence or a small retry below the body (Home, S3a); fill `*-bg` (loud fill `*-bg-loud` on warning/danger for the one loud element; `loud` changes only the fill, keeping the 20 dp icon and the `bodyStrong`/`body` roles instead of the mockup's 26 dp/17 px loud specimen and `.nt` 600 weight, a K7 deviation accepted in the FAH-881 critique) from the K1 notice-background tokens; colours per the notice table in DESIGN.md; live region only when a notice appears or changes while the User is on the page, after a user action or a data change (`status`, danger `alert`; `announce = true`), never for one already on the loaded page; S5a adds an optional `icon` override (the syncing notice) and a title-only notice when the body is empty. Text stays at the kit's 16 sp body and title (`body`/`bodyStrong`), not the F5 frame's 13 px / 14 px: owner decision on FAH-927, an accepted deviation from the frame; a screen's verdict line must be at least as large as its notices | `Notice` (`ui/components/Notice.kt`, K7): four levels, icon shape and fill per level, font-scaled icon, loud fill on warning/danger, optional title and trailing action, optional icon override and title-only notices (S5a, FAH-784), live region only with `announce`; S7a (FAH-790) adds an optional `actions` row under the body: quiet actions side by side on the text column edge with the frame's ~24 dp between labels and 4 dp above, wrapping to a second line only when they do not fit; used by the Tools screens, `WriteQueueLine`, the Logbook refresh error in S1a and the failed append page in S1a follow-up FAH-824, the conflicts screen in S6b and Scan in S7a | `Layout.tsx` `Notice`: 12 px radius (`--radius-box`), four tones (`info`, `success`, `warning`, `danger`) with icons `info`, `circle-check`, `triangle-alert`, `octagon-alert` and `*-soft` fills; danger is `role="alert"`, the others polite; no loud variant yet (FAH-1062) | DESIGN.md "Status colours and notices" (fixed); mockup `.loud`, `notices` frame; K1 tokens; K7 |
| 11 | `FilterChip` / `Segment` (chips, segmented control) | Chip: pill, 1 px `border-strong` (3.88:1 on `card`, 3.52:1 on `bg` light; 4.76:1 / 5.34:1 dark; WCAG 1.4.11), `muted` text 13 sp, 16 dp side padding (kit sheet; original mockup 6 × 12), 48 dp target; selected = `accent` border + text **and a check mark** (never colour alone); optional count in 12 sp meta. Segment: pill, 1 px `border-strong`, 3 dp inner padding, 48 dp options, selected = solid `accent` + `on-accent`, 13 sp | `FilterChip` and `Segment` (`ui/components/Chip.kt`, K6b): 48 dp target, 16 dp sides, 16 dp check, press overlay and 2 dp focus ring; chip disabled `dis-bg` / `dis-fg`, count in the label; `role` is `Checkbox` for filters or `RadioButton` for single-select groups (S4a); segment is a `selectableGroup` of `Tab` options with 14 dp side padding, with `fullWidth` for the F8 Places and Gear segments (S8a, FAH-794; S8b, FAH-795); its labels stay on one line and shrink to fit at large text (9–13 sp, ellipsis below 9 sp) instead of splitting a word (FAH-942 critique). Goldens `chips_states_light/dark.png`, `chips_narrow_2x_de_light.png`. Used by the Logbook applied chips and filter sheet in S1a, the Dive edit form's single-select groups in S4a and the Gas plan and Lead estimate chips in S5a (FAH-784); no Material `FilterChip` calls remain in screens | `Chip.tsx` (`ToggleChip`): 40 px tall, 13 px label, 44 px target on `pointer: coarse` (FAH-1060) | mockup `.chip`, `.seg`; kit sheet |
| 12 | `ListRow` (`DiveRow`, `SettingsRow`, `FactRow`) | Row padding 12 dp vertical, gap 12 dp, 1 px `line` between rows inside a tile. `DiveRow`: title 500, meta 12 sp `muted`, right: depth big (500) + unit, duration meta; whole row = target. `SettingsRow`: leading icon 22 dp `muted`, title + subtitle, chevron 18 dp `muted`; group = one tile with a heading. The lead icon is centred vertically on rows of one or two text lines and, from 3 lines or more, sits beside the title centred on the title's first line (FAH-972) | `DiveRow`, `FactRow`, `SettingsRow` and `SettingsTile` (`components/`): `SettingsRow` sits on the shared `ListRowFrame` (22 dp leading icon, title, subtitle, optional 18 dp chevron, dimmed/disabled reason, status content and trailing action slots, 1 px hairline); a group is `SettingsTile` (the tile surface with the F2 frame's 2 dp top and bottom inset). S2's local `SettingsTileRow` moved here in FAH-875 (built in FAH-776). `DiveListRow` (`ui/components/DiveRow.kt`, FAH-887) binds a logbook dive to `DiveRow` for the Logbook and Home. `FactRow` carries an optional `valueLeading` slot before the value (S5b: the binding `Badge` on a limits row); at normal text its label column keeps a 40 % minimum and grows to the label's natural width up to 60 %, so a long label word such as "No-decompression" stays on one line beside its value (S5b); S5a adds an optional value icon and colour to `FactRow` for the negative margin | `DiveList` (Layout), `Table`; the Logbook's rows (FAH-1095): one tile per month under its heading in label type, the tiles subgrids of one grid so the columns line up across months, the row in six columns, three columns (sketch third) below 48 rem of the tile's inner width and the sketch on its own line below 26 rem, a hairline between rows and none after a tile's last, hover, selected and arrival tints as a `--radius-box` box bleeding 8 px into the tile padding | mockup `.mrow`, `.setrow`; spec |
| 13 | `Switch` | 44 × 26 dp track, 3 dp inset; **on** = `accent` track + 20 dp `on-accent` thumb; **off** = 2 px `border-strong` outline + 16 dp thumb (shape differs, never colour alone); disabled = `dis-fg` outline; the switch itself is a 52 × 48 dp target (*kit sheet*) | `Switch` (`ui/components/Switch.kt`, K6b): 52 × 48 dp target, 44 × 26 dp track, on/off thumbs, 8 dp press halo, inset 2 dp focus ring, disabled `dis-fg`; failed change shown with the kit `Notice` in the specimen; goldens `switch_states_light/dark.png`, `switch_narrow_2x_de_light.png`. No screen call site yet; `ChoiceRow` planned. The F5 checkbox variant is a local `CheckboxRow` in `ToolsScreen.kt` (S5b) drawn from the kit sheet until it is promoted | `Choice.tsx` | mockup `.switch`; kit sheet |
| 14 | `Badge`, `Avatar` | Avatar 34 dp, circle, 1 px `line`, `card` tone, 12 sp / 500 initials `muted`, capped at 1.2× font scale; F1 stack variant 26 dp (up to three, then +N; 3 dp overlap with a 2 dp page-background separator, initials capped at 1.2×), decorative; F2 account-menu target 48 dp around the 34 dp circle. Badge: short state, pill, 1 px `line` and 11 sp / 500 neutral text, success/danger tint, optional 12 dp icon, never accent | `Badge`, `Avatar`, `AvatarStack` and `AvatarButton` (`ui/components/Badge.kt`, `Avatar.kt`, K6b): neutral/success/danger badge with optional icon; 34 dp decorative avatar (initials, or the `user` icon circle when the name is missing), 26 dp overlapping stack with 2 dp background separator and `+N`, 48 dp avatar button with press overlay and inset 2 dp focus ring (the same no-name case); goldens `badge_avatar_light/dark.png`, `badge_avatar_narrow_2x_de_light.png`, `badge_avatar_no_name_light.png`. `AvatarStack` is used by the Logbook rows in S1a and `AvatarButton` is the account-menu target in the top bar in S2 (FAH-776); the filter action count bubble follows the F1 `.bdg` frame (a local 18 dp count bubble, not a kit `Badge`). The kit sheet draws one `card` avatar tone, replacing the older spec's three tones (recorded deviation) | `Avatar.tsx`, `Layout.tsx` `Badge` | mockup `.avatar`; kit sheet; F1, F2 |
| 15 | `ProfileChart` (signature) | Tile; **single data tone** (not the accent), flat low-opacity fill, axes with labels, dashed reference line (limit or average), crosshair readout in big-number style (figure role), text summary + "profile as a table"; ascent bands warm (`ascent-1..3`), never danger red; scrubbable on Android | `ProfileChart` (`ui/components/ProfileChart.kt`, K9) in its `Tile`: depth and time axes, flat `data` fill, dashed reference line (muted average, warning/danger limit) with the label on a `card` halo, default deepest-point/after and live scrub readout in `DiveHubText.figureStrong`, summary text, surface break rows, `ProfileTable` in `DiveHubText.figure` (stacked rows too), default marker in `data` and scrub marker in `ink`; `DiveDetailScreen.kt` uses it for the profile tile; `ProfileSketch` (`ui/components/ProfileSketch.kt`, FAH-887) for logbook rows. Goldens `profile_chart_light/dark.png` and `dive_profile_*` (K9) | uPlot chart in the web dive page, in its own profile tile (FAH-1097): `data` line and flat fill, dashed average reference line with its label, deepest-point marker, big readout above the chart that scrubs with the pointer (FAH-1098); the readout and the table cells use `--font-figures` (IBM Plex Sans, FAH-1063); the planned profile in Tools has the line and fill only | DESIGN.md signature move; mockup `profile()`; F1 row 15; K9 |
| 16 | `Skeleton` | Flat bars in the final layout, **delay 150 ms** and **minimum display 400 ms** once shown (Q6), pulse 1 600 ms, static with reduced motion, hidden "Loading…" label and busy state; static labels render as real text; bar 12 dp in `DiveHubColors.skeleton` | `Skeleton` (`ui/components/Skeleton.kt`, K6c) with `SkeletonBar`, `rememberSkeletonVisible`, `rememberSkeletonAlpha`, `rememberReducedMotion`, `SkeletonDelayMs = 150`, `SkeletonMinimumMs = 400`; used by the Logbook loading and syncing states in S1a (summary labels real text, row bars, 150 ms delay and 400 ms minimum). `SkeletonDiveRow` (`ui/components/Skeleton.kt`, FAH-887) is the dive-row skeleton shared by Logbook and Home. Pre-kit screen layouts still use `SkeletonBar` with the shared delay and pulse but keep their own shapes until rebuilt in S1: Dive detail's loading blocks take its content line heights rather than the 12 dp bar | `Skeleton.tsx`: bars in `--color-skeleton` (FAH-1077; was `surface-sunken`), 150 ms delay in `Skeleton`, 400 ms minimum once shown in `useSkeletonPhase` (FAH-1058), which every page call site uses; `DiveSkeleton` draws the title, the facts tile and the profile tile at their loaded geometry, labels as real text (FAH-1097); Suspense fallbacks (a lazy chunk, not a query) show the delay only; the Logbook's skeleton (FAH-1095) is eight rows in one tile on the loaded rows' grid and classes, its bars as high as the text lines they stand for and its sketch bar the loaded sketch's box, so a row keeps its height when it loads | Q6 decided; kit sheet K0; spec |
| 17 | `EmptyState` | Says why, names the next action; optional title in `bodyStrong` (heading), message in `body` muted, start-aligned as the kit sheet's empty block; one kit `Button` (`Primary` or `Quiet`, caller-supplied), its visible look or quiet label on the same edge while the 48 dp target and focus ring extend into the gutter; the in-tile block may omit its button when the approved frame draws none and the message names the way on (A-19 `nothing`, FAH-913; Gear's empty state has no button because the action happens on the web, S8b FAH-795; Places empty sites and centres, S8a FAH-794) | `EmptyState` (`ui/components/EmptyState.kt`, K6c); S1a's Logbook in-tile empty states use the frame's compact block in the same file (`EmptyTile`: optional title, muted message, optional one kit `Button` — omitted on A-19 `nothing` where the frame draws none and the message names the way on, FAH-913, on Gear's empty state where the action happens on the web, FAH-795, and on Places' empty sites and centres where the copy names the way on, S8a — no standalone page padding), shared with Home (FAH-887) and used by Loadings (FAH-913), Gear (FAH-795) and Places (FAH-794) | `Layout.tsx` `NotFoundPage` and empty rule | kit sheet K0 (compact block mapped to the Android scale); spec; F1 frames |
| 18 | `SyncLine` | Quiet `meta` line: syncing, offline, cached; no badge or toast | `SyncLine.kt` | live-arrivals rule | spec |
| 19 | `BrandMark` | The diver-down flag `#c8102e`, 22 dp in the mockup's brand lockup; mark only | `ic_launcher_foreground`, `ic_splash_mark`; the onboarding lockup is local to `DiveHubApp.kt` (S6a, no shared `BrandMark` composable yet) | `BrandMark` | mockup `.brand`; F6 |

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

## Added or changed by the F1 frames (Logbook and Dive detail, [FAH-764](/FAH/issues/FAH-764), approved 2026-12-19)

Drawn in [`FAH-764/mockup.html`](FAH-764/mockup.html); each row is a kit row used in a new way, not a new look.

| Kit row | What F1 adds | Because |
|---|---|---|
| 6 `SummaryCard` | The loud limit notice spans the full card width under the figures (near = warning loud, over = danger loud); within limits is a calm check line, not loud. Columns drop to one at font scale 2.0 (`minmax(150 dp x scale, 1fr)`). Logbook uses the same card with four totals (dives, under water, deepest, last dive). Until the client has the user's limits ([FAH-800](/FAH/issues/FAH-800)) the fourth dive figure is average depth | signature move; a half-width loud notice would squeeze at 2.0 and in German |
| 12 `ListRow` (`DiveRow`) | Second line under the title row: depth profile sketch (data tone, flat low-opacity fill, no gradient) and a participant stack; depth and duration wrap under the title at large font scale | the app's row today has both; the sketch loses the depth gradient |
| 14 `Avatar` | Stack variant 26 dp (up to three, then +N), decorative | recorded in the F1 `kitChanges` |
| 9 `BottomSheet` (filters) | Sheet gets a result line (`3 of 142 dives`, polite), a quiet "Clear all" and one primary "Show N dives" that closes it; chips with count 0 are not offered | immediate filtering stays; the explicit close is new |
| 15 `ProfileChart` | Reference line is the limit when known (muted, warning when near, danger when over), else the average; surface breaks are a shaded band plus a row; scrub readout and table use the figure face (Plex, tabular) | owner decision C; DESIGN.md signature move |
| 11 `FilterChip` | Applied filters also show as selected chips above the summary | the badge alone does not say which filters apply |
| new `ProgressBar` | 6 dp track, ink fill, text with the count ("40 of 142"); only for the first sync; before the count is known an 18 % segment runs in from outside the left edge and out past the right (no jump at the restart), still at the left edge with reduced motion (FAH-988) | long measurable job rule |
| 3 `DiveHubTopBar` (dive) | Previous and Next dive as visible ‹ › controls in the top bar, then Edit (pencil) when writable, its slot held while writability loads; no ⋮ on the Dive page (owner decision 2026-12-21, overriding the F1 overflow menu, FAH-840) | switching dives is a frequent, fast action and must be one tap; the unavailable arrow is disabled, muted, with a list-neutral state ("No previous dive in this list"); the arrows must not move on a switch |

## Used by S1a (FAH-772)

The Logbook and its filter sheet (`docs/design/screens.md` rows A-11 to A-12) use kit rows 2, 3, 5 through 16:
`DiveHubTopBar` with the 48 dp filter action and its 18 dp count bubble, applied `FilterChip`s above the
four-figure `SummaryCard`, month groups of `DiveRow`s with the flat data-tone `ProfileSketch` and the 26 dp
`AvatarStack`, the kit `BottomSheet` with `FilterChip`s for the filter sheet, `Skeleton` for loading and syncing,
`Notice` for a failed refresh, and the tile-based compact empty block. No kit value changed. One note for a later
kit cut: `LogbookRowsTile` repeats the `Tile` surface with the F1 frame's 4 dp vertical inset; a `Tile` content-padding
seam would absorb it. The first sync's 6 dp progress bar was local to the Logbook in S1a; FAH-887 moved it to the kit
as `ProgressBar` (`ui/components/ProgressBar.kt`), shared with Home. Design-critique follow-ups
recorded for D1 / a kit cut: the kit `DiveRow` at 200 % leaves a trailing `·` when depth and duration wrap and keeps
the number column beside the title, and its participant stack ends at the content column instead of the row edge with
no gap above the sketch; the disabled secondary `Button` outline is close to the enabled tone; a selected `FilterChip`
centres a two-line label away from its check mark.

## Used by the F2 frames (FAH-765)

[FAH-765/mockup.html](FAH-765/mockup.html) draws rows 3, 4, 7, 8, 10, 12, 14 and 16 in Settings, the account menu, its dialogs and Dive limits.
No kit value changed. Additions that are not new components: `SettingsRow` group headings are sentence case 13 sp / 500 `muted` above each tile
(not the uppercase label, which stays on the summary card); `Avatar` is the target of the account menu (48 dp target around the 34 dp circle, initials at most 1.2x font scale);
the account menu is the kit `BottomSheet` (owner decision 2026-12-19, relayed after revision 1; not the earlier dropdown): handle, header block (name, email, instance), Settings and Sign out rows, pending-changes line; `NumberField` carries its unit as a suffix.


No kit component names a font. `fontFamily` / `FontFamily(` occur only in `ui/Type.kt`: the UI token is `DiveHubFont`
(Poppins 400/500/600), the separate figure role is `DiveHubFigures` (IBM Plex Sans 400/500/600, used only by
`DiveHubText.figure` in the profile table and `DiveHubText.figureStrong` in the scrub readout, option C). The summary
card's small-caps label role is `DiveHubText.labelCaps`. On the web the literals are only in `design/tokens.css` (`--font-sans`, and `--font-figures` for the profile table cells and the profile readout, FAH-1063). The rule (one token, a separate figure role for option C, a gate row) is in the
[plan](ANDROID-PLAN.md#typeface-token-rule).

## Used by S2 (FAH-776)

Settings and the account menu (`docs/design/screens.md` rows A-22, A-22a to A-22e, A-09) use kit rows 2, 3, 4, 5, 8, 9, 10, 12, 14 and 16: the kit
`Dialog` for the polling picker, change instance, sign out and scrolling licences; the kit `BottomSheet` with the account header and
48 dp `Settings` / `Sign out` rows; the top bar's avatar target; grouped tiles of `SettingsRow` on `ListRowFrame` in `SettingsTile`; the two-line
connection status with Lucide shapes (`circle-check`, `cloud-off`, `clock`); and the three icons the F2 frames add (`qr-code`, `file-text`,
`bug`). No kit value changed; the kit `Dialog`'s action row is optional for the two informational dialogs (polling picker, licences), which close through its named close button per the S2 design critique. FAH-875 promoted the S2 kit-cut pieces: `SettingsRow` and `SettingsTile` live in the kit (`SettingsTile` on the shared tile surface with the F2 frame's 2 dp top and bottom inset), `BottomSheetRow` carries the supporting-line slot for the pending-changes line under Sign out with 48 dp rows, `Avatar` and `AvatarButton` carry the no-name `user`-icon case, and the press overlay and 2 dp focus ring come from one kit helper (`ui/components/PressFocus.kt`). `LogbookRowsTile` keeps its local 4 dp inset copy (out of scope). The Safety group and Dive limits row are not built here: they belong to A-23 (FAH-800).
The account menu replaces the Settings tab; after T1 (FAH-793) the bar ships Home, Logbook and Plan, with Home as the start destination carrying the bar.

## Used by the F3 frames (FAH-766)

[FAH-766/mockup.html](FAH-766/mockup.html) draws Home (A-10) and the Plan index (A-15) from kit rows 2, 3, 4, 5, 6, 10, 12, 14, 16 and 17 (`Button`, top bar with the account `Avatar` target, bottom bar, `Tile`, `SummaryCard`, `Notice`, `DiveRow`, `SettingsRow`-style rows, `Skeleton`, `EmptyState`). No kit value changed (kit check: 0 deviations beyond the recorded 26 dp avatar stack). Uses, not new components:

| Kit row | What F3 adds | Because |
|---|---|---|
| 4 `DiveHubBottomBar` | Frames show three destinations (Home, Logbook, Plan), the bar as it ships after T1; the component stays five-capable | Q10 |
| 6 `SummaryCard` | The same four figures as the Logbook (Dives, Under water, Deepest, Last dive) on Home, no loud row | one summary pattern, one data source |
| 10 `Notice` | Next step is a `Warning` (due, due soon) or `Danger` (overdue) notice under a plain "Next step" heading, with the reason as text and no button (Gear is read-only on Android, A-21) | status colour always with icon and text; a dead button is worse than a sentence |
| 12 `ListRow` | Plan row: 22 dp Lucide lead icon, title, 12 sp summary, chevron, min 64 dp, whole row is the target | four tools, one tile |

## Used by S3b (FAH-779)

Plan (A-15) uses kit rows 3, 4, 5, 12 and 14: the top bar with the account `Avatar` target, the bottom bar (destination label Plan),
one tile of four `SettingsRow`s (22 dp Lucide lead icon, title, 12 sp summary, 18 dp chevron, min 64 dp, whole row target, 1 px hairlines
between rows), and the four icons the F3 frame adds (`gauge`, `clipboard-list`, `weight`, `activity`). No kit value changed. The tile takes
the F3 frame's 4 dp vertical inset through `TileSurface` in `ToolsScreen.kt` (the same local-inset seam as `LogbookRowsTile`). Goldens
`tools_index`, `tools_index_dark`, `tools_index_de`, `tools_index_pressed`, `tools_index_narrow_2x_de`.

## Used by S3a (FAH-778)

Home (A-10) uses kit rows 2, 3, 5, 6, 10, 12, 14, 16 and 17: the quiet "Show all dives" button and the retry/refresh buttons (row 2), the top bar with the account `Avatar` target (rows 3 and 14), `SummaryCard` for the logbook's four figures with its loading state (row 6), `Notice` for the Next step and the partial/refresh warnings (row 10), `DiveRow` for the latest three dives with its press state (row 12), `Skeleton` for loading and the first sync (row 16), and the compact empty block for empty, offline-empty and error (row 17). No kit value changed. `Notice` gains an optional `footer` slot under its text inside the filled column: Home puts the quiet "Record the service in the web app." sentence there and the small quiet Try again of the partial and refresh warnings; existing notices are unchanged. The recent-dives tile uses the tile surface with the F3 frame's compact 4 dp vertical inset, like `LogbookRowsTile`. Across Logbook and Home, FAH-887 moved the shared helpers `DiveListRow`, `SkeletonDiveRow`, `EmptyTile`, `ProgressBar` and `summaryFigures` to `ui/components/`, and FAH-902 moved the shared figure and date text helpers to `ui/components/KitText.kt`; Home now imports only the Logbook state and view model. Home carries the bottom bar with the three shipped destinations after T1 (FAH-793, Q10). Goldens `home_*` (17).

## Used by S5b (FAH-785)

The gas numbers / bottom time screen (A-16) and Current loadings (A-19) use kit rows 2, 3, 5, 7, 10, 11, 12, 13 (checkbox variant), 14, 16 and 17:
the top bar with back, `Notice` at info, warning and loud danger levels, kit `Tile`s with a 15 sp heading, `NumberField`s in the F5 frame's two-column field grid (one column when a 130 dp x font-scale field no longer fits), `FilterChip` for water and gas rule, the F5 checkbox row (drawn locally from the kit sheet's checkbox variant), `FactRow` with `valueLeading` for the binding `Badge`, `Skeleton` on the answer tile, and the compact empty block. The answer tile repeats the short estimate line with every answer, and an `outside_limits` refusal by depth shows the MOD under the danger notice (client contract). `external-link` was added (`ic_external_link.xml`). No kit value changed. The loadings no-fly status uses a quiet info line (the `.sync` look) for missing and passed-time values; its upcoming warning `Notice` is title-less because the tile heading already names the no-fly time. Goldens `tools_gas_*`, `tools_assumptions`, `tools_binding`, `tools_offline_empty`, `tools_outside_limits`, `tools_outside_depth`, `tools_estimate`, `loadings_*`, and `icons_light/dark` (with `external-link`).

## Used by the F6 frames (FAH-769, awaiting approval)

[FAH-769/mockup.html](FAH-769/mockup.html) draws the instance form (A-03), sign-in (A-04), the combined system screens (A-01 loading, A-02 update required, A-05 and A-06 pending-changes dialogs)
and the conflicts screen (A-25) from kit rows 2, 3, 5, 7, 8, 10, 12, 16, 17 and 19. No kit value changed (`kitChanges` is empty). Additions that are not new components:
`BrandMark` as a one-colour lockup (mark in `text`, wordmark 15 sp / 600) on the two first-run forms (S6a builds it locally in `DiveHubApp.kt`), and the red mark on the splash in light, the reversed mark in dark, as today; the stacked dialog action
column (primary, secondary, quiet) of A-05, because the discard is a secondary button and never the loud one; the first conflict's `Keep selected` is the screen's one primary button, later ones are secondary;
the "session ended" message on sign-in is an info `Notice`, not an error line; one new icon, `server` (see [icons.md](icons.md)).

## Used by S6a (FAH-787)

The instance form (A-03) and sign-in (A-04) use kit rows 2, 5, 7, 10 and 12: the kit `Tile`, `TextField` and `PasswordField` (eye toggle), the primary `Button` with its disabled reason and pending state, the info `Notice` for an ended session, and `SettingsTile` / `SettingsRow` for the instance status row and the self-hosted row. No kit value changed. The one-colour brand lockup (26 dp mark in `text`, wordmark 15 sp / 600 capped at 1.3×) is local to `DiveHubApp.kt`; `BrandMark` is not a shared composable yet. The new `server` icon is `res/drawable/ic_server.xml`. Goldens `onboarding_instance_*` and `onboarding_signin_*` cover light and dark, English and German, the disabled reason, error, checking, unreachable, self-hosted, ended and busy states, and 320 dp 2.0× German.

## Used by S6b (FAH-788)

Loading (A-01), update required (A-02), the pending-changes dialogs (A-05, A-06) and the conflicts screen (A-25) use kit
rows 2, 3, 5, 8, 10, 12, 17, 19 and the kit sheet's radio row: the splash and update screens reuse the local brand lockup
and `DiveHubIcon` mark (no shared `BrandMark` yet), both dialogs use the kit `Dialog` (A-05's stacked primary, secondary
and quiet actions sit in its content slot, with the reason as text and the warning `Notice` while the queue still waits),
and the conflicts screen uses `DiveHubTopBar`, `Tile`, the 22 dp kit radio (ring and 10 dp dot) on full-row selectable
choices, `Notice` (warning for dropped changes, alert danger for a failed save), `Button` (first Keep selected primary,
later ones secondary; the pressed action pending with its reason), a compact in-tile empty block, and a `Row` of quiet
`small` actions in the notice. No kit value changed and no icon was added (`circle-alert` is reused). New strings:
`pending_syncing_wait` and `conflict_saving`. Goldens `loading_brand_*`, `update_required*`, `pending_sign_out_*`,
`pending_sign_in_*`, `conflicts_*` and `writes_notices_en_light` / `writes_queue_en_light`.

## Used by the F5 frames (FAH-768)

[FAH-768/mockup.html](FAH-768/mockup.html) draws rows 2, 3, 5, 7, 10, 11, 12, 13 (checkbox variant), 16 and 17 in the four Tools pages (register rows A-16 to A-19).
No kit value changed (one recorded `kitChanges` line: the checkbox check mark stays at stroke 3, as the approved kit sheet draws it). Uses, not new components:
`Tile` per input group and per answer; `NumberField` with its unit as suffix and the help or error line below; `FilterChip` as `Segment` for water, suit, gas rule and material (selected = accent border, text and a check mark);
`FactRow` (label muted left, value 500 right, tabular figures, 1 px `line` between) for limits, MOD and the per-Diver result; `Notice` at the levels listed in [states.md](states.md); `Badge` for "Controls the plan" and the binding limit;
Button `Secondary` for "Add a level", "Add a guest", "Add a cylinder" (never loud: the pages have no loud button, the answer is the focus) and `Quiet` small with `trash` + "Remove"; a text link with `external-link` is a 48 dp target.
The three-way arrangement (inputs first, answer under the fixed inputs, assumptions last) is a screen layout, not a kit row. The answer's one big figure (bottom time, starting point) is the `big` role (30 sp / 600), without the uppercase label (that stays on the summary card only).

## Used by S5a (FAH-784)

The Gas plan (A-17) and Lead estimate (A-18) use kit rows 2, 3, 5, 7, 10, 11, 12, 14 and 16: kit `Button` (Secondary Add a level / Add a guest / Add a cylinder, Quiet small Remove with `ic_trash`), `Tile`, `NumberField` / `TextField` with suffix units and help, `Notice` (info, warning and loud danger for the page result; title-only where the frame draws no body, optional `refresh-cw` icon for the syncing notice), `FilterChip` selection chips with the check mark, `FactRow` (negative margin value with `octagon-alert` in danger), `Badge` for "Controls the plan", and `Skeleton` on the answer tile after 150 ms. The new icon is `res/drawable/ic_trash.xml` (Lucide 1.51.0, stroke 2). No kit value changed; `Notice` gains an optional icon override and title-only notices, and `FactRow` optional value icon and colour. The plan keeps the client duties: not-advice notice before input, assumptions with sources including altitude, the gas rule explanation, synced-as-of line and per-Diver values; the lead always shows the weight check (also when there is no number) and never claims there is no Dive while details sync. The plan keeps the water, altitude and contingency ppO₂ inputs from ADR 0033 and the lead keeps all three water types from ADR 0031 (the frame draws only fresh and salt). Register rows A-17 and A-18 stay `old` until the running-app critique (D5). Goldens `gas_plan_*` (10) and `lead_*` (9).

## Used by the F8 frames (Places and Gear, [FAH-771](/FAH/issues/FAH-771), approved)

[FAH-771/mockup.html](FAH-771/mockup.html) draws rows 3, 4, 7, 10, 11, 12, 14, 16, 17 and 18 for A-20 and A-21. No kit value changes (`kitChanges` empty).
Uses, not new components: `DiveHubTopBar` on a destination (title and avatar target, no back); `Segment` full width (Dive sites | Dive centres; In use | Past gear);
`SearchField` with a clear target and a polite result line; `ListRow` as a read-only row (no chevron, no target) with the count in its second line,
so the title keeps the width at 2.0x font scale; the Gear list is grouped by category under sentence-case 13 sp headings (as the Settings group headings), due items first inside a group, with a leading 22 dp category icon per row (Lucide where one exists, five drawn to match for the gaps (BCD, wing and backplate share one vest icon): [icons.md](icons.md); owner proposal 2026-12-23); the Gear row's service line is an icon, a state word and the reason formatted in the UI language from the schedule's due dimensions (`warning` triangle for due soon,
`danger` octagon for due and overdue, `good` check for up to date, `info` for no schedule); the summary above the Gear list is a loud `Notice`
(`warning` or `danger`) or a calm check line; `FilterChip` for the Diver filter, only when the User keeps several Divers; `Skeleton` rows; `EmptyState`
without a button (the next action happens on the web); `SyncLine` for offline, stale and first-sync progress (6 dp `ProgressBar` as in F1).
The OpenStreetMap attribution is a quiet 48 dp link under the sites list, once.

**Built in S8a (FAH-794, A-20 Places):** the Places destination (`ui/places/PlacesScreen.kt`, `PlacesViewModel.kt`; read
side and models in `shared/places/StorePlaces.kt`) uses rows 3, 4, 5, 7, 10, 11, 12, 16, 17 and 18: the kit top bar with
the account avatar, full-width `Segment`, `SearchField` with a quiet clear target and polite result line, read-only
`SettingsTile` / `SettingsRow` rows with `map-pin` (sites) or the new `store` icon (centres), counts in the second
line, the API's attribution as a quiet small `Button`, `Notice` for never-loaded and error, the disabled Try again with
its reason as text, `Skeleton` rows after 150 ms with the segment and search kept as real text, `EmptyTile` without a
button (and with a quiet Clear search in the no-match block), the offline sync line and the first-sync spinner with the
6 dp `ProgressBar` over rows already held. Kit additions: `Segment` takes `fullWidth` and shrinks its labels on one
line at large text, `SearchField` shrinks its placeholder on one line, and `EmptyTile` may omit its action. The shared read store gains `dive_centre` (schema v7, migration `6.sqm`) and the full sync caches Dive sites
and Dive centres. Goldens `places_*` (17). Register row A-20 is `kit` after the design review compared the FAH-945 running-app captures with the F8 frame side by side and found them equal.
**Built in S8b (FAH-795, A-21 Gear):** the Gear destination (`ui/gear/GearScreen.kt`, `GearViewModel.kt`; grouping and status in `shared/equipment/GearDisplay.kt`) uses rows 3, 5, 10, 11, 12, 16 and 17: the kit top bar with the account avatar, `SettingsTile` / `SettingsRow` read-only rows (no chevron) with the category icon and status/content slot, `FilterChip` Diver filters, the `Segment` with its new `fullWidth` option, loud danger/warning `Notice` or calm check line, `Skeleton` rows (150 ms delay, 400 ms minimum), `EmptyTile` with its optional action omitted (FAH-913 parameter), and the gear drawables `ic_gear_regulator`, `ic_gear_bcd`, `ic_gear_tank`, `ic_gear_drysuit`, `ic_gear_wetsuit`, `ic_gear_fins`, `ic_radio` and `ic_package`. Goldens `gear_*` (14). The screen reads the shared read store (`StoreGear`, schema v7 with each Diver's equipment synced in phase one), offline like the logbook. The German segment labels are **Aktiv** / **Früheres** so neither wraps at 320 dp 2.0× (FAH-941 critique; the frame's "Im Einsatz" wrapped). Register row A-21 stays `old` until the running-app critique (D8).

## Added by the F4 frames (Dive edit, [FAH-767](/FAH/issues/FAH-767), approved)

Drawn in [`FAH-767/mockup.html`](FAH-767/mockup.html). No kit value changes; each item is a kit row composed for the form, and the first four are the pieces
the "Not in the kit yet" list defers (date-time field, select, disclosure), now built from existing rows.

| Kit row | What F4 adds | Because |
|---|---|---|
| 7 `TextField` / `NumberField` | **Picker field**: the field look (label above, 1.5 px `border-strong`, 12 dp, 48 dp) holding a value and a trailing 20 dp icon (`calendar`, `clock`, `map-pin`); the whole field is the target and opens a dialog or sheet. Replaces the Secondary buttons Dive edit uses as fields today | a Secondary button reads as an action; the value is data. Not a new component: a read-only `TextField` with a trailing icon and a `button` role |
| 7 `NumberField` | **Edited hint**: help line under the field, `edited · recording: 52 min`, with a quiet small "Use the recording's value" (48 dp target in the same row) | the text exists today; it gets the kit's help-text style and quiet button |
| 7 `NumberField` | **UTC offset stepper**: a 12 dp bordered group, 48 dp `minus` and `plus` targets around the value, 15-minute steps; an end is disabled (`dis-fg`) | replaces the app's text "-" and "+" in a hand-built border |
| 11 `FilterChip` | Single-select groups (material, suit, hood, undergarment, placement, felt, measured by) as a wrapping radio group with a check mark on the selected chip | chips and the check mark are already row 11 |
| 12 `ListRow` | **Entry block**: a cylinder or lead entry is a heading row (title, 48 dp remove `x`) and its fields, divided from the next entry by the 1 px `line`, inside one tile (no nested tile). Participant rows: 34 dp avatar, name, role `Badge`, 48 dp change-role (`pencil`) and remove (`x`) targets | one tile per section, no nesting |
| 9 `BottomSheet` | Search sheets (participant, site): title, kit search field, rows, status line or notice, a privacy footer; radio rows for single choices (role, site) apply and close at once | no confirm button where a tap decides |
| 8 `Dialog` | Date: kit chrome with the Material calendar grid themed by kit tokens (selected day `accent` / `on-accent`, today a 1.5 px `accent` ring, 48 dp cells); time: two 96 dp x 72 dp number fields; Set is the primary action, disabled with its reason on an invalid time | approved on FAH-767: Material calendar inside kit chrome, keyboard time input, no clock dial |
| 16 `Skeleton` | Dive edit loading: real group headings and labels, grey blocks for values, no Save bar | rule: static labels are text |

## Used by S4a (FAH-781)

The Dive edit form (A-14) uses kit rows 2, 5, 7, 10, 11, 12, 14 and 16: sentence-case 13 sp / 500 `muted` group headings
above `Tile`s (one tile per group, 16 dp stack gaps); the read-only number block; `PickerField` for Start (date, time under
its visible group label, each named for TalkBack) and Current site; the UTC-offset stepper as a 12 dp bordered group with
48 dp `minus` / `plus` `TopBarActionButton` targets and the `dis-fg` state at each end; `NumberField`s (labels above,
unit suffix) and the inline `edited · recording` hint with the quiet small "Use the recording's value"; `ChoiceChips`
(single-select `FilterChip` groups with `role = RadioButton` and a visible field label); participant rows (34 dp
`Avatar`, name, role `Badge`, 48 dp pencil and x targets); cylinder and lead entries as divided blocks inside the tile
with `NumberField` errors under the field, the pod note, the placement choices and the complete total; the More actions
info line; the pinned Save bar with kit danger `Notice`s, quiet Cancel and one ink Save (`Saving` pending, disabled reason
as text, stacked at ≥150 %). `PickerField` and the field family's `loading` state (real labels, `SkeletonBar` values) are
the kit additions; `FilterChip` gains its `role` parameter. No kit value changed. The icons `calendar`, `user-plus` and
`minus` are new in `res/drawable/`. The shared form primitives live in `ui/dive/DiveEditForm.kt` so neither screen file
depends on the other; its `FormDivider` keeps the Material `HorizontalDivider` call count unchanged, and the form's
sizes are derived from `Spacing` and kit targets so the literal `.dp` count drops (223 to 220). Its sheets and dialogs
(A-14a to A-14e) are rebuilt from the kit in S4b (FAH-782). Goldens `dive_edit_*` in light and dark,
English and German, at 411/320 dp and 1.0×/2.0×.

## Used by S4b (FAH-782)

The Dive edit sheets and dialogs (A-14a to A-14e) use kit rows 8, 9, 7, 11, 12 and 14. The **add-participant sheet**
(A-14a) is a kit `BottomSheet` with the title, "As" role chips (`FilterChip` radio group), `SearchField` (`showLabel = false`),
34 dp `Avatar` diver rows with their detail, a status line for the hint and searching states, the kit info/warning `Notice`
for offline and failed search, skeleton rows after 150 ms while searching, no-match text and the privacy footer. The
**role sheet** (A-14b) is a kit `BottomSheet` with three radio rows (22 dp ring, 10 dp dot, 48 dp row, press and focus)
that apply and close. The **site picker** (A-14c) is a kit `BottomSheet` with a `SearchField`, radio rows starting with
"No dive site" and the country/water-body meta the store carries, and no-match with "Clear the search". The **date dialog**
(A-14d) is the kit `Dialog` with the Material `DatePicker` calendar grid themed by kit tokens (no clock dial, no
`DatePickerDialog` chrome); the calendar uses the dialog's full width (`Dialog(fullBleedContent = true)`, the dialog draws the headline and divider on its text edge) and is scaled evenly from its fixed 360 dp layout when the dialog is narrower; below 90 % of that width (screens under about 352 dp) the dialog opens in the picker's text input instead, and there is no mode toggle (FAH-1000, owner-approved; day cells between 43 and 48 dp on 352 to 388 dp screens are an accepted exception to the 48 dp target); the **time dialog** has two 96 × 72 dp keyboard fields for hour and minute (each reserving
4 dp around its focus ring so the ring is never clipped), the inline field error (with icon) as the disabled Set's
reason text, and the 24-hour note when valid. The **leave dialog** (A-14e) is the kit `Dialog` with quiet "Keep
editing" and danger "Discard"; the kit action row now stacks both full width with centred labels when they do not fit
(FAH-914 design critique); a placeholder-only single-line field (`showLabel = false`) keeps its placeholder on one line, shrinking at large text before ellipsis (updated in S8a, FAH-942 critique). New strings are
only the date headline pattern and the date/time dialog labels, note and errors (both languages). Kit additions:
`SearchField` gains `showLabel`; `TimeField` and `FieldError` live in `Fields.kt`; `SheetSearchSkeleton` lives in
`BottomSheet.kt`. The site row's place comes from `DiveSite.place()` in the shared store (the generated `SiteView`
payload decoded with its model, the country column winning), localized in the screen. Goldens `dive_edit_participant_*`,
`dive_edit_site_picker*`, `dive_edit_participant_role*`, `dive_edit_date_*`, `dive_edit_time_*`, `dive_edit_leave_*`,
`dive_edit_de_narrow_2x_participant_add_end` in light and dark, English and German, at 320 dp / 200 % where the tests
cover them. Register rows stay `old`. **A-14c meta (owner decision 2026-12-25, [FAH-915](/FAH/issues/FAH-915)):** the row meta is the localized country name and
water body (`Egypt · Red Sea`), not F4's place and region; it is no difference from F4.

## Used by the F7 frames (FAH-770, approved)

[FAH-770/mockup.html](FAH-770/mockup.html) draws rows 2, 3, 7, 10, 12, 16 in the Scan page (A-26) and the Debug page (A-24). No kit value changed (`kitChanges` empty).
Uses, not new components: `SettingsRow` without chevron for actions (Report a problem, Share local logs), with chevron for the Sync queue; a status line under a row with a Lucide level shape (replaces the push dot);
`Notice` replaces the red error text on Scan and the red/green report result on Debug; a loud `Button` moves from the camera to a result's action while a result waits for a decision (one loud button per screen);
radio rows as in the F2 polling dialog (22 dp ring, 10 dp dot, 48 dp row). The camera is not a kit screen: a fixed dark scene (`CameraChrome`, same in both themes) whose close and torch circles are 48 dp targets on 50 % black.
The F7 proposals: a quiet "Open Android settings" action in the blocked-camera notice, a quiet "Allow notifications" action under the push row when permission is missing, dropping the single radio when a buddy code has no candidates, and sentence-case sentence errors. S7a (FAH-790) builds the Scan items (Open Android settings, no single radio, sentence-case notices); S7b builds the Debug item (Allow notifications).

## Used by S7a (FAH-790)

The Scan page (A-26) uses kit rows 2, 3, 5, 7 and 10: the kit `Button` (one loud camera or first pending result
action, secondary picture and later pending results, quiet paste/read/sync/dismiss and the quiet Close/Open Android
settings actions), `DiveHubTopBar`, the read area
and Scans as `Tile`s (the Scans tile uses the 2 dp vertical inset for the frame's result blocks with hairlines),
`TextField` for the pasted code (label above, 96 dp multiline box, disabled Read with its reason as text), and `Notice`
at warning, info (`cloud-off`) and danger levels for camera failures and failed reads, with its `actions` row holding the
quiet Close and Open Android settings side by side. Candidates use the F2/F4 kit sheet
radio row (22 dp ring, 10 dp dot, 48 dp selectable target with press and focus) in a local `ScanRadioRow`; a code with no
candidates drops the radio group. Outcomes are quiet status lines with a Lucide level shape (`circle-check`, `info`,
`triangle-alert`, `octagon-alert`), not filled notices. The camera remains the fixed dark `CameraChrome` scene with 48 dp
torch and close targets on 50 % black, the `Torch: On` status line and the 15 sp hint. Kit addition: `Notice` gains the
`actions` slot and `Button`'s quiet action gains the flush scope for it (`kitChanges` empty; no kit value changed).
`ic_arrow_right.xml` is the new F7 icon for a scanned change. Goldens `scan_*` (21): the four F7
additions are `scan_paste_en_light`, `scan_blocked_en_light`, `scan_offline_en_light` and `scan_buddy_new_en_light`;
`scan_two_pending_en_light` covers two undecided results with only the first action loud; `scan_blocked_de_dark` covers
the blocked notice's two quiet actions in one row in German; the existing 15 are re-recorded. Register row A-26 stays
`old` until the design critique on a running-app capture.

## Used by S7b (FAH-791)

Debug (A-24) uses kit rows 3, 5, 10, 12 and 16: the top bar with back, `SettingsTile` with kit `SettingsRow`s under the
F2 sentence-case 13 sp / 500 `muted` group headings (Diagnostics, Sync and push, Report and share), a 16 dp Lucide level
shape with 12 sp muted text as the status line under each status row (live region polite), the `Skeleton` status line
for the checking state (150 ms delay, 400 ms minimum), `KitSpinner` while a report is sending, the kit `Notice` for the
report result (good sent, warning limited, info offline with `cloud-off`, danger failed/disabled, `announce`), and the
quiet `Button` "Allow notifications" under the push row when permission is missing (wired in `DiveHubApp` to the runtime
permission on Android 13+ and the app's notification settings below). The diagnostics entries block uses a 1 px `line`
hairline and a 12 sp `Latest entries` header. No kit value changed. The four F7 icons `list-checks`, `bell-off`, `flag`
and `share-2` were added in `res/drawable/` and join `icons_light/dark`. New strings: the two other group headings,
`Latest entries` and `Allow notifications` (its 48 dp target starts one row padding below the status line, FAH-939). Goldens
`settings_debug_*` (24; FAH-939 adds permission dark and diagnostics 2× light/dark). Register row A-24 stays `old` until the
running-app critique (D7).

## Raw platform components the gate would flag

Material components that have a kit row above and are used directly in screens today (counts from `grep` outside
`ui/components/`, 2026-12-25, after S7a and S7b): `OutlinedTextField` 2, `FilterChip` 0, `AlertDialog` 0, `ModalBottomSheet` 0,
`RadioButton` 0, `Checkbox` 0, `IconButton` 0, `TextButton` 0, `CircularProgressIndicator` 0, `HorizontalDivider` 1,
`Surface` 5. K3 removed the three raw `Button` calls; K5 removed the raw `NavigationBar` call; S1a (FAH-772) removed the
Logbook's raw `FilterChip`, `ModalBottomSheet` and Material `Badge` call sites (and its old gradient sketch); S2 (FAH-776)
removed the 6 `TextButton` call sites and the `AlertDialog` call sites in `SettingsScreen.kt`; S6a (FAH-787) removed the 3
`TextButton` call sites in `DiveHubApp.kt`; S6b (FAH-788) removed the 5 `TextButton` and 2 `AlertDialog` call sites in
`PendingWarningDialog.kt` and the raw `RadioButton`, `HorizontalDivider` and `CircularProgressIndicator` call sites in
`ConflictsScreen.kt` and `PendingWarningDialog.kt`; S4a (FAH-781) removed the Dive edit form's Material `OutlinedTextField`
(notes), `FilterChip` (`EditChip`) and stepper `IconButton` calls; S4b (FAH-782) removed the remaining Dive edit sheet and
dialog calls (`TextButton` 5, `AlertDialog` 2, `ModalBottomSheet` 3, `OutlinedTextField` 2, `IconButton` 2), so
`DiveEditScreen.kt` leaves the G1 baseline. K8 added the kit field family, `Dialog` and `BottomSheet`; the remaining
`OutlinedTextField` call sites are in the Tools screen for its S ticket. S7a (FAH-790) removed `ScanScreen.kt`'s
`OutlinedTextField`, `RadioButton`, `CircularProgressIndicator`, `HorizontalDivider` and `Surface` calls and
`CameraScanner.kt`'s `IconButton` and `Surface` calls, so both leave the G1 baseline.
S5b (FAH-785) also removed the Tools answer's raw Checkbox and its Loadings and Plan-index TextButton calls. S5a
(FAH-784) moved the Gas plan and Lead estimate `TextButton` and Material `FilterChip` call sites to the kit, so
`GasPlanScreen.kt` and `LeadEstimateScreen.kt` leave the G1 baseline. S7b (FAH-791) replaced the Debug screen's raw
`ListItem`s, 8 dp dot and `CircularProgressIndicator` with kit rows, a Lucide status line and `KitSpinner`; with S7a
the `CircularProgressIndicator` count is 0. Some of
these are inside local wrappers that become kit components, so the count is an upper bound; the gate ticket works
from the real baseline. The G1 baseline drops `PendingWarningDialog.kt` (S6b), `DiveEditScreen.kt` (S4b), and
`GasPlanScreen.kt` and `LeadEstimateScreen.kt` (S5a), so it is empty.

## Not in the kit yet (deferred, as in the spec)

Select, date-time field, disclosure, table (becomes `ListRow` lines or a tile per row at phone width), copy field, error
boundary. They are built from the rows above when a screen needs them.
