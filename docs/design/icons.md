---
title: Android icon mapping
summary: Which icon family the mockup and ADR 0018 use, the mapping of every mockup icon to Lucide and to the Android drawable, and the K2 conversion to Lucide stroke-2 vector drawables (FAH-746, K2 FAH-753).
status: draft
date: 2026-12-19
---

# Android icon mapping

## What the sources use (checked, not assumed)

| Source | Family | Evidence |
|---|---|---|
| [ADR 0018](../decisions/0018-icons-and-motion.md) (accepted 2026-10-03, owner chose Lucide over Phosphor) | **Lucide** (`lucide-react`, ISC), 24 px grid, **2 px** stroke, always beside text | ADR text |
| Web app today | Lucide 1.51.0 via `apps/web/src/ui/Icon.tsx` (names by meaning: `back = ChevronLeft`, `tools = Wrench`, `logbook = BookOpen`, `equipment = Backpack`, `site = MapPin`) | code |
| [DESIGN.md](../../DESIGN.md) decisions | "Settings icon: gear, **Lucide's cog**, outline, one stroke weight" (fixed) | text |
| Approved mockup (`mockup.html`, 26 `<symbol>` drawings) | **Outline icons drawn by hand in Lucide's style**: 24 grid, round caps and joins, stroke **1.75** (selected bar item 2.25). Not copied from Lucide: no symbol is path-identical to the installed Lucide icon | *measured*: path comparison in [`icons/compare.mjs`](icons/compare.mjs) (0 of 26 equal) and the CSS `svg{stroke-width:1.75}` |
| Android app today | **Material filled** vector drawables (`res/drawable/ic_*.xml`: `ic_bottom_bar_logbook` = Material list, `ic_arrow_back` = Material arrow, `ic_filter`, `ic_camera`, `ic_image`, `ic_torch_*`) and `Icons.Filled.*` (Check, Close, Edit, KeyboardArrowDown/Right, ExitToApp: 6 uses) | *measured*: `pathData` and `grep` |

So the Android app matches neither the mockup nor ADR 0018 today: it is a third family (filled Material). The mockup
drawings are close to Lucide in style but are not Lucide, and the mockup's cog differs from Lucide's current `settings`
although DESIGN.md calls it "Lucide's cog".

## Decided (owner, relayed 2026-12-19; the owner confirms on the approval card)

1. **Family: Lucide**, the same set as the web, converted to Android `VectorDrawable` (outline: `strokeWidth`, round cap and
   join, tint from the content colour) in `res/drawable/`, one file per icon, ISC attribution added to the licence list.
   Same as NomadTrack. One set on web and Android keeps names by meaning in one place.
2. **Stroke 2.0**, which is [ADR 0018](../decisions/0018-icons-and-motion.md) as written: **no ADR change**. The mockup's own
   drawings (stroke 1.75) are not a library and are not used; the icon sheet below is redrawn at stroke 2.
3. **Gear (tank): `backpack`**, as on the web (checked: `apps/web/src/ui/Icon.tsx`, `equipment: Backpack`). Lucide has no scuba
   tank.
4. Icon-only use stays an exception (names in the spec); decorative icons are hidden from TalkBack.

**Changed from the mockup** (deliberate; reason: same family and the ADR as written): icon drawings (mockup hand-drawn → Lucide)
and stroke (1.75 → 2.0). Settled on the kit sheet (K0; decided (owner), card confirmation pending, owner via chat 2026-12-19): the selected bottom-bar item is marked by **label weight 600 and `text` colour, icon stays
at stroke 2.0** (option B, stroke 2.5, is drawn beside it and rejected because it breaks "one stroke weight"). Sheet: [FAH-751/mockup.html](FAH-751/mockup.html), icons drawn there come from the installed Lucide 1.51.0 at stroke 2.

## Mapping

The **approved drawing** is Lucide 1.51.0 at **stroke 2** (owner decision 2026-12-19); the mockup's hand-drawn symbols
(stroke 1.75) are kept in the comparison only as the "before" reference. *Seen* = on the FAH-746 sheets
(`FAH-746-icons-light.png`, `FAH-746-icons-dark.png`), where `close` meant same meaning and nearly the same silhouette
and `different` meant same meaning, visibly different drawing. The **K2 verdict** compares the converted Android
`VectorDrawable` with the approved Lucide drawing side by side in light and dark (`icons/compare.mjs`; sheets
`FAH-753-icons-light.png`, `FAH-753-icons-dark.png` and `icons.json` attached to [FAH-753](/FAH/issues/FAH-753)).

| Mockup id | Meaning | Lucide (approved drawing) | Android before | Android after (K2) | K2 verdict | Notes |
|---|---|---|---|---|---|---|
| home | Home destination | `house` | none | `ic_house.xml` | **exact** | new; mockup vs Lucide close (Lucide adds a door) |
| book | Logbook destination | `book` | `ic_bottom_bar_logbook` (Material list) | `ic_book.xml` | **exact** | mockup vs Lucide close (Lucide taller, same cover/spine idea); web uses `BookOpen` for logbook: keep web or switch? Align both in the kit ticket |
| tools | Plan destination | `wrench` | `ic_bottom_bar_tools` (Material build, filled) | `ic_wrench.xml` | **exact** | mockup vs Lucide different (Lucide wrench is larger, open jaw); the Plan destination has a wrench in web too |
| gear | Gear destination | `backpack` | none | `ic_backpack.xml` | **exact** | tank → backpack decided (web parity); mockup vs Lucide different (tank ≠ backpack) |
| settings | Settings (row, avatar menu) | `settings` | `ic_bottom_bar_settings` (Material tune sliders) | `ic_settings.xml` | **exact** | DESIGN.md says "Lucide's cog": satisfied by Lucide; mockup vs Lucide close (same cog, different tooth count) |
| back | Back arrow, detail screens | `chevron-left` | `ic_arrow_back` (Material arrow with shaft) | `ic_chevron_left.xml` | **exact** | rule 12 says "back arrow"; mockup and web draw a chevron; mockup vs Lucide close |
| more | Overflow menu | `ellipsis-vertical` | none (text actions) | `ic_ellipsis_vertical.xml` | **exact** | mockup vs Lucide close |
| chev | Row chevron | `chevron-right` | `ic_chevron_right` (Material) | `ic_chevron_right.xml` (replaced) | **exact** | mockup vs Lucide close |
| depth | Max depth figure | `arrow-down-to-line` | none | `ic_arrow_down_to_line.xml` | **exact** | mockup vs Lucide different (Lucide bar at the bottom, mockup at the top); direction matters: depth = down from the surface, the approved Lucide drawing puts the bar at the bottom |
| clock | Duration | `clock` | none | `ic_clock.xml` | **exact** | mockup vs Lucide close |
| temp | Temperature | `thermometer` | none | `ic_thermometer.xml` | **exact** | mockup vs Lucide close |
| cpu | Dive recording (F1 Dive page) | `watch` | none | `ic_watch.xml` (built with S1b) | not in K2 | drawn on the F1 Dive page ([FAH-764/mockup.html](FAH-764/mockup.html?screen=dive)); the mockup draws `cpu`, changed to `watch` by the owner's decision (FAH-841); added in S1b (FAH-773) |
| user | Profile | `user` | none | `ic_user.xml` | **exact** | mockup vs Lucide close |
| bell | Notifications | `bell` | none | `ic_bell.xml` | **exact** | mockup vs Lucide close |
| ruler | Units | `ruler` | none | `ic_ruler.xml` | **exact** | mockup vs Lucide different (mockup horizontal, Lucide diagonal) |
| shield | Dive limits | `shield-check` | none | `ic_shield_check.xml` | **exact** | mockup vs Lucide close |
| down | Export / download | `download` | none | `ic_download.xml` | **exact** | mockup vs Lucide close |
| moon | Appearance | `moon` | none | `ic_moon.xml` | **exact** | mockup vs Lucide close |
| globe | Language | `globe` | none | `ic_globe.xml` | **exact** | mockup vs Lucide close |
| warn | Warning notice (triangle) | `triangle-alert` | none (Notice has no icon) | `ic_triangle_alert.xml` | **exact** | notice icons are fixed shapes per level; mockup vs Lucide close |
| plus | Add | `plus` | none | `ic_plus.xml` | **exact** | mockup vs Lucide close |
| pin | Places | `map-pin` | none | `ic_map_pin.xml` | **exact** | mockup vs Lucide close |
| store | Dive centre row (F8, FAH-771) | `store` | none | `ic_store.xml` (built in S8a, FAH-794) | **not yet compared**: new in F8; built from Lucide 1.51.0 at stroke 2 in S8a, side-by-side comparison still owed in the design critique | the web uses its own centre symbol; Lucide `store` is the only new icon F8 adds |
| gear categories (F8, FAH-771) | Gear row, one per equipment category | Lucide `watch` (dive computer), `radio` (transmitter), `flashlight` (light), `camera`, `package` (other); **drawn to match Lucide** (24 grid, stroke 2, round caps, our own drawings, [`FAH-771/gear-icons.mjs`](FAH-771/gear-icons.mjs)): regulator (second stage: body, hose stub, mouthpiece, after the owner's reference image), BCD (one vest icon for BCD, wing and backplate), cylinder, drysuit, wetsuit, and fins (proposal, needs a category) | none | `ic_gear_regulator.xml`, `ic_gear_bcd.xml`, `ic_gear_tank.xml`, `ic_gear_drysuit.xml`, `ic_gear_wetsuit.xml`, `ic_gear_fins.xml`, `ic_radio.xml` (Lucide `radio`), `ic_package.xml` (Lucide `package`), `ic_watch.xml`, `ic_flashlight.xml`, `ic_camera.xml` (built in S8b, FAH-795) | **not yet compared**: the drawn five have no Lucide original; compare the vector with `gear-icons.mjs` side by side | proposal for the owner (2026-12-23); Lucide has no regulator, BCD, drysuit, wetsuit, fins; its `cylinder` is a geometric solid, so the cylinder is drawn too. Open: wetsuit and drysuit differ only by the zip; fins read a little like a skirt |
| trash | Remove a level, Diver or cylinder (Gas plan, Lead estimate) | `trash` (Lucide 1.x name of the former `trash-2`) | none | `ic_trash.xml` (built in S5a, FAH-784) | not in K2 | new in F5; drawn in [FAH-768/mockup.html](FAH-768/mockup.html), always with the text label "Remove" |
| external-link | Source and guideline links (Current loadings) | `external-link` | none | `ic_external_link.xml` (built in S5b, FAH-785) | not in K2 | new in F5; drawn in [FAH-768/mockup.html](FAH-768/mockup.html), next to the link text, decorative |
| qr | Scan a code (Settings) | `qr-code` | none | `ic_qr_code.xml` (built in S2, FAH-776) | not in K2 | new in F2; drawn on the F2 sheet ([FAH-765/mockup.html](FAH-765/mockup.html)), not compared with a mockup symbol |
| file | Open-source licences | `file-text` | none | `ic_file_text.xml` (built in S2, FAH-776) | not in K2 | new in F2; drawn on the F2 sheet |
| bug | Debug | `bug` | none | `ic_bug.xml` (built in S2, FAH-776) | not in K2 | new in F2; drawn on the F2 sheet |
| list | Sync queue (Debug) | `list-checks` | none | `ic_list_checks.xml` (built in S7b, FAH-791) | not in K2 | new in F7; drawn on the F7 sheet ([FAH-770/mockup.html](FAH-770/mockup.html)); built from Lucide 1.51.0 at stroke 2 in S7b and added to `icons_light/dark` |
| bell | Push (Debug) | `bell`, `bell-off` | none | `ic_bell.xml` (K2), `ic_bell_off.xml` (built in S7b, FAH-791) | not in K2 | new in F7; `bell-off` is the push-off row's shape; built from Lucide 1.51.0 at stroke 2 in S7b and added to `icons_light/dark` |
| flag | Report a problem | `flag` | none | `ic_flag.xml` (built in S7b, FAH-791) | not in K2 | new in F7; built from Lucide 1.51.0 at stroke 2 in S7b and added to `icons_light/dark` |
| share | Share local logs | `share-2` | none | `ic_share_2.xml` (built in S7b, FAH-791) | not in K2 | new in F7; built from Lucide 1.51.0 at stroke 2 in S7b and added to `icons_light/dark` |
| arrow | A scanned change, from to to | `arrow-right` | none (text `↓` / `→`) | `ic_arrow_right.xml` (built in S7a, FAH-790) | not in K2 | new in F7; replaces the text arrow so it scales and is hidden from TalkBack; drawn on the F7 sheet, in the `icons_light`/`icons_dark` goldens |
| refresh | Sync now, Try again | `refresh-cw` | none | `ic_refresh_cw.xml` (built with S1a) | not in K2 | drawn on the F1 Logbook and F2 frames; added in S1a (FAH-772) |
| cloud-off | Offline status | `cloud-off` | none | `ic_cloud_off.xml` (built with S1a) | not in K2 | drawn on the F1 Logbook and F2 frames; added in S1a (FAH-772) |
| flag | Brand lockup | `flag` | `ic_launcher_foreground` | keep brand mark | n/a: brand mark kept | the diver-down flag is the brand mark, not a Lucide icon: **no mapping**, keep the mark; mockup vs Lucide different (Lucide waving) |
| info | Info notice | `info` | none | `ic_info.xml` | **exact** | mockup vs Lucide close |
| check | Good notice | `circle-check` | none | `ic_circle_check.xml` | **exact** | mockup vs Lucide close |
| octagon | Danger notice | `octagon-alert` | none | `ic_octagon_alert.xml` | **exact** | mockup vs Lucide close |
| wave | Recent dives card | `waves-horizontal` | none | `ic_waves_horizontal.xml` | **exact** | `waves` is an alias of `waves-horizontal` in 1.51.0; mockup vs Lucide different (two lines vs Lucide's three-wave glyph) |

Icons the Android app has that the mockup does not draw (no mockup frame; the approved drawing is Lucide at stroke 2):

| Android before | Lucide (approved drawing) | Android after (K2) | K2 verdict | Notes |
|---|---|---|---|---|
| `ic_filter` (Material) | `funnel` | `ic_funnel.xml` | **exact** | logbook filter action; icon-only exception with name and count badge |
| `ic_camera`, `ic_image` | `camera`, `image` | `ic_camera.xml`, `ic_image.xml` | **exact** | scan screen; sits on the camera scene |
| `ic_torch_on`, `ic_torch_off` | `flashlight`, `flashlight-off` | `ic_flashlight.xml`, `ic_flashlight_off.xml` | **exact** | scan screen |
| `Icons.Filled.Edit` | `pencil` | `ic_pencil.xml` | **exact** | dive page and settings instance-row edit actions |
| `Icons.Filled.Check` | `check` | `ic_check.xml` | **exact** | chips (selected), save, role and site rows |
| `Icons.Filled.Close` | `x` | `ic_x.xml` | **exact** | dialog close, scan close, search clear |
| `Icons.Filled.KeyboardArrowDown/Right`, `ExitToApp` | `chevron-down`, `chevron-right`, `log-out` | `ic_chevron_down.xml`, `ic_chevron_right.xml`, `ic_log_out.xml` | **exact** | disclosure, sign out |
| none | `search` | `ic_search.xml` (built with K8) | not in K2 | kit sheet `SearchField` leading icon |
| none | `eye`, `eye-off` | `ic_eye.xml`, `ic_eye_off.xml` (built with K8) | not in K2 | kit sheet `PasswordField` eye toggle (show / hide) |
| none | `calendar`, `user-plus`, `minus` | `ic_calendar.xml`, `ic_user_plus.xml`, `ic_minus.xml` (built in S4a, FAH-781) | not in K2 | new in F4; drawn on the F4 sheet ([FAH-767/mockup.html](FAH-767/mockup.html)): date picker field, add participant, UTC offset stepper; the drawables are Lucide 1.51.0 at stroke 2 (calendar's rect converted to an arc path; `icons_light/dark` include them). `search`, `x`, `plus`, `pencil`, `check`, `chevron-down`, `clock`, `map-pin` are already built |
| none | `circle-alert` | `ic_circle_alert.xml` (built with K6a and K8) | not in K2 | kit sheet field error icon and inline error row icon (distinct from the danger notice's octagon) |
| Android before | Lucide (approved drawing) | Android after | K2 verdict | Notes |
|---|---|---|---|---|
| none | `gauge`, `clipboard-list`, `weight`, `activity` | `ic_gauge.xml`, `ic_clipboard_list.xml`, `ic_weight.xml`, `ic_activity.xml` (built in S3b, FAH-779) | not in K2 | lead icons of the four Plan rows (Gas numbers, Gas plan, Lead estimate, Current loadings); drawn on the F3 sheet ([FAH-766/mockup.html](FAH-766/mockup.html?screen=plan)), F3 approved |
| none | `server` | `ic_server.xml` (built in S6a, FAH-787) | not in K2 | the sign-in screen's "Connect to a self-hosted instance" row ([FAH-769](/FAH/issues/FAH-769) frames) |

## What "exact" requires in the kit ticket (K2 result)

Each row's drawable is the Lucide 1.51.0 shape converted node for node to a 24 dp `VectorDrawable` at stroke 2.0, round
caps and joins, no fill (`res/drawable/ic_*.xml`, tinted from the content colour through `DiveHubIcon`). The
**side-by-side render** (mockup symbol | Lucide icon | converted `VectorDrawable`) in light and dark is produced by
[`icons/compare.mjs`](icons/compare.mjs). Every mapped row is `exact`: path nodes are path-equal to Lucide, circle/rect
nodes are converted to arcs and render within 7/255 per channel of the Lucide SVG (antialiasing only, at 96 px);
`flag` is the brand mark and has no mapping. Android's own rendering of every drawable is also captured in the goldens
`icons_light.png` and `icons_dark.png` (`IconsScreenshotTest`).
