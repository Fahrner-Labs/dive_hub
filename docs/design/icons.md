---
title: Android icon mapping
summary: Which icon family the mockup and ADR 0018 use, and a proposed mapping of every mockup icon to Lucide and to the Android drawable, with what each row was compared with (FAH-746).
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

"Compared with": the mockup symbol (as drawn, stroke 1.75) and the Lucide 1.51.0 icon at **stroke 2** were rendered side by side at 48 px
(sheet: `FAH-746-icons-light.png`, `FAH-746-icons-dark.png`, attached to the issue; redrawn 2026-12-19 at stroke 2). *Seen* = on that sheet. Verdict `close` = same
meaning and nearly the same silhouette; `different` = same meaning, visibly different drawing; **`exact` would mean path-equal;
none is**. Before = what Android shows today.

| Mockup id | Meaning | Proposed Lucide | Verdict (seen, side by side) | Android before | Android after | Notes |
|---|---|---|---|---|---|---|
| home | Home destination | `house` | close (Lucide adds a door) | none | `ic_house.xml` | new |
| book | Logbook destination | `book` | close (Lucide taller, same cover/spine idea) | `ic_bottom_bar_logbook` (Material list) | `ic_book.xml` | web uses `BookOpen` for logbook: keep web or switch? Align both in the kit ticket |
| tools | Plan destination | `wrench` | different (Lucide wrench is larger, open jaw) | `ic_bottom_bar_tools` (Material build, filled) | `ic_wrench.xml` | the Plan destination has a wrench in web too |
| gear | Gear destination | `backpack` | different (tank ≠ backpack) | none | `ic_backpack.xml` | tank → backpack decided (web parity) |
| settings | Settings (row, avatar menu) | `settings` | close (same cog, different tooth count) | `ic_bottom_bar_settings` (Material tune sliders) | `ic_settings.xml` | DESIGN.md says "Lucide's cog": satisfied by Lucide |
| back | Back arrow, detail screens | `chevron-left` | close | `ic_arrow_back` (Material arrow with shaft) | `ic_chevron_left.xml` | rule 12 says "back arrow"; mockup and web draw a chevron. Chevron proposed |
| more | Overflow menu | `ellipsis-vertical` | close | none (text actions) | `ic_ellipsis_vertical.xml` | |
| chev | Row chevron | `chevron-right` | close | `ic_chevron_right` (Material) | `ic_chevron_right.xml` (replaced) | |
| depth | Max depth figure | `arrow-down-to-line` | different (Lucide bar at the bottom, mockup at the top) | none | `ic_arrow_down_to_line.xml` | direction matters: depth = down from the surface; mockup's top bar is the surface. Draw custom or flip: kit sheet |
| clock | Duration | `clock` | close | none | `ic_clock.xml` | |
| temp | Temperature | `thermometer` | close | none | `ic_thermometer.xml` | |
| user | Profile | `user` | close | none | `ic_user.xml` | |
| bell | Notifications | `bell` | close | none | `ic_bell.xml` | |
| ruler | Units | `ruler` | different (mockup horizontal, Lucide diagonal) | none | `ic_ruler.xml` | |
| shield | Dive limits | `shield-check` | close | none | `ic_shield_check.xml` | |
| down | Export / download | `download` | close | none | `ic_download.xml` | |
| moon | Appearance | `moon` | close | none | `ic_moon.xml` | |
| globe | Language | `globe` | close | none | `ic_globe.xml` | |
| warn | Warning notice (triangle) | `triangle-alert` | close | none (Notice has no icon) | `ic_triangle_alert.xml` | notice icons are fixed shapes per level |
| plus | Add | `plus` | close | none | `ic_plus.xml` | |
| pin | Places | `map-pin` | close | none | `ic_map_pin.xml` | |
| qr | Scan a code (Settings) | `qr-code` | drawn on the F2 sheet ([FAH-765/mockup.html](FAH-765/mockup.html)), not compared with a mockup symbol | `Icons.Filled.*` none | `ic_qr_code.xml` | new in F2 |
| file | Open-source licences | `file-text` | drawn on the F2 sheet | none | `ic_file_text.xml` | new in F2 |
| bug | Debug | `bug` | drawn on the F2 sheet | none | `ic_bug.xml` | new in F2 |
| refresh | Sync now, Try again | `refresh-cw` | drawn on the F2 sheet | none | `ic_refresh_cw.xml` | new in F2 |
| cloud-off | Offline status | `cloud-off` | drawn on the F2 sheet | none | `ic_cloud_off.xml` | new in F2 |
| flag | Brand lockup | `flag` | different (Lucide waving) | `ic_launcher_foreground` | keep brand mark | the diver-down flag is the brand mark, not a Lucide icon: **no mapping**, keep the mark |
| info | Info notice | `info` | close | none | `ic_info.xml` | |
| check | Good notice | `circle-check` | close | none | `ic_circle_check.xml` | |
| octagon | Danger notice | `octagon-alert` | close | none | `ic_octagon_alert.xml` | |
| wave | Recent dives card | `waves-horizontal` | different (two lines vs Lucide's three-wave glyph) | none | `ic_waves_horizontal.xml` | `waves` is an alias of `waves-horizontal` in 1.51.0 |

Icons the Android app has that the mockup does not draw (no frame; compared with Lucide only, by silhouette):

| Android before | Proposed Lucide | Notes |
|---|---|---|
| `ic_filter` (Material) | `funnel` | logbook filter action; icon-only exception with name and count badge |
| `ic_camera`, `ic_image` | `camera`, `image` | scan screen; sits on the camera scene |
| `ic_torch_on`, `ic_torch_off` | `flashlight`, `flashlight-off` | scan screen |
| `Icons.Filled.Edit` | `pencil` | dive page edit action |
| `Icons.Filled.Check` | `check` | chips (selected), save |
| `Icons.Filled.Close` | `x` | dialog close, scan close |
| `Icons.Filled.KeyboardArrowDown/Right`, `ExitToApp` | `chevron-down`, `chevron-right`, `log-out` | disclosure, sign out |

## What "exact" requires in the kit ticket

The icon ticket produces, for each row, the converted drawable and a **side-by-side render** (mockup symbol | Lucide icon |
converted `VectorDrawable` as Android draws it) in light and dark. A row is `exact` only when the converted drawable
equals the **approved** drawing (here: Lucide at stroke 2 rather than the mockup's hand-drawn symbol, which is a deliberate change); until then it is `close`.
