---
title: Android screen register
summary: One row per screen, dialog, sheet and reachable state of the Android app, with its approved mockup frame, build status, source and notes (FAH-746).
status: draft
date: 2026-12-19
---

# Android screen register

The register of the Android app ([plan](ANDROID-PLAN.md), [kit](components.md), [states](states.md)). It counts what is
redesigned: a row's status says how far the build follows the approved mockup
([`mockup.html`](mockup.html), approved 2026-12-14). A row without a frame is **frame work**: it gets its own approved
frame before it is built.

## How a status was determined

| Status | Meaning | Evidence used |
|---|---|---|
| `kit` | Built from the kit and equal to the approved frame | needs a device capture; **no row has it** |
| `redesigned` | Follows the new mockup (tiles, summary card, five-destination bar) | needs a device capture; **no row has it** |
| `old` | Follows the previous look (one sheet, hairline sections, accent section headings, three-tab bar) | the Roborazzi golden **and** the code (route, composable) |
| `unknown` | Not judged | no golden, or code does not decide it |

**Evidence and its limits.** Statuses started from code and goldens (JVM renders). The QA device pass
([FAH-748](/FAH/issues/FAH-748): 144 screenshots of build `ead49cf2` on the Pixel 7 Pro, light and dark, font scale 1.0× and
2.0×, German for A-11, A-13 and A-22, a scrolled state for Logbook and Settings; report and manifest attached there) now backs
them. **I looked at 5 of the 144 captures** (Logbook scrolled, Dive detail, Settings, the Discard dialog of Dive edit, all dark
1.0× English) and they show the old design as the goldens did; the other captures are not judged by me. QA found no clipping,
content under a bar or wrong inset, and no crash, in the captured states. So `old` rows below carry *seen on device* only where
named; the rest stay *seen on golden*. No row is `kit` or `redesigned` (none follows the approved frame).
Reachability on the device (QA): A-25 only its empty state; A-26 live camera plus one outcome through "Paste a code instead";
A-15 has no scrolled state (the four tool rows fit); A-05, A-06, A-10, A-20, A-21, A-23 were not requested (A-10, A-20, A-21,
A-23 have no route).
The shell facts are *measured* in code: `DiveHubBottomBar.kt` has 3 destinations; there are no Home, Plan (as a
destination), Places or Gear routes ([`AppRoutes.kt`](../../apps/android/app/src/main/kotlin/dev/divehub/android/ui/navigation/AppRoutes.kt)).

Source column: `exists: <file>` (app has it today), `new` (the mockup or the fixed decisions add it),
`unreachable: <reason>`. Frame column: a screen of `mockup.html` (`?screen=<name>&device=android`) or `none`.
Golden names are files in `apps/android/app/src/test/screenshots/`.

## Shell and entry

| id | Screen | Mockup frame | Status | Source | Notes |
|---|---|---|---|---|---|
| A-01 | Loading (brand splash while the session loads) | none | unknown | exists: `ui/DiveHubApp.kt` `LoadingScreen` | goldens `loading_brand_*`; system splash is `ic_splash_mark`. Frame work (small). |
| A-02 | Update required | none | old | exists: `ui/DiveHubApp.kt` `UpdateRequiredScreen` | golden `update_required`, `_de`. Frame work. |
| A-03 | Instance form (first run) | none | old | exists: `ui/DiveHubApp.kt` `InstanceForm` | goldens `onboarding_instance_*`. Frame work. Field, button, error text, reachability line. |
| A-04 | Sign-in | none | old | exists: `ui/DiveHubApp.kt` `SignInForm`, `PasswordField` | goldens `onboarding_signin_*` (incl. unreachable). Frame work. |
| A-05 | Dialog: pending changes on sign-out | none | old | exists: `ui/PendingWarningDialog.kt` (Material `AlertDialog`) | golden `pending_sign_out_en_light`. Destructive confirm: kit `Dialog` + `Danger` button. |
| A-06 | Dialog: pending changes on sign-in | none | unknown | exists: `ui/PendingWarningDialog.kt` | no golden found. |
| A-07 | Bottom bar (all signed-in top-level screens) | `start` and all (bar) | old | exists: `ui/navigation/DiveHubBottomBar.kt` | **3 destinations shipped (Logbook, Tools, Settings) on a 5-item-capable bar (Q10)**, not the 5 fixed (Home, Logbook, Plan, Places, Gear) yet. Custom `DiveHubBottomBar`: flat 72 dp card bar with 1 dp `line` on top, no pill, Lucide icons via `DiveHubIcon` at stroke 2.0, selected = `text` + label weight 600, others `muted`, 11 sp labels capped at 1.2×, edge-to-edge nav inset. Goldens `bottom_bar_*` incl. dark, focus ring, 320 dp 2.0× German and scrolled content at 1.0× and 2.0×. Edge component. Status stays `old` until a build with the new bar gets a device capture. **Seen on device (old build)** (Logbook and Dive detail, scrolled, dark): Material pill indicator on the current item, filled Material icons, blue-tinted bar tone; content scrolls under the bar without clipping (QA). |
| A-08 | Top bar (all screens) | `settings`, `logbook` (android top bar) | old | exists: `ui/DiveHubTopBar.kt` | Custom `DiveHubTopBar` built in K4: 56 dp frame-tone flat bar, Lucide `chevron-left` back and `ellipsis-vertical` ⋮ slot at 48 dp, 20 sp / 500 title (`topBarTitle`), focus ring and press overlay, stacked title at 150 % left-aligned to the gutter, title skeleton after 150 ms, slots for the ⋮ menu and avatar (sheet content stays with the screen tickets; menus are bottom sheets). Goldens `top_bar_*` incl. scrolled content and 320 dp 2.0× German. Edge component. Status stays `old` until a build with the new bar gets a device capture. **Seen on device (old build):** back arrow, title and edit pencil are Material filled icons; no clipping (QA). The Dive page holds the Edit slot while writability is still loading (FAH-840, as the ⋮ slot does while the title loads); arrows stay fixed on a switch, a read-only server drops the slot after loading, and a Dive that failed to load or is missing shows neither the action nor the slot. |
| A-09 | Account menu (avatar/⋮: Settings, account, sign out) | `menu` in FAH-765 (closed, open, pressed item, pending changes, long name) | old | new | Fixed decision: Settings and the account sit in the avatar menu on a phone. Android has Settings as a tab today. Owner decision 2026-12-19: a modal bottom sheet (kit `BottomSheet`), not a dropdown; handle, header block (name, email, instance), Settings, Sign out, 48 dp rows. Drawn in FAH-765 (open, closed, pressed row, pending changes, long text). The top bar's avatar slot is built in K4; the sheet content is built with S2 and K8. |

## Top-level destinations

| id | Screen | Mockup frame | Status | Source | Notes |
|---|---|---|---|---|---|
| A-10 | Home (start): four-figure card, next step, recent dives | `start` | old | new | No route. Start destination is the logbook (`AppNavHost.kt`). Data: needs a client-contract line ([clients.md](../spec/clients.md)). |
| A-11 | Logbook | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=logbook) `logbook`, state `default` (F1, approved 2026-12-19) | old | exists: `ui/logbook/LogbookScreen.kt` | Built from the kit in S1a (FAH-772): top bar with the filter action and its selected count, applied filters as selected `FilterChip`s above the summary, the four-figure `SummaryCard` (Dives, Under water, Deepest, Last dive), month groups as a `LogbookRowsTile` of kit `DiveRow`s (number, site or day, facts, depth and duration, flat data-tone profile sketch, 26 dp `AvatarStack`), and a tile-based empty block. The screen root provides the theme's `onBackground` as `LocalContentColor`, so the figures, row titles and depths stay legible in the dark scheme; `logbook_dark_summary` adds a luminance assertion on the dark summary golden. As in the F1 `filtered` frame, the summary keeps the all-dive totals and the result line under it gives the filtered count. Goldens `logbook_dark`, `logbook_dark_summary`, `logbook_default_light`; status stays `old` until the design critique on a running-app capture (D1, FAH-774). |
| A-11a | Logbook: loading (skeleton), delayed 150 ms | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=logbook) `logbook`, state `loading` and `syncing` (F1, approved 2026-12-19) | old | exists: `LogbookScreen.kt` `LoadingSkeleton`, `SyncingSkeleton`, `SkeletonDiveRow` | Loading is the kit `Skeleton` (real labels, 150 ms delay, 400 ms minimum) with the summary card, a month-heading bar and five row bars; the first sync is a progress tile with the 6 dp ink bar and three skeleton rows. The syncing tile is shown for the whole first sync — including the live-stream connect refresh and before any counts are known ("Syncing your dives…" with an indeterminate bar: a short ink segment sliding along the track, static at the start with reduced motion), then with the phase count — and the list reads the store as soon as the sync ends. Every state without a list, an error or the offline notice draws the loading/syncing skeleton, never an empty background. A delayed server-answered filter keeps the skeleton timing rule too (150 ms delay, 400 ms minimum, never blank). Goldens `logbook_loading`, `logbook_sync_starting`, `logbook_sync_starting_dark`, `logbook_sync_starting_narrow_de`, `logbook_sync_progress`, `logbook_sync_progress_dark`, `logbook_sync_progress_narrow_de`. |
| A-11b | Logbook: offline with cache / offline empty | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=logbook) `logbook`, state `offline-cached` and `offline-empty` (F1, approved 2026-12-19) | old | exists: `LogbookScreen.kt` `LogbookSyncLine`, `OfflineState` | Offline cached shows the cloud-off sync line above the summary and the list; offline empty is the tile with the primary Try again button. Goldens `logbook_offline_cached`, `logbook_offline_empty`. |
| A-11c | Logbook: error, refresh error | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=logbook) `logbook`, state `error` and `refresh-error` (F1, approved 2026-12-19) | old | exists: `LogbookScreen.kt` `ErrorState`, `RefreshErrorNotice` | Error is the tile with the primary Try again button; a failed refresh keeps the list with a warning `Notice` above the summary (short body `Showing the last sync.`, two lines at 1.0×) and a quiet Try again. Goldens `logbook_error`, `logbook_dark_error`, `logbook_refresh_error`. |
| A-11d | Logbook: empty, no match for filters | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=logbook) `logbook`, state `empty` and `no-match` (F1, approved 2026-12-19) | old | exists: `LogbookScreen.kt` `EmptyTile` | Empty is the tile with Refresh (secondary) and its icon; no match shows the applied chips above a tile that names the filters and offers the primary Show all dives. Goldens `logbook_empty`, `logbook_no_match`. |
| A-11e | Logbook: appending pages, scrolled, profile pending, polling | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=logbook) `logbook`, state `paged`, `profile-pending` and `long` (F1, approved 2026-12-19); pager replaced by appending on scroll (owner request 2026-12-21, FAH-824) | old | exists: `LogbookScreen.kt` `PageFooter`, `LogbookDiveRow` | A server-answered filter keeps the continuous list: the applied filters, the summary and the matching-count line above month groups, and the next API page appended as the list nears its end. The footer shows a loading row while the page is in flight, an inline warning `Notice` with a quiet Try again below it for a failed page (the rows already shown stay), and the end of the list stated by its total. A pending profile draws the dashed sketch line and says Profile syncing; each Dive clears its marker and draws its sketch as soon as its `profiles:<id>` checkpoint lands (the list follows the sync progress's revision bumps), without waiting for the whole background profiles phase, and a Dive refetched on opening reports pending until its series return. Goldens `logbook_appending`, `logbook_appending_dark`, `logbook_appending_narrow_de`, `logbook_page_error`, `logbook_page_error_dark`, `logbook_page_error_narrow_de`, `logbook_page_end`, `logbook_page_end_dark`, `logbook_page_end_narrow_de`, `logbook_scrolled`, `logbook_de_narrow_2x`, `logbook_profile_pending`, `logbook_polling_narrow_2x`, `logbook_numbers`, `logbook_synced`. |
| A-12 | Sheet: logbook filters | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=filters) `filters`, state `default`, `applied` and `offline` (F1, approved 2026-12-19) | old | exists: `LogbookScreen.kt` `FilterSheet` (kit `BottomSheet`) | Rebuilt in S1a (FAH-772) on the kit `BottomSheet`: title, offline note with server-only chips disabled, wrapped kit `FilterChip`s with counts, the result line in `label` on `onSurface`, a quiet Clear all when filters are applied and one primary Show N dives / Show all dives that closes the sheet. The sheet content scrolls; at 320 dp and 200 % in German `logbook_filters_narrow_de` shows the checked chip and `logbook_filters_narrow_de_action` shows the primary action fully reachable. Goldens `logbook_filters`, `logbook_filters_applied`, `logbook_filters_offline`, `logbook_filters_dark`, `logbook_filters_narrow_de`, `logbook_filters_narrow_de_action`, `logbook_filter_badge*`. |
| A-13 | Dive detail | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=dive) `dive`, state `default` (F1, approved 2026-12-19) | old | exists: `ui/dive/DiveDetailScreen.kt` | Built from the kit in S1b (FAH-773): top bar (back, "Dive N", Previous and Next dive as visible ‹ › controls, Edit when writable), site heading, four-figure `SummaryCard` (max depth, duration, gas used, average depth), kit `ProfileChart`, and `Tile` sections for details, cylinders, weighting, recordings, notes, participants and position. There is no ⋮ on the Dive page; the unavailable arrow at an end of the list is disabled, muted, and says "No previous dive in this list" / "No next dive in this list" as its TalkBack state (owner decision 2026-12-21, overriding the F1 frame's overflow menu; swipe unchanged; list-neutral per ADR 0042). A swipe's neighbour page draws the pending profile tile, so the chart slot is reserved from its first frame instead of the chart being absent while the neighbour drags in; the rest of the tile (readout, caption, table) still arrives with the loaded profile, and the arrows keep their place while the Edit slot is loading (FAH-840). Goldens `dive_default`, `dive_first`, `dive_last`, `dive_dark`, `dive_edit_action_de_narrow_2x`, `dive_edit_slot_loading*`; status stays `old` until the design critique on a running-app capture. |
| A-13a | Dive: loading, error, not found | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=dive) `dive`, state `loading`, `error` and `not-found` (F1, approved 2026-12-19) | old | exists: `DiveDetailScreen.kt` `Loading`, `NoContent` | Loading is the kit skeleton layout (real labels, 150 ms delay); error/offline use the kit `EmptyState` tile with one primary action, and not-found leads back to the logbook. A failed or missing Dive has no Edit action even on a writable server (FAH-840). Goldens `dive_loading*`, `dive_error*`. |
| A-13b | Dive: offline cached / offline empty | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=dive) `dive`, state `offline-cached` and `offline-empty` (F1, approved 2026-12-19) | old | exists | Offline cached keeps the sync line above the dive; offline empty is the empty-state tile with Try again. Goldens `dive_offline_*`. |
| A-13c | Dive: profile states (pending, failed, scrub, table) | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=dive) `dive`, state `profile-pending`, `profile-failed`, `scrub` and `table` (F1, approved 2026-12-19) | old | exists: `DiveDetailScreen.kt` `Profile`, using the kit `ui/components/ProfileChart.kt` (K9 moved `ProfileChart`, `ProfileTable` and `ScrubReadout` out of the screen) | goldens `dive_profile_*`, `dive_table_*`, `dive_surface_breaks`. Chart (K9): tile, flat low-opacity data tone, axes, dashed average/reference line, crosshair readout; pending uses the kit tile, a 150 dp chart skeleton slot reserved from the first frame (150 ms delay, hidden Loading state) and the kit info notice, and a neighbour page always draws it until its profile is read (only the chart slot is reserved; readout, caption and table still arrive with the loaded profile); failed uses the kit tile and warning notice (keeps the values above, no retry). The summary sentence is the chart's TalkBack text (test `the profile summary sentence is the TalkBack text`). |
| A-13d | Dive: limit near / exceeded (warning / danger notice) | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=dive) `dive`, state `limits-ok`, `limits-near` and `limits-over` (F1, approved 2026-12-19) | old | new | Android has no limit state ([ADR 0094](../decisions/0094-exceeded-limit-is-danger.md)). Needs the user's limits on the client; built in FAH-800. |
| A-13e | Dive: no recording, SAC missing, water mismatch, time-zone note, surface breaks | [`FAH-764/mockup.html`](FAH-764/mockup.html?screen=dive) `dive`, state `no-recording`, `sac-missing`, `water-mismatch`, `tz-note`, `surface-breaks` and `long` (F1, approved 2026-12-19) | old | exists | goldens `dive_no_recording`, `dive_sac_missing`, `dive_water_mismatch`, `dive_time_zone_note`, `dive_surface_breaks`. No recording is a notice in the Recordings tile; SAC missing is "Not known" with its reason; a water mismatch is a warning notice above Details; the time-zone note sits under Start; surface breaks stay in the profile. |
| A-14 | Dive edit | none | old | exists: `ui/dive/DiveEditScreen.kt`, `DiveEditGearFields.kt` | 1 700 lines; goldens `dive_edit_*`. Frame work (large). Uses Material `OutlinedTextField` (9 call sites in screens). |
| A-14a | Sheet: add participant (search) | none | old | exists: `DiveEditScreen.kt` `AddParticipantSheet` | goldens `dive_edit_participant_*`. |
| A-14b | Sheet: participant role | none | old | exists: `RoleSheet` | golden `dive_edit_de_narrow_2x_participant_role`. |
| A-14c | Sheet: site picker | none | old | exists: `SitePickerSheet` | goldens `dive_edit_site_picker*`. |
| A-14d | Dialog: date and time picker | none | unknown | exists: `StartField` (`DatePickerDialog`) | no golden found. Platform picker: decide whether it is restyled (open). |
| A-14e | Dialog: leave with unsaved edits | none | old | exists: `DiveEditScreen.kt` (`AlertDialog`) | no golden; **seen on device** (dark 1.0×): Material dialog, filled salmon "Discard" button, accent text "Keep editing"; the form behind it uses outlined fields with a notched label. |
| A-15 | Plan (Tools index) | none | old | exists: `ui/tools/ToolsScreen.kt` `ToolsIndexScreen` | Mockup has the **Plan** destination in the bar but no Plan frame. Golden `tools_index`. Frame work. |
| A-16 | Tool: bottom time and gas answer | none | old | exists: `ToolsScreen.kt` `BottomTimeBody`, `GasBody` | goldens `tools_*`. Safety-relevant limits: notice levels apply ([DESIGN.md](../../DESIGN.md#status-colours-and-notices)). Frame work. |
| A-17 | Tool: gas plan (fits / does not fit / below rock bottom / outside limits) | none | old | exists: `ui/tools/GasPlanScreen.kt` | goldens `gas_plan_*`. Result states are warning/danger: needs frames. |
| A-18 | Tool: lead estimate | none | old | exists: `ui/tools/LeadEstimateScreen.kt` | goldens `lead_*`. |
| A-19 | Tool: current loadings | none | old | exists: `ui/tools/LoadingsScreen.kt` | goldens `loadings*`. |
| A-20 | Places (dive sites, dive centres segment) | `places` | old | new | No Android route; no Android data store for sites (check [clients.md](../spec/clients.md)). |
| A-21 | Gear (equipment) | none | old | new | **Fixed destination with no frame**; no Android route. Frame work. |

## Settings and system

| id | Screen | Mockup frame | Status | Source | Notes |
|---|---|---|---|---|---|
| A-22 | Settings (grouped cards: icon, title, subtitle, chevron) | `settings` in FAH-765 | old | exists: `ui/settings/SettingsScreen.kt` | **Seen on device** (dark 1.0×) and golden `settings_en_dark`: sections with **accent-coloured headings** (breaks "accent means click"), no icons, no cards, no chevrons except some rows. |
| A-22a | Settings: polling interval picker (dialog) | `dialogs` in FAH-765 | old | exists: `SettingsScreen.kt` | goldens `settings_polling_*`. |
| A-22b | Dialog: change instance | `dialogs` in FAH-765 (pending, error) | unknown | exists: `SettingsScreen.kt` (`AlertDialog`) | no golden found. |
| A-22c | Dialog: sign out | `dialogs` in FAH-765 (pending, error) | unknown | exists: `SettingsScreen.kt` (`AlertDialog`) | no golden found. |
| A-22d | Dialog: open-source licences (long text) | `dialogs` in FAH-765 (scrolling list) | unknown | exists: `SettingsScreen.kt` (`AlertDialog`, licences list incl. Poppins OFL) | mockup `text` is a reading page; the app shows a dialog. If the typeface changes, the licence list changes. |
| A-22e | Settings: offline / connection status | `settings` in FAH-765 (offline, never synced) | old | exists: `SettingsScreen.kt` `ConnectionStatus` | goldens `settings_offline_en_light`. |
| A-23 | Settings: Dive limits (depth, ppO₂) | `limits` in FAH-765 (frame only; build in FAH-800) | old | new | No Android screen. Depends on the client duty for user limits. |
| A-24 | Settings: Debug (diagnostics, queue, push) | none | old | exists: `ui/settings/SettingsDebugScreen.kt` | goldens `settings_debug_*`. Low priority; can follow the kit without its own frame if the owner agrees (open). |
| A-25 | Conflicts: device vs hub decision | none | old | exists: `ui/writes/ConflictsScreen.kt` | goldens `conflicts_*`, `writes_*`. Notice levels apply. Frame work. |
| A-26 | Scan (QR): live camera, candidates, refused, outcomes | none | old | exists: `ui/scan/ScanScreen.kt`, `CameraScanner.kt` | goldens `scan_*` (15). Camera chrome is a fixed dark scene (`CameraChrome`); light/dark equal does not apply to the viewfinder. Frame work. |
| A-27 | Notices (info, good, warning, danger) | `notices` | old | exists: `ui/components/Notice.kt`, `tools/ToolsScreen.kt`, `tools/GasPlanScreen.kt`, `tools/LeadEstimateScreen.kt`, `tools/LoadingsScreen.kt`, `writes/WriteQueueLine.kt` | Four-level kit `Notice` built in K7 (icon shape per level, loud fill on warning/danger, live region only with `announce`); tools and the write queue use it. Status stays `old` until the screens are rebuilt from their frames and device-captured. |
| A-28 | Push notification (system UI) | none | unknown | unreachable: drawn by the system (`notifications/DiveNotifications.kt`) | Not part of the screen kit; text and icon only. |
| A-29 | Launcher icon, splash mark | none | unknown | exists: `ic_launcher_foreground`, `ic_splash_mark` | Brand, not kit. Golden `launcher_icon`. |

## Fidelity of the current app

Seen on goldens (not on the device): **no screen follows the approved mockup.** Every row with a frame
(`A-10`, `A-11`, `A-13`, `A-20`, `A-22`, `A-23`, bars `A-07`/`A-08`) is `old` or does not exist. The theme tokens already
match the *previous* design (`Theme.kt`), which differs from the mockup's working palette
([open question Q4](ANDROID-PLAN.md#open-questions-and-requests)).

Counts (code, `grep` at this commit): 8 `AlertDialog`, 4 `ModalBottomSheet`, 12 `FilterChip`, 9 `OutlinedTextField`,
9 `CircularProgressIndicator`, 13 `HorizontalDivider`, 10 `IconButton` and 30 `TextButton` call sites in screens outside
`ui/components/`; 151 literal `.dp` values outside `Spacing`; 2 literal `RoundedCornerShape(n.dp)`. These are the
baseline for the [gate check](ANDROID-PLAN.md#foundation-breakdown-proposal).

**Totals (49 rows):** `kit` 0, `redesigned` 0, `old` 41, `unknown` 8. 14 rows have a mockup frame (or part of one) and
35 have `none`. **Frame work: 33 rows** need an approved frame before they are built (the 35 `none` rows minus A-28 and
A-29, which the system or the brand draws): A-01 to A-06, A-11b to A-11e, A-12, A-13a, A-13b, A-13e, A-14 with A-14a to A-14e,
A-15 to A-19, A-21, A-22a to A-22c, A-22e, A-24 to A-26. A-09 has only the closed ⋮ in the frame, and A-11a only the
default logbook, so both need state frames as well. The grouping for the ticket cut is in the [plan](ANDROID-PLAN.md).
