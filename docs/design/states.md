---
title: Android component states
summary: Default, pressed, focus, disabled, loading and error state of every kit component, each with a source (FAH-746, proposal for approval).
status: draft
date: 2026-12-19
---

# Android component states

States of the components in [components.md](components.md) (same numbering). Every state has a source:
`mockup` (drawn in `mockup.html`), `spec` ([design-system-android.md](../spec/design-system-android.md) or
[DESIGN.md](../../DESIGN.md)), `exists: <file>` (the app has it today), `new` (this plan adds it, to be drawn on the kit
sheet) or `n/a: <reason>`. A state that is only `spec` or `new` is **not drawn yet**; the kit sheet (plan ticket K0, [FAH-751/mockup.html](FAH-751/mockup.html))
draws it before the build. Rules for all states: colour is never the only signal; focus is visible (2 dp `focus` ring,
both themes); press feedback is immediate; reduced motion keeps every state change legible; disabled text keeps 4.5:1
only where the spec says disabled content stays readable (today `DisabledContentAlpha = 0.38`, which does **not** meet
4.5:1: [Q7](ANDROID-PLAN.md#open-questions-and-requests)).

| # | Component | Default | Pressed | Focus | Disabled | Loading | Error |
|---|---|---|---|---|---|---|---|
| 1 | Icon | mockup | n/a: not interactive alone | n/a | n/a | n/a | n/a |
| 2 | Button | 12 dp rectangle (owner 2026-12-19); primary ink, secondary 1 px outline, quiet accent label, danger for a destructive confirmation; `small` 13 sp with 12 dp side padding, same 40 dp look | ripple + scale 0.97 over 120 ms + `press` overlay (`exists`: Material ripple) | 2 dp `focus` ring, 2 dp offset | `dis-bg` fill, `dis-fg` label at 4.5:1 (secondary keeps a 1 px `dis-fg` outline) plus a reason as text where not obvious (Q7), at most two lines using the row's width; quiet reason on the label edge, wrapped quiet labels start-aligned | pending keeps focus and size, label stays, spinner at start in the content colour (still with reduced motion), never disabled (DESIGN.md "Busy") | n/a: a failed action shows a `Notice` or field error, not a button state |
| 3 | Top bar | 56 dp frame-tone bar, title 20 sp / 500 (`topBarTitle`), 48 dp back and ⋮ targets with Lucide icons; ⋮ `muted` (K4; kit sheet). The Dive page's trailing actions are Previous/Next (`‹ ›`, 48 dp) and Edit (pencil) `s2` after them; no ⋮ on that page (owner decision 2026-12-21) | `press` overlay + ripple on the 48 dp targets (new; K4) | 2 dp `focus` ring at 2 dp offset (new; K4) | Dive page's unavailable neighbour arrow is disabled, muted (`dis-fg`), and names its state as text ("No previous dive in this list"/"No next dive in this list", ADR 0042) | title skeleton after 150 ms (`TopBarTitleSkeletonTag`; exists, K4 goldens); Dive page holds the Edit slot (`s2` + 48 dp) while writability is loading so the arrows stay put, then drops it for a read-only server, and shows no Edit action or slot on a Dive that failed to load or is missing (FAH-840, goldens `dive_edit_slot_loading*`); after a swipe the neighbour arrows follow the memory-published Dive and the unknown side is unavailable while its new neighbours are read, and a store write in that gap clears them until the reread answers instead of pointing at a stale neighbour (FAH-866) | exists: error/offline stacked bar ends at its icon row (spec) |
| 4 | Bottom bar | flat 72 dp `card` bar with 1 dp `line` on top, no pill; current `text` + label weight 600, others `muted`; 11 sp label capped at 1.2×; 5-item capable (4 shipped) | ripple, no pill; the ripple state layer is the press/focus surface | 2 dp `focus` ring, 6 dp side and 3 dp vertical inset | n/a: destinations are never disabled | n/a: the bar never loads | n/a. Badge/count for "needs attention": spec (web sidebar counts), **new** on Android |
| 5 | Tile | mockup; K6a: `Tile` (`ui/components/Tile.kt`) 20 dp radius, 16 dp inset, soft lift | exists: tile that opens a detail is one target (row), ripple | new: focus ring outside the tile (K6a) | n/a | new: skeleton bars inside the tile (`ListRowSkeleton`, K6a) | n/a |
| 6 | SummaryCard | mockup (ok, near = warning loud, over = danger loud) | n/a: display only | n/a | n/a | **new**: labels real text, values grey blocks, **no placeholder digits, no "all clear" while loading** (brief rule) | new: loud warning notice under the figures for near and loud danger notice under them for over; within limits is a calm status figure |
| 7 | Fields | label above, 48 dp input, 1.5 dp `border-strong`, radius 12 dp (K8) | n/a | 2 dp `focus` ring and `focus` border | `dis-bg` / `dis-fg` plus reason as help text (Q7) | search shows its spinner and status line; number suffix; password eye (K8) | `danger` border + icon + text below, `error` semantics (`aria-invalid` equivalent); S6a removed the onboarding `ErrorText` and uses the field error |
| 8 | Dialog | radius 16 dp, padding 24 dp, scrim, title 18 sp / 500 with a named close button, end-aligned quiet cancel + danger or primary confirm, stacked full width with centred labels when they do not fit; long body scrolls while title, error and actions stay visible (K8) | n/a | focus kept inside the dialog | n/a | confirm pending: spinner, label kept, close, cancel and scrim inert (K8) | error stays in the dialog as a live danger notice (K8) |
| 9 | BottomSheet | 16 dp top corners, drag handle, 48 dp rows, padding 24 dp, scrim (K8) | n/a | focus kept in the row or field | n/a | two skeleton rows with a hidden busy label; 150 ms delay and 400 ms minimum display once shown, like `Skeleton` (K8) | search sheet shows a status line and the way on (`BottomSheetRow`) (K8) |
| 10 | Notice | mockup (4 levels; K7 builds info, good, warning, danger with icon shape and loud fill) | n/a | n/a | n/a | n/a | this *is* the error/warning/danger carrier; exists: `ui/components/Notice.kt` with four levels and live region only with `announce` |
| 11 | Chip, segment | mockup (off/on); K6b: chip selected = `accent` border/text/check, segment solid `accent` + `on-accent`; 48 dp targets | new: chip press overlay; segment option press overlay (K6b) | spec: 2 dp ring, 2 dp offset; segment ring around the control (K6b) | new: count 0 not offered unless pressed (spec); chip disabled `dis-bg` / `dis-fg` (K6b) | n/a | n/a |
| 12 | ListRow | mockup; K6a: `ListRow` family (`ListRow.kt`, `DiveRow.kt`, `FactRow.kt`), shared 12 dp row frame | exists: whole row is the target; press overlay and focus ring outside (K6a) | new: focus ring outside (K6a) | new: dimmed row with reason as text (`dis-fg`, K6a) | new: skeleton row — kit `ListRowSkeleton` (K6a); pre-S1 screens keep `SkeletonDiveRow`, `SkeletonFactRow` | new: inline error row with retry — kit `ListRowError` (K6a) |
| 13 | Switch | mockup (on); off = new; K6b: 44 × 26 dp track, 20/16 dp thumbs, 52 × 48 dp target | new: 8 dp `press` halo around the thumb (K6b) | new: inset 2 dp ring (K6b) | new: `dis-fg` outline and thumb, `dis-bg` fill when on (K6b) | n/a: takes effect at once | new: revert and show the danger `Notice` if the change fails |
| 14 | Badge, Avatar | mockup; K6b: 34 dp avatar (initials capped 1.2×), 26 dp stack three then +N (3 dp overlap, 2 dp page-background separator), badge neutral/success/danger | n/a: display only; `AvatarButton` target shows press overlay (F2, K6b) | n/a: display only; `AvatarButton` shows inset 2 dp ring (F2, K6b) | n/a | n/a | n/a |
| 15 | ProfileChart | mockup (axes, reference line); K9: tile with single data tone, flat fill, axes with labels, dashed reference line (muted average, warning/danger limit), crosshair readout in the figure role, surface band + rows, warm ascent bands | exists: tap and horizontal drag scrub, default marker at the deepest point (K9) | n/a: TalkBack reads the text summary and reference label | n/a | exists: `dive_profile_pending` golden (read-only, no Edit pencil: tile with a chart skeleton slot as tall as the real chart (`ProfileChartHeight`, 190 dp) reserved from the first frame and kit info notice, mockup `profile-pending`; also drawn by a pager neighbour page only while its profile is not stored, while a stored profile shows the chart in its first frame (FAH-840, FAH-857) and stays shown while a changed Dive's samples are refetched (FAH-864); only the chart slot is reserved, the readout, caption and table still arrive with the loaded profile); component `profile_chart_light/dark.png` | exists: `dive_profile_failed` golden (tile with warning notice; the values above are not affected) |
| 16 | Skeleton | spec; exists: `Skeleton.kt`; K6c builds `Skeleton` with flat `SkeletonBar`s in `DiveHubColors.skeleton`, real static labels beside them, and reserves the bars' layout while hidden during the delay; Dive detail's pre-S1 loading layout takes its content line heights rather than 12 dp bars, and its pending profile slot reserves a chart bar as tall as the real chart (`ProfileChartHeight`, 190 dp; FAH-840, FAH-857) | n/a | n/a | n/a | this is the loading state: 150 ms delay, 400 ms minimum display, pulse 1 600 ms, static with reduced motion; hidden "Loading…" label and busy state for TalkBack | n/a |
| 17 | EmptyState | spec; K6c builds `EmptyState` start-aligned: optional `bodyStrong` title (heading), muted `body` message, one button below; the visible action edge shares the text edge; at 320 dp and 200% in German the primary label wraps to two lines and the button grows | n/a | n/a | n/a | n/a | exists: `EmptyState` used by the Logbook, Dive detail, Dive edit and Conflicts screens (message + retry) |
| 18 | SyncLine | spec; exists: `SyncLine.kt` | n/a | n/a | n/a | exists: syncing text | exists: offline, cached text |
| 19 | BrandMark | mockup | n/a | n/a | n/a | n/a | n/a |

## Layout shift: controls are fixed anchors

Owner rule, agreed after the first use of `android-v0.4.0-rc1` ([FAH-987](/FAH/issues/FAH-987), [FAH-990](/FAH/issues/FAH-990)).
It covers every screen and every state change, loading included.

1. **Controls are fixed anchors.** A control the user operates (segment, tab, filter chips, top bar) never changes position
   when the content it controls changes or when the loading state changes. Only what sits *below* it may change. (A Gear
   summary above the segment pushed the segment.)
2. **Dynamic or conditional elements go after the controls, not before.** Notices, summaries and hints that exist only in
   some states sit below the navigation and the controls.
3. **A placeholder has the same geometry as the loaded state:** the same row height, alignment and number of lines. Build it
   from the **same component** with placeholder content, not from a parallel layout, so a later change to the row carries
   over. (The Places skeleton was a parallel layout and fell behind when FAH-972 changed the real row.)
4. **Loops run without a seam.** A repeating animation starts and ends off-screen.

This does not forbid the content below the anchor changing between tabs (different rows, different height).
The precedent is the held Edit slot of the Dive top bar ([components.md](components.md) row 3).

## Drawn on the kit sheet (K0, [FAH-751](/FAH/issues/FAH-751))

Per kit sheet K0 every row above has its states drawn as specimens (a proposal until the owner approves the sheet), including the
ones marked `spec` or `new`: button default / pressed / focus / disabled / loading (rows 2); chip and segment (11); switch
default on and off, pressed, focus, disabled, failed change with a danger notice (13); checkbox and radio incl. error;
field default, focus, filled, disabled with reason, error, loading search (7); dialog default, pending confirm, error (8); bottom
sheet default, no-match status, loading (9); top bar default, pressed, focus, loading title (3); bottom bar current, pressed, focus,
three and five destinations (4); list row default, pressed, focus, disabled with reason, skeleton, inline error with retry (12);
summary card figures and loading (6); notice four levels and the loud fill (10); skeleton (16); empty (17); sync line (18);
badge, avatar, avatar menu (14); profile chart default, loading, error (15). **Rule from the sheet:** disabled = `dis-bg` fill and
`dis-fg` text at 4.5:1 plus a reason as text where it is not obvious (Q7); pending never disables (focus and size kept).

**Implemented in K3 (FAH-754).** `Button` fills row 2 in code and its states are captured in the goldens
`button_states_light.png`, `button_states_dark.png`, `button_states_narrow_2x_de_light.png`,
`button_focus_light.png`, `button_focus_dark.png`, `button_pressed_light.png` and `button_pressed_dark.png`.
FAH-830 followed up: the pending spinner stands still with reduced motion, wrapped quiet labels start-align, and a
disabled reason uses the row's width (at most two lines) with the quiet reason on the label edge.

**Implemented in K5 (FAH-756).** `DiveHubBottomBar` fills row 4 in code and its states are captured in the goldens
`bottom_bar_logbook.png`, `bottom_bar_logbook_dark.png`, `bottom_bar_focus.png`, `bottom_bar_five.png`,
`bottom_bar_narrow_2x_de.png`, `bottom_bar_scrolled_1x.png` and `bottom_bar_scrolled_2x.png`. Ripple press and the
navigation-bar inset stay for the D1 device pass. FAH-830 gave the focus ring a 3 dp vertical inset so it clears the
icon; the grey tile behind it is the ripple state layer, not a selected pill.

**Implemented in T1 (FAH-793).** The bottom bar ships the destinations that exist on the five-item-capable
component; Places joined in S8a (FAH-794) and Gear joined in S8b (FAH-795), the shipped five destinations
(Q10, no empty destination). Home is the start destination and shows the bar, and every shipped bar destination is
reachable directly from it. Goldens `bottom_bar_home.png`, `bottom_bar_home_dark.png`, `bottom_bar_logbook.png`,
`bottom_bar_logbook_dark.png`, `bottom_bar_plan.png`, `bottom_bar_places.png`, `bottom_bar_gear.png`,
`bottom_bar_focus.png`, `bottom_bar_five.png` (five-item-capable layout), `bottom_bar_narrow_2x_de.png` (the shipped
five-item bar at 320 dp 2.0× in German, using the string resources), `bottom_bar_scrolled_1x.png` and
`bottom_bar_scrolled_2x.png`.

**Implemented in S8b follow-up (FAH-959).** The Gear bar item shows the due-service count from the stored equipment:
an 18 dp round ink count on the `backpack` icon, "9+" above 9, no count when nothing is due, before the first load or
when never synced, identical on the selected and unselected item; goldens `bottom_bar_due_count.png`,
`bottom_bar_due_count_dark.png` and `bottom_bar_due_count_narrow_2x_de.png` (German 320 dp 2.0×, capped at "9+").

**Implemented in S8a (FAH-794).** Places (A-20) adds the destination's states: default sites light/dark, Dive centres,
search with the polite count line, search no-match naming the query with quiet Clear search, loading (segment and
search real, skeleton rows after 150 ms and hidden "Loading"), empty for sites and centres (no button), never loaded
(info `cloud-off`, disabled Try again with its reason as text), error with per-segment copy and Try again, offline
cached line with the segment's sync time, first-sync progress ("Syncing sites · 40 of 142" with spinner and the 6 dp
`ProgressBar` over rows already held) and long German at 320 dp and 200 % with titles and places wrapping. Goldens
`places_default_light`, `places_default_dark`, `places_centres`, `places_search`, `places_search_empty`,
`places_loading`, `places_empty`, `places_centres_empty`, `places_never`, `places_error`, `places_centres_error`,
`places_offline`, `places_centres_offline`, `places_syncing`, `places_long`, `places_de_narrow_2x` and
`places_centres_de_narrow_2x`. At 320 dp 2.0× in German the `Segment` labels and search hint stay on one line by
shrinking, and the loading rows carry three bars matching the title, meta and count (FAH-942 critique).

**Implemented in S8b (FAH-795).** Gear (A-21) adds the Gear destination's states: mixed/default, due soon, all
clear, several Divers (filter chips), past gear, loading (segment + skeleton rows after 150 ms), empty (no button),
never loaded (offline, disabled Try again with its reason), error (Try again), offline cached (line with the sync
time) and long text; goldens `gear_mixed_light`, `gear_mixed_dark`, `gear_soon`, `gear_allok`, `gear_multi`,
`gear_retired`, `gear_loading`, `gear_empty`, `gear_never`, `gear_error`, `gear_offline`, `gear_long`,
`gear_de_narrow_2x` and `gear_de` (German at normal width with an overdue and a due-soon row).

**Implemented in K4 (FAH-755).** `DiveHubTopBar` fills row 3 in code and its states are captured in the goldens
`top_bar_default.png`, `top_bar_default_dark.png`, `top_bar_focus.png`, `top_bar_pressed.png`,
`top_bar_loading.png`, `top_bar_narrow_2x_de.png` and `top_bar_scrolled.png`. The ⋮ slot (`onMenu`) and the avatar
slot are built as triggers; the ⋮ slot stays available for screens that use it but the Dive page has no overflow menu
(owner decision 2026-12-21: Previous/Next dive are visible ‹ › controls in the top bar beside Edit), and the avatar
slot holds the account menu (F2, a bottom sheet per the owner decision of 2026-12-19).

**Implemented in K6a (FAH-757).** `Tile`, `SummaryCard` and `ListRow` fill rows 5, 6 and 12 in code and their states are
captured in the goldens `tile_states_light.png`, `tile_states_dark.png`, `summary_card_states_light.png`,
`summary_card_states_dark.png`, `summary_card_narrow_2x_de_light.png`, `list_row_states_light.png`,
`list_row_states_dark.png`, `list_row_feedback_light.png`, `list_row_feedback_dark.png` and
`list_row_narrow_2x_de_light.png`. The sheet's F1 additions are in the same components: SummaryCard within/near/over
and loading with one column at 2.0×, DiveRow's second line (sketch + participants) and its stacked figures at ≥150 %.
The row press overlay is captured through the pressed state; the ripple itself and the first-row hairline rule are
composed by the screen and stay for the S1 build and D1 device pass.

**Implemented in K6b (FAH-758).** `FilterChip`, `Segment`, `Switch`, `Badge`, `Avatar`, `AvatarStack` and
`AvatarButton` fill rows 11, 13 and 14 in code and their states are captured in the goldens
`chips_states_light.png`, `chips_states_dark.png`, `chips_narrow_2x_de_light.png`, `switch_states_light.png`,
`switch_states_dark.png`, `switch_narrow_2x_de_light.png`, `badge_avatar_light.png`, `badge_avatar_dark.png` and
`badge_avatar_narrow_2x_de_light.png`. The F1 stack (26 dp, three then +N) and the F2 avatar-menu target (48 dp around
the 34 dp circle, initials capped at 1.2×) are in the same components. Press overlays, the switch halo and focus rings
are captured in the goldens; ripple and device behaviour stay for the S1 build and D1 device pass.

**Implemented in K9 (FAH-762).** `ProfileChart` fills row 15 in code (`ui/components/ProfileChart.kt`), moving
`ProfileChart`, `ProfileTable` and `ScrubReadout` out of `DiveDetailScreen.kt`: the tile holds the plot with depth and
time axes, flat data fill, dashed reference line, surface break band and rows, warm ascent bands, the default
deepest-point/after and live scrub readout in the figure role, the summary and the table alternative. Its goldens are
`profile_chart_light.png` and `profile_chart_dark.png` (limit warning, surface break, ascent bands, tank readout) and
the screen states `dive_profile_scrub.png`, `dive_profile_dark.png`, `dive_profile_pending.png`,
`dive_profile_failed.png`, `dive_surface_breaks.png`, `dive_narrow_2x_profile.png`,
`dive_dark_narrow_2x_profile.png`, `dive_table_narrow_2x.png` and `dive_table_de_narrow_2x.png`. The behaviour tests are
`ProfileChartTest`.

**Implemented in K8 (FAH-761).** `TextField`, `NumberField`, `PasswordField`, `SearchField`, `Dialog` and
`BottomSheet` fill rows 7 to 9 in code and their states are captured in the goldens `fields_states_light.png`,
`fields_states_dark.png`, `fields_states_narrow_2x_de_light.png`, `dialog_default_light.png`, `dialog_default_dark.png`,
`dialog_pending_light.png`, `dialog_error_light.png`, `dialog_error_dark.png`, `dialog_error_narrow_2x_de_light.png`,
`bottom_sheet_default_light.png`, `bottom_sheet_default_dark.png`, `bottom_sheet_search_light.png`,
`bottom_sheet_loading_light.png` and `bottom_sheet_narrow_2x_de_light.png`. FAH-830 moved the 150 ms delay and
400 ms minimum display into the sheet's loading skeleton, using the `Skeleton` mechanism.

**Web (FAH-1058).** The web holds a shown skeleton 400 ms after its 150 ms delay too: `useSkeletonPhase`
(`apps/web/src/ui/Skeleton.tsx`) decides it for every page call site, and the page content waits for it. The 400 ms count starts when the hook shows the bars; a skeleton that mounts later than its hook (a dialog branch) can show for slightly less.

**Implemented in K6c (FAH-759).** `Skeleton` fills row 16 in code with its 150 ms delay, 400 ms minimum display,
1 600 ms pulse, reduced-motion still bars, hidden "Loading…" label and busy state, captured in `skeleton_light.png`,
`skeleton_dark.png` and `skeleton_narrow_2x_de_light.png`; `EmptyState` fills row 17, captured in `empty_state_light.png`,
`empty_state_dark.png` and `empty_state_narrow_2x_de_light.png` (the action's visible edge shares the text edge; at
320 dp and 200% in German the long primary label wraps to two lines and the button grows). The timing unit test is
`SkeletonTest`.

**Used in S1a (FAH-772).** The Logbook and its filter sheet use the kit states above: buttons (row 2), top bar with
the 48 dp filter action (row 3), `SummaryCard` loading with real labels and no digits (row 6), `BottomSheet` for the
filter sheet (row 9), `Notice` warning for a failed refresh (row 10), `FilterChip` selected check marks and disabled
server-only chips offline (row 11), `DiveRow` hairlines, pressed state, skeleton rows and the dashed profile line until the Dive's profile is stored once, with a stored profile staying shown while its samples refresh (row 12; FAH-864),
`AvatarStack` in rows (row 14), `Skeleton` with its 150 ms delay and 400 ms minimum (row 16), and the compact in-tile
empty block (row 17). Goldens: `logbook_loading`, `logbook_sync_starting`, `logbook_sync_starting_dark`,
`logbook_sync_starting_narrow_de`, `logbook_sync_progress`, `logbook_sync_progress_dark`,
`logbook_sync_progress_narrow_de`, `logbook_refresh_error`,
`logbook_filters*`, `logbook_filter_badge*`, `logbook_offline_cached`, `logbook_offline_empty`, `logbook_empty`,
`logbook_no_match`, `logbook_scrolled`, `logbook_profile_pending`, `logbook_de_narrow_2x`, `logbook_dark`,
`logbook_dark_summary`, `logbook_filters_narrow_de_action`, `logbook_default_light`. The syncing tile stays on screen
for the whole first sync, starting with "Syncing your dives…" and an indeterminate bar before phase counts exist (a
short ink segment sliding along the 6 dp track, static at the start with reduced motion; the approved FAH-764 frame
only draws the counted state), then the counted bar; the bar's live region has TalkBack announce the starting
state, the count at each further tenth of the total (rounded up to the next whole dive) and the end, and the bar's
spoken progress advances on the same tenths, while the focused title keeps the exact count; a delayed
server-answered filter shows the loading skeleton on the same 150 ms / 400 ms rule and never leaves the list area
blank (`LogbookScreenTest`).

**Appending pages (FAH-824).** A server-answered logbook filter keeps scrolling like the stored list: `PageFooter`
draws a loading row (`KitSpinner` plus real text) while the next page is in flight, the `Notice` warning with the
compact block below for a failed page (rows already shown stay; Try again retries the same offset), and the
end-of-list line with the total once every page is appended. Goldens `logbook_appending`, `logbook_appending_dark`,
`logbook_appending_narrow_de`, `logbook_page_error`, `logbook_page_error_dark`, `logbook_page_error_narrow_de`,
`logbook_page_end`, `logbook_page_end_dark`, `logbook_page_end_narrow_de`.

**Implemented in S6a (FAH-787).** The instance form (A-03) and sign-in (A-04) use the kit states above: row 2 `Button` disabled with its reason as text ("Enter the address to continue." / "Enter your e-mail and password.") and pending with its spinner and label; row 7 `TextField`/`PasswordField` for the address and credentials, with the error border, icon and text under the field, disabled while busy, and the password eye toggle; row 10 info `Notice` for an ended session; row 12 `SettingsRow` for the instance row (globe, status line with `circle-check`, spinner or `triangle-alert` and text, trailing Check again) and the self-hosted row; row 3's back target in the onboarding top row. Goldens `onboarding_instance_*` and `onboarding_signin_*` record light and dark, English and German, error, checking, unreachable, self-hosted, ended, busy and 320 dp 2.0× German.

**Implemented in S6b (FAH-788).** The loading screen (A-01), update required (A-02), both pending-changes dialogs (A-05, A-06) and the conflicts screen (A-25) use the kit states above: row 2 `Button` primary, secondary, quiet and danger with pending (pressed action keeps its label and shows the spinner, other actions disabled with the reason as text: "Syncing. The other buttons wait until it finishes." / "Saving your choice."); row 8 `Dialog` for both warnings (the sign-out dialog stacks its actions in the content slot with the quiet Cancel centred and the warning `Notice` for a still-waiting queue; the sign-in dialog has quiet Cancel and Danger discard); row 10 `Notice` warning for dropped changes and a waiting queue, alert danger for a failed save; row 5 `Tile` for conflicts and waiting entries; row 12 kit radio rows (22 dp ring, 10 dp dot, 48 dp row) dimmed to `dis-fg` while busy; row 19's local brand lockup on update required and the splash mark/wordmark/slogan with a hidden busy label; row 17's compact in-tile empty block. Goldens `loading_brand_*`, `update_required*`, `pending_sign_out_*`, `pending_sign_in_*`, `conflicts_*` and `writes_notices_en_light` / `writes_queue_en_light` record light and dark, English and German, the dialog states and the 320 dp 2.0× conflicts states.

## Screen-level states

The seven screen states of the brief rules (loading, empty, little data, error, offline or stale, partial, success, plus
good / warning / danger) are listed per screen in the [register](screens.md) rows with the suffix `a`, `b`, … and drawn
per group in the screen briefs. This page covers components only.

## Drawn in the F2 frames (FAH-765)

Row 12 `ListRow` disabled: `Sync now` is dimmed with the reason as text ("Needs a connection."), offline and never-synced status lines
use `cloud-off` plus text (info level, not danger). Row 7 `NumberField`: focus, error (text plus icon below), read-only while saving or offline (disabled tone,
reason as text). Row 8 `Dialog`: confirm pending (spinner, quiet cancel inert) and error (danger notice inside the dialog) for change instance and sign out;
the polling dialog applies at once (no pending). Row 14 `Avatar` as sheet anchor: with the account sheet open the avatar is not pressed (the sheet is modal, the scrim covers it). Row 16: Dive limits loading shows grey value
blocks, real labels, no number, Save disabled with the reason. All are in [FAH-765/mockup.html](FAH-765/mockup.html).

**Implemented in S2 (FAH-776).** Settings and the account menu use the kit states above: row 2 `Button` in the dialog actions
(quiet Cancel, Danger Change instance and Sign out; the informational polling picker and licences close through the named close button) and the pending/error states provided by `Dialog`; row 3 top bar
with the back target on Settings and the account avatar on top-level bars; row 4 bottom bar on the shipped destinations
(then Logbook and Plan; now Home, Logbook and Plan after T1) and hidden on the pushed Settings and Debug screens; rows 5, 12, 14 and 16 in the Settings grouped tiles
and account sheet; row 8 `Dialog` for A-22a to A-22d; row 9 `BottomSheet` for A-09. The account menu records the closed, open,
pressed-row, pending-changes, long-account and 320 dp 2.0× German states in `account_menu_*`; Settings records the default,
syncing, offline, never-synced, long-account and polling states plus the dialogs in `settings_*`. The kit Dialog already covers
the pending and error states (`dialog_pending_light`, `dialog_error_light/dark/narrow_2x_de_light`); the session end has no
failure path today, so the screen shows the default dialog. Goldens are in `apps/android/app/src/test/screenshots/`.


**Implemented in S3b (FAH-779).** Plan (A-15) uses kit states above: row 3 top bar with the account avatar; row 4 bottom bar on the three
shipped destinations (Home, Logbook, Plan); row 5 tile with the F3 frame's 4 dp vertical inset; rows 12 `SettingsRow`s with the press overlay
captured in `tools_index_pressed` and the focus ring from the kit row (`list_row_states_*`; whole row target, min 64 dp); row 14 `Avatar`
for the account target. Goldens `tools_index`, `tools_index_dark`, `tools_index_de`, `tools_index_pressed`, `tools_index_narrow_2x_de`.
The frame's loading, empty, error and offline states are unreachable: the index reads no data and the four tools are fixed.

**Implemented in S3a (FAH-778).** Home (A-10) uses the kit states above: row 2 `Button` (quiet Show all dives, small quiet Try again, secondary Refresh, primary Try again); row 3 top bar with the account avatar; row 5 `Tile`; row 6 `SummaryCard` loading with real labels and grey bars; row 10 `Notice` Warning for due / due soon and the partial and refresh warnings, Danger for overdue, each with the reason as text and an optional `footer` under the body; row 12 `DiveRow` press overlay; row 14 `Avatar`; row 16 `Skeleton` with the 150 ms delay and 400 ms minimum for loading and the first sync; row 17 compact empty block for empty, offline-empty and error. Goldens `home_default_light`, `home_default_dark`, `home_nothing_due`, `home_overdue`, `home_more_due`, `home_next_error`, `home_loading`, `home_syncing`, `home_empty`, `home_little_data`, `home_offline_cached`, `home_offline_empty`, `home_error`, `home_refresh_error`, `home_long`, `home_pressed`, `home_de_narrow_2x`.

**Implemented in S5b (FAH-785).** The gas numbers / bottom time screen (A-16) and Current loadings (A-19) use the kit states above: row 10 `Notice` info (not advice, no dives synced), warning (ppO₂ above the working limit, a recent dive within 48 hours, the no-fly time) and loud danger (outside limits, hypoxic mix); row 7 `NumberField` error under Oxygen for under 16 % oxygen; row 12 `FactRow` with the binding `Badge` (check icon) on each binding limit; row 16 `Skeleton` on the answer tile (the gas answer heading kept as text; the loadings loading state is a skeleton tile, as the F5 frame draws it), 150 ms delay and 400 ms minimum display; row 17 compact empty block for "Nothing to estimate yet.", with no button; row 14 `Badge` for binding; row 11 `FilterChip` for water and gas rule with the check mark; row 13 checkbox variant for oxygen-counts-as-narcotic; row 2 secondary `Button` with `refresh-cw` for Try again. The answer tile repeats the short estimate line with every answer, and an `outside_limits` refusal by depth shows the MOD under the danger notice. Missing loadings stay quiet info lines, a returned zero stays a real zero, and a passed no-fly time is a quiet status line; the sources are `external-link` rows with a 48 dp target. Goldens `tools_gas_default`, `tools_gas_empty`, `tools_gas_hypoxic`, `tools_gas_above`, `tools_gas_recent`, `tools_gas_invalid`, `tools_offline_empty`, `tools_gas_loading`, `tools_gas_store_error`, `tools_assumptions`, `tools_binding`, `tools_outside_limits`, `tools_outside_depth`, `tools_estimate`, `tools_gas_dark`, `tools_gas_narrow_2x_de`, `tools_outside_limits_narrow_2x_de`, `loadings_default`, `loadings`, `loadings_missing_zero`, `loadings_nothing`, `loadings_no_store`, `loadings_fly_past`, `loadings_loading`, `loadings_store_error`, `loadings_dark`, `loadings_narrow_2x_de`.

## Drawn in the F5 frames (FAH-768)

Row 10 `Notice` carries every result level of the four Tools pages: info (not-advice note, no dives synced, still syncing), warning (a dive within 48 hours, ppO₂ above the working limit, the rule leaves less than rock bottom, the no-fly time), danger loud (does not fit, outside limits, hypoxic mix); the safe result (the plan fits) is a calm `circle-check` line, never a loud notice. Row 7 `NumberField`: error under the field with text and icon (oxygen under 16 %). Row 16 `Skeleton` on the answer tile only (labels stay real text, no placeholder digits, nothing reads good while loading); the pages read the local store, so the skeleton appears only after 150 ms. Row 17 `EmptyState`: nothing to estimate, no Divers synced, nothing chosen yet. Row 12 `FactRow`: a negative margin draws an `octagon-alert` with the red value. All in [FAH-768/mockup.html](FAH-768/mockup.html).

**Implemented in S5a (FAH-784).** The Gas plan (A-17) and Lead estimate (A-18) use the states above: row 2 `Button` Secondary with `plus` and Quiet small with `trash` + "Remove"; row 3 top bar with back; row 5 `Tile`; row 7 `NumberField` / `TextField` labels above with suffix units and help (the plan error is a danger notice in "The answer"); row 10 `Notice` title-only and with body, loud danger for does-not-fit and outside limits, warning for below rock bottom / a Dive within 48 hours / missing material, info for the not-advice note, no-decompression note, no Divers, syncing and no number (the syncing notice uses `refresh-cw`), and the calm `circle-check` line for a plan that fits; row 11 `FilterChip` selection chips with the check mark; row 12 `FactRow` with the negative margin as `octagon-alert` in danger; row 14 `Badge` "Controls the plan"; row 16 `Skeleton` on the answer tile after 150 ms and at least 400 ms, with the static title as real text and no placeholder digits. The lead shows the weight check in every non-loading state, including no number and empty, as the client contract asks. Goldens `gas_plan_empty`, `gas_plan_fits`, `gas_plan_fits_dark`, `gas_plan_fits_narrow_2x_de`, `gas_plan_does_not_fit`, `gas_plan_below_rock_bottom`, `gas_plan_outside`, `gas_plan_turn`, `gas_plan_loading`, `gas_plan_store_error`, `lead_estimate`, `lead_estimate_dark`, `lead_estimate_narrow_2x_de`, `lead_empty`, `lead_no_number`, `lead_no_number_syncing`, `lead_rule_only_syncing`, `lead_missing` and `lead_store_error`; `icons_light` / `icons_dark` gain `trash`. Status stays `old` until the running-app critique (D5).

**Implemented in S7b (FAH-791).** Debug (A-24) uses the kit states above: row 3 top bar with back; row 5
`SettingsTile`; row 12 `SettingsRow`s with the 48 dp whole-row target, press overlay and focus ring from the kit
(plain rows for Diagnostics and Push, the Sync queue as a button row with chevron; Report a problem dimmed to `dis-fg`
with its reason as text while diagnostics is off, empty or reporting; Share local logs enabled in every state),
status lines with a 16 dp Lucide shape (`circle-check` good, `info` / `bell-off` / `clock` info, `triangle-alert`
warning; polite live region) including the queue warning when failed or conflicted entries need a look; row 16
`Skeleton` for the checking status line (150 ms delay, 400 ms minimum); row 10 `Notice` for the report result (good
sent, warning limited, info offline with `cloud-off`, danger failed/disabled, `announce`); row 2 quiet `Button`
"Allow notifications" under the push row when permission is missing; an in-tile entries block for the latest captured
entries, whose texts are the raw stored diagnostic log lines (English and unlocalised, only the heading is translated).
Goldens `settings_debug_*` (24) record the frame's states: default (light and dark, English and German),
checking, off, no entries, reporting, sent, limited, report offline, report failed, push off / permission light and dark /
failed / unknown, diagnostics 2× light and dark, queue attention, long German, narrow 2x and bottom spacing. Status
stays `old` until the running-app critique (D7).

## Drawn in the F4 frames (FAH-767)

**Implemented in S4a (FAH-781).** The Dive edit form uses the kit states above: row 2 `Button` Save disabled with the
reason as text ("No changes to save."), pending with the "Saving" label, and enabled; failed save and cylinder errors
as danger `Notice`s above the Save bar; row 7 fields with the error icon under the field (end pressure above start,
oxygen plus helium over 100 %, measured by twice), the inline `edited · recording` hint with its quiet small button, and
the loading skeleton (real group headings and labels, grey value blocks in the field looks, no Save bar); row 16 loading
through `Skeleton` (150 ms delay, 400 ms minimum); empty sections for no participants, no cylinders, no site and no lead
with their Add actions; the not-found `Tile` with `Try again`. S4b (FAH-782) completes rows 8 and 9 for Dive edit: the
add-participant sheet's role chips, search hint, searching status with skeleton rows (150 ms delay), offline info notice,
failed warning notice, no-match/no-other-divers notes and privacy footer; the role sheet and site picker's radio rows
(22 dp ring, 10 dp dot, 48 dp row, press and focus) that apply and close, the site no-match "Clear the search"; the date
dialog's Material calendar inside kit chrome; the time dialog's two 96 × 72 dp fields with minute/hour error as Set's
disabled reason text and the 24-hour note when valid; the leave dialog with quiet "Keep editing" and danger "Discard",
stacked full width with centred labels at 2.0×. New text is only the date/time dialog labels, note and errors. Offline for the form itself is unreachable (local-first).
Status stays `old` until the design critique on a running-app capture with the approved frame side by side.

Dive edit ([FAH-767/mockup.html](FAH-767/mockup.html)): row 2 `Button` Save disabled with the reason as text ("No changes to save."), pending ("Saving"), and
enabled; a failed save and cylinder errors as danger notices above the Save bar; row 7 fields with error (text plus icon below: end pressure above start,
oxygen plus helium over 100 %, an invalid minute); `edited · recording` hint; row 16 loading with real labels and no Save bar; empty sections
(no participants, no cylinders, no site, no lead) with their one action; the not-found `EmptyState`. Row 9 sheets: search hint, searching (status line
plus skeleton rows), offline (info notice), failed (warning notice), no match, no other divers, long names. Row 8 dialogs: pressed, long German at 2.0x
(stacked actions), invalid time. Offline for the form itself is unreachable (local-first).
