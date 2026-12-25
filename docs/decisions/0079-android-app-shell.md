---
title: "ADR 0079: Android app shell — Navigation Compose with type-safe routes"
summary: The Android app replaces its hand-rolled rememberSaveable/when navigation with androidx.navigation:navigation-compose and Serializable routes. The session state machine still chooses between instance, signin and main; Navigation renders that state and owns the back stack.
status: proposed
date: 2026-11-20
---

# ADR 0079: Android app shell

## Status
Proposed – 2026-11-20. Implements task T2 of the Android v0.1.0 plan on the Paperclip issue
[FAH-316](https://paperclip.privatenode.de/FAH/issues/FAH-316), from the accepted plan
[FAH-312](https://paperclip.privatenode.de/FAH/issues/FAH-312) §4. The owner accepts it by merging its pull request:
`docs/decisions/**` is CODEOWNERS-protected.

## Context
The whole Android UI graph is hand-rolled in `apps/android/app/src/main/kotlin/dev/divehub/android/ui/DiveHubApp.kt`:
`rememberSaveable` flags, a `when` switch, and five manual `BackHandler`s, plus a hoisted `toolPage` flag added for
one nested flow ([FAH-276](https://paperclip.privatenode.de/FAH/issues/FAH-276)). It works, but every new screen adds
ad-hoc state; there are no deep links, no type safety, and the back rules (ADR 0042) live in comments. The next two
tasks add a settings destination and a bottom bar (T3) and a diagnostics section (T4), which would multiply that
state.

The app is Kotlin 2.3 + Compose (ADR 0073) with a KMP `:shared` module (ADR 0075). Navigation is a UI-shell concern,
not shared logic.

## Decision

### D1 — Navigation Compose with type-safe routes
Use `androidx.navigation:navigation-compose` (2.10.x) and its type-safe API: every destination is a
`@Serializable` route (`data object` or `data class` with route arguments), registered with `composable<T>()` inside
a `NavHost`. The app module applies the Kotlin serialization plugin. Neighbour navigation on a Dive, the logbook's
return focus (Dive id and `position`) and the open tool page are route arguments or saved state, so Navigation
restores them after process death.

### D2 — The graph
```
root NavHost
├── instance          (InstanceForm — no instance configured)
├── signin            (SignInForm — instance set, no session)
└── main              (signed-in nested graph)
    ├── logbook       (start destination)
    ├── tools         (ToolsRoute incl. gas plan / lead / loadings pages)
    └── dive/{id}     (dive detail; pushed above logbook or the tool page that opened it)
```

The Dive is a destination of `main`, not nested under `logbook`: a Dive is opened from the logbook and from a tool
page, and its back stack entry's origin is what decides where back returns. A neighbour replaces the Dive entry, so
the back stack keeps one Dive above that origin. T3's bottom bar is a `Scaffold` inside `main` and the settings destination joins it; neither changes the shell's
top level. T4 adds content to settings only.

### D3 — The session state machine still owns the top level
`MainViewModel.state` (loading / updateRequired / signed-in user / instance URL) decides whether `instance`,
`signin` or `main` is shown. `sessionDestination(state)` maps it to a route; a `LaunchedEffect` navigates when that
route differs from the current one. Loading and the UpdateRequired gate are full-screen overlays above the graph,
not destinations — the graph stays composed so its restored back stack survives the initial load. Sign-out wipes the
per-User view models and the top-level navigation pops the whole back stack to `signin`; no separate pop call is
needed.

### D4 — Back semantics (ADR 0042) stay
- Back from a Dive returns to the logbook **at the Dive's place**: before popping, the Dive destination writes the
  Dive id and `neighbours.position` into the logbook entry's `SavedStateHandle`. The continuous stored list scrolls
  to that row; the paged fallback (`changed-since-sent` / `not-at-provider`) pages to `LogbookPaging.pageOf(position)`.
- A Dive opened from a tool returns to that tool page: the origin is simply the previous back stack entry.
- A tool page (gas plan, lead, loadings) is pushed above the gas page, so back returns to gas; back from gas returns
  to the logbook, and back from a start destination exits.
- One `BackHandler` remains, on the Dive destination, because the focus write must happen before the pop. Everything
  else is the platform's back stack.

### D5 — Why not keep it, and why not Decompose/Voyager
Keeping the hand-rolled state means growing it again for settings and the bottom bar. Decompose and Voyager add a
third-party abstraction the KMP plan does not need yet, with their own back stacks and lifecycle. Navigation Compose
is first-party, type-safe, gives saved-state restoration for free, and is the path the Jetpack ecosystem documents.

## Consequences
- New screens are a route plus a `composable` block; the bottom bar and settings in T3 are additive.
- The app gains one ABI-sized dependency (Navigation) and the serialization plugin on `:app`; `:shared` is untouched.
- Process death restores the Dive id, the logbook's return focus and the open tool page, not just the top-level
  screen.
- Deep links are available by adding `deepLinks` to the routes; none are defined yet, so addresses stay app-internal.
- Tests can exercise the shell with stand-in screens: the graph, back stack and restoration no longer require a
  session or a store. Roborazzi screenshot tests still render screens directly and stay unchanged.
- The logged-in graph is still not a separate task/activity; the session remains the single source of truth.

## Amendment 2026-11-22 — Tools tab root is an index (FAH-423)
RC feedback ([FAH-418](https://paperclip.privatenode.de/FAH/issues/FAH-418)) rejected the gas calculator as the Tools
tab root: it buried the other tools in a "More tools" section mid-page. The root is now `ToolPage.Index`, a plain list
of all four tools (gas numbers, gas plan, lead estimate, current loadings), and every tool — the gas calculator
included — is pushed above it with the shared top bar's back arrow. This supersedes D2's `tools` line and D4's
tool-page bullet: back from a tool returns to the tools index, back from the index returns to the logbook (or exits
from the start destination), and the bottom bar stays on Tools throughout. A bottom sheet was rejected because modal
sheets are for transient, contextual choices, not primary destinations.

## Amendment 2026-12-23 — Home is the signed-in start (FAH-778, S3a)
A-10 Home (F3) is the app's start screen, so `HomeRoute` is the `main` graph's start destination. This supersedes
D2's `logbook (start destination)` line and D4's "back from gas returns to the logbook": back from Home (the start
destination) leaves the app, a Dive opened from Home returns to Home, and "Show all dives" opens the Logbook. The
bottom bar stays on the places that exist until T1 (Q10, FAH-793), so it shows on Logbook and Tools only and Home
stays out of it; T1 keeps Home as the start destination and adds it to the five-destination bar.

## Amendment 2026-12-24 — Home-rooted tabs (FAH-793, T1)
Home is one of the bottom-bar destinations; the bar ships the places that exist (Home, Logbook, Plan) on the
five-item-capable component until S8. A bottom-bar switch saves the tab being left and roots at Home, so back from a
tab returns to Home and back from Home leaves the app; back from a tool page returns the Plan index. This supersedes
Amendment 2026-11-22's “back from the index returns to the logbook” and the T1 wording in Amendment 2026-12-23.
