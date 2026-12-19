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
sheet) or `n/a: <reason>`. A state that is only `spec` or `new` is **not drawn yet**; the kit sheet (plan ticket K0)
draws it before the build. Rules for all states: colour is never the only signal; focus is visible (2 dp `focus` ring,
both themes); press feedback is immediate; reduced motion keeps every state change legible; disabled text keeps 4.5:1
only where the spec says disabled content stays readable (today `DisabledContentAlpha = 0.38`, which does **not** meet
4.5:1: [Q7](ANDROID-PLAN.md#open-questions-and-requests)).

| # | Component | Default | Pressed | Focus | Disabled | Loading | Error |
|---|---|---|---|---|---|---|---|
| 1 | Icon | mockup | n/a: not interactive alone | n/a | n/a | n/a | n/a |
| 2 | Button | new: 12 dp rectangle (owner 2026-12-19); the mockup draws a pill | new: ripple + scale 0.97 over 120 ms (DESIGN.md, web); `exists` Material ripple | new: ring 2 dp `focus` (spec) | exists: `Button.kt` `enabled = false`, alpha 0.38 | **new**: pending keeps focus and size, label stays, spinner at start; never `isDisabled` (DESIGN.md "Busy"). Today only `DiveHubApp.kt` `PrimaryButton` shows a `Spinner` | n/a: a failed action shows a `Notice` or field error, not a button state |
| 3 | Top bar | mockup | new: ripple on icons | new | n/a | exists: `DiveHubTopBar.kt` title skeleton (`TopBarTitleSkeletonTag`) | exists: error/offline bar ends at its icon row (spec) |
| 4 | Bottom bar | mockup (current item, others) | new: ripple, no pill | new | n/a: destinations are never disabled | n/a: the bar never loads | n/a. Badge/count for "needs attention": spec (web sidebar counts), **new** on Android |
| 5 | Tile | mockup | exists: tile that opens a detail is one target (row), ripple | new | n/a | new: skeleton bars inside the tile | n/a |
| 6 | SummaryCard | mockup (ok, near = warning loud, over = danger loud) | n/a: display only | n/a | n/a | **new**: labels real text, values grey blocks, **no placeholder digits, no "all clear" while loading** (brief rule) | new: danger notice in place of the status figure |
| 7 | Fields | spec | n/a | spec: ring | spec | n/a | spec: text below the field + icon, `aria-invalid` equivalent; exists: `ErrorText` (`DiveHubApp.kt:658`, `ToolsScreen.kt:715`) |
| 8 | Dialog | spec | n/a | spec: focus kept inside | n/a | new: confirm button pending | spec: error stays in the dialog |
| 9 | BottomSheet | spec | n/a | spec | n/a | exists: `DiveEditScreen.kt` search sheet shows a status line | exists: no-match way on (`AddSheetNote`) |
| 10 | Notice | mockup (4 levels) | n/a | n/a | n/a | n/a | this *is* the error/warning/danger carrier; exists: one level only |
| 11 | Chip, segment | mockup (off/on) | new | spec: ring | new: count 0 not offered unless pressed (spec) | n/a | n/a |
| 12 | ListRow | mockup | exists: whole row is the target | new | new: dimmed row with reason as text | new: skeleton row (exists: `SkeletonDiveRow`, `SkeletonFactRow`) | new: inline error row with retry |
| 13 | Switch | mockup (on); off = new | new | new | new | n/a: takes effect at once | new: revert and show a `Notice` if the change fails |
| 14 | Badge, Avatar | mockup | n/a | n/a | n/a | n/a | n/a |
| 15 | ProfileChart | mockup (axes, reference line); scrub = exists (`ScrubReadout`) | exists: scrub | n/a: TalkBack reads the text summary | n/a | exists: `dive_profile_pending` golden | exists: `dive_profile_failed` golden |
| 16 | Skeleton | spec; exists: `Skeleton.kt` | n/a | n/a | n/a | this is the loading state | n/a |
| 17 | EmptyState | spec; exists: `EmptyState.kt` | n/a | n/a | n/a | n/a | exists: `LogbookScreen.kt` `Error`, `NoContent` (message + retry) |
| 18 | SyncLine | spec; exists: `SyncLine.kt` | n/a | n/a | n/a | exists: syncing text | exists: offline, cached text |
| 19 | BrandMark | mockup | n/a | n/a | n/a | n/a | n/a |

## Screen-level states

The seven screen states of the brief rules (loading, empty, little data, error, offline or stale, partial, success, plus
good / warning / danger) are listed per screen in the [register](screens.md) rows with the suffix `a`, `b`, … and drawn
per group in the screen briefs. This page covers components only.
