---
title: Android UI plan
summary: Decision log, open questions, the typeface recommendation and the foundation breakdown for the Android UI work (FAH-746; plans and designs, builds nothing).
status: draft
date: 2026-12-19
---

# Android UI plan

Start of the Dive Hub UI work (owner, 2026-12-19, [FAH-746](/FAH/issues/FAH-746)): the Android app is the first surface; the web
follows later with the same kit decisions. This plan **builds nothing**. It is docs and mockup material in one pull request.

| Document | What it holds |
|---|---|
| this file | decision log, open questions (the only place), typeface summary, foundation breakdown, approval scope, evidence |
| [screens.md](screens.md) | the screen register: 49 rows, statuses, frames, sources, frame work |
| [components.md](components.md), [states.md](states.md) | the kit (19 components) and their states, with sources |
| [icons.md](icons.md) | icon family check and the mapping mockup → Lucide → Android |
| [typeface/README.md](typeface/README.md) | render tests and the typeface recommendation |

## Decision log

### Decided

| Decision | By | When | Where |
|---|---|---|---|
| Surface model: tiles with soft shadow, framed sheet rejected | owner | 2026-12-14 | DESIGN.md Decisions, [ADR 0093](../decisions/0093-one-surface-model-tiles.md) |
| Dive page leads with the four-figure summary card; profile under it | owner | 2026-12-14 | DESIGN.md "Signature move" |
| Navigation: five destinations (Home, Logbook, Plan, Places, Gear), bottom bar on Android, icon rail on tablet, sidebar on desktop | owner | 2026-12-14 | DESIGN.md Decisions; `mockup.html` |
| Back arrow top left on detail and sub-screens | owner | 2026-12-14 | DESIGN.md rule 12 |
| Light and dark equal, following the system | owner | 2026-12-13 | DESIGN.md Direction |
| Android: fixed palette, no dynamic colour | owner | 2026-12-14 | DESIGN.md Decisions, [design-system-android.md](../spec/design-system-android.md) |
| Settings and logbook screens as mocked up | owner | 2026-12-14 | DESIGN.md Decisions |
| Settings icon: Lucide's cog, outline, one stroke weight | owner | 2026-12-14 | DESIGN.md Decisions, [ADR 0018](../decisions/0018-icons-and-motion.md) |
| Working palette fixed **as a working palette** (exact token values still to settle) | owner | 2026-12-14 | DESIGN.md Decisions |
| Touch targets: 44 px web, 48 dp Android | owner | 2026-12-14 | DESIGN.md Decisions |
| Notice levels info / good / warning / danger and status colours; exceeded user-set limit is danger | owner | 2026-12-14 | DESIGN.md, [ADR 0094](../decisions/0094-exceeded-limit-is-danger.md) |
| **Buttons (Q1): 12 dp rectangle**, as in NomadTrack (no deliberate difference between the two apps); not the mockup's pill and not the older spec's 8 dp; **one loud button per screen**. The mockup's buttons are redrawn in the kit sheet (K0) as a recorded deviation ([components.md](components.md#changed-from-the-mockup-docsdesignmockuphtml)) | owner, relayed by Iris from chat; **owner confirms on the approval card** | 2026-12-19 | comment on FAH-746 |
| **Icons (Q2): Lucide, stroke 2.0**, as in NomadTrack; ADR 0018 as written, **no ADR change**; tank stays `backpack` as on the web (checked in `Icon.tsx`) | owner, relayed by Iris; **owner confirms on the card** | 2026-12-19 | comment on FAH-746 |
| **Rule: the typeface sits behind one token** so a later change is one edit (details below, "Typeface token rule"). The token does **not** hide width and wrap changes: another face changes line wraps and widths, so every golden and device capture must be retaken. The typeface decision (Q8) is therefore made **before K1**, not after the first screens | owner, relayed by Iris | 2026-12-19 | comment on FAH-746 |
| **Approval of this plan at revision 187a2f10** (register, kit and states, icon mapping, typeface choice, breakdown; scope as listed on the card) | owner | 2026-12-19 | approval card, FAH-746 |
| Q1 and Q2 confirmed as relayed (12 dp buttons, one loud button; Lucide stroke 2, `backpack`) | owner | 2026-12-19 | approval card |
| Q3 tile 20 dp and notice 12 dp (as the mockup); Q4 the mockup's palette values for the Android tokens, re-measured for contrast in K1; Q5 uppercase letter-spaced 12 sp label on the summary card only; Q6 skeleton 150 ms delay plus 400 ms minimum, confirmed on device; Q7 disabled = muted at 4.5:1 plus a reason as text where not obvious | owner | 2026-12-19 | approval card |
| **Q8 typeface: option C**, Poppins everywhere, IBM Plex Sans figures only in the profile table and the scrub readout; behind one token (figure role separate); no ADR needed while Poppins stays the UI face; decided before K1 | owner | 2026-12-19 | approval card |
| Q9 data screens get their own frames, system-like screens share one combined frame sheet; Q10 the bar is built for today's destinations and goes to five when screens are approved (no empty destination ships) | owner | 2026-12-19 | approval card |
| **K0 kit sheet (FAH-751):** primary button fill = **ink**; selected bar item = **label weight 600 and `text` colour, icon stroke 2.0** (stroke 2.5 rejected); light accent `#1b6fa8`; bottom-bar label scale cap **1.2×** (full name stays available to TalkBack; check on the device at 2.0× in D1). **Decided (owner), card confirmation pending.** Still proposals pending the card: text field radius 12 dp; the sheet as a whole | owner, relayed by Iris from chat; **owner confirms on the card** | 2026-12-19 | comment on FAH-751, [kit sheet](FAH-751/mockup.html) |
| Compose is the Android stack | owner | 2026-10 | [ADR 0073](../decisions/0073-android-app-in-monorepo-kotlin-compose.md) |
| The approved mockup is `docs/design/mockup.html` | owner | 2026-12-14 | [README](README.md) |
| Android first, web later with the same kit; this issue plans only, one docs pull request, no app code, schema or ADR change | owner | 2026-12-19 | FAH-746 description |
| Lessons from the NomadTrack POC apply: kit before screens, approved frame per screen, register counts what is redesigned, edge components captured with content and scrolled, "exact" = equal side by side, owner installs a build after the first two screens | owner | 2026-12-19 | FAH-746 description |
| Kit Notice body text stays at the **16 sp body style on every screen**, including inside settings tiles; the F7 frame's 13 px is not followed and there is no compact variant | owner | 2026-12-26 | approval card on FAH-937, DESIGN.md Notice |

**Decided by this plan: nothing.** Everything this plan adds is a proposal until the owner approves the card.

### Open

Q1 to Q10 were answered on the approval card (2026-12-19) and are decided above; the next section keeps them for the record. Open items without a question: the
final palette hex values (Q4) and the screens' own frames (register, "frame work").

## Findings that shape the plan

1. **The Android app is still the previous design.** `Theme.kt` carries the old palette (accent `#0F5E8C`; mockup accent
   `#1F78B4`), the bar has 3 destinations (5 fixed), sections are hairline sections not tiles, icons are Material filled
   (neither the mockup nor ADR 0018), the notice has one level, and no screen has a limit state. On goldens and on the device pass (FAH-748, build `ead49cf2`), 0 of 49 rows
   follow the mockup ([register](screens.md#how-a-status-was-determined)).
2. **The mockup and the older spec disagree in places** (buttons, radii, label size, stroke weight, palette values). The
   mockup is newer and owner-approved, the spec is not; Q1 and Q2 are answered; Q3 to Q5 are open.
3. **The mockup draws no field, dialog, sheet, skeleton or button states.** A kit sheet has to draw them before the kit is built
   (ticket K0), otherwise the kit repeats the NomadTrack rework.
4. **Poppins on Android has no `tnum`** and no kerning; see the [typeface report](typeface/README.md).
5. **The gate has a baseline.** 8 `AlertDialog`, 4 `ModalBottomSheet`, 12 `FilterChip`, 9 `OutlinedTextField`, 151 literal `.dp`
   values and others sit in screens today ([components.md](components.md#raw-platform-components-the-gate-would-flag)).

## Open questions and requests

Questions are choice lists, recommendation first. **All answered on the approval card, 2026-12-19: the owner took every recommendation and confirmed Q1 and Q2; Q8 = option C.**

**Q1. Buttons: answered** (owner, relayed 2026-12-19; confirmed on the card): 12 dp rectangle as in NomadTrack, one loud button per
screen; the mockup's pill is a recorded deviation. Still open inside it, for the kit sheet (K0): whether the primary fill is accent
(as the mockup draws) or ink; the card does not ask it.

**Q2. Icons: answered** (owner, relayed 2026-12-19; confirmed on the card): Lucide at stroke 2.0 (ADR 0018 as written), tank =
`backpack`. The icon sheet is redrawn at stroke 2 ([icons.md](icons.md)). Open for K0 only: how the selected bar item is marked
(stroke 2.5 or label weight and colour).

**Q3. Radii.** Mockup tiles are 20 dp, notices 12 dp; the spec has `Radius.sheet` 16, `Radius.box` 10 and "no 12/20 dp".
- (a) **Follow the mockup: tile 20, notice 12, controls per Q1.** *Recommended: approved drawing, ADR 0093 says "large radius".*
- (b) Keep the spec's 16 / 10.

**Q4. Palette values.** "Working palette fixed as a working palette": the mockup tokens and `Theme.kt` differ (accent `#1F78B4` vs
`#0F5E8C`, background `#F2F4F6` vs `#EEF3F6`, card `#FFFFFF`/`#1B2229` vs `#FFFFFF`/`#131619`, data teal `#2A8F86` is not in `Theme.kt`).
- (a) **Take the mockup's values as the Android tokens, re-measured for contrast (WCAG 2.2 AA, both themes) in ticket K1.** *Recommended: it is what the owner approved; the contrast report of the mockup already exists.*
- (b) Keep `Theme.kt`'s values and update the mockup.
- (c) Decide per token in K1 with a contrast report.

**Q5. Small caps label.** Direction rule 11 asks for one small caps label per figure; the mockup uses 11 sp uppercase, 0.06 em. The type spec has a 12 sp floor and "no all-caps".
- (a) **Uppercase, letter-spaced, 12 sp (`meta` size) on the summary card only.** *Recommended: Direction wins over the older spec; 12 sp keeps the floor and German legible.*
- (b) 11 sp as drawn (below the floor).
- (c) Sentence case.

**Q6. Skeleton delay.** `Skeleton.kt` uses 150 ms; the brief rule suggests about 200 ms before showing and 400 ms minimum, "not measured".
- (a) **Keep 150 ms, add a 400 ms minimum display; confirm on the device in the first device pass.**
- (b) 200 / 400 ms as in the rule.

**Q7. Disabled contrast.** `Button.kt` dims disabled content to 38 % alpha, which is below 4.5:1. WCAG exempts disabled controls, but the app rule is "readable".
- (a) **Disabled = muted colour at 4.5:1 plus a stated reason as text where the reason is not obvious.** *Recommended.*
- (b) Keep Material's 38 %.

**Q8. Typeface** ([report](typeface/README.md)). The font in the app is not changed by this plan. The owner prefers Poppins' look,
accepts IBM Plex Sans, and asked whether missing tabular figures matter: yes, in the profile table and the scrub readout (digits to
the left of the last one shift up to 8 to 10 px per step at 28 px, measured); elsewhere no.
- (c) **C: Poppins everywhere, IBM Plex Sans figures only in the profile table and the live scrub readout.** *Recommended: keeps the look the owner prefers, fixes the two measured problems, needs no ADR if Poppins stays the UI face. Costs: two faces, a rule for the exception, a visible seam in those two places.*
- (b) **B: IBM Plex Sans only** (new ADR; cleanest, loses the Poppins look).
- (a) **A: Poppins only**, figures end-aligned (ragged table digits, shimmering readout).
- (d) Roboto (platform default; not recommended).

**Q9. Which `none` rows need their own frame?** 33 rows have no frame ([register](screens.md)). The groups (a) screens with data (A-14 Dive edit, A-15 to A-19 tools, A-21 Gear, A-25 conflicts) always get frames; (b) system-like rows (A-01 loading, A-02 update required, A-05/A-06 pending dialogs, A-24 debug) could be built from the kit with a small side-by-side check instead.
- (a) **(b)-group builds from the kit with one combined frame sheet ("system screens"); (a)-group gets frames in the screen groups.** *Recommended.*
- (b) Every row gets its own frame.

**Q10. Navigation order.** The bar has 3 destinations today and 5 fixed; Home, Places and Gear have no screens or data.
- (a) **Build the bar component with the destinations that exist and switch to five when Home, Plan and one more destination have approved screens (ticket N2); no empty destination ships.** *Recommended.*
- (b) Ship five at once with placeholder screens.

**Request to QA (device captures), child issue of FAH-746 (FAH-748):** created with this plan: named screens A-07, A-08, A-11, A-12, A-13,
A-15, A-22, A-26 (and A-14 for the dialogs), light and dark, font scale 1.0× and 2.0×, a scrolled state per top-level
screen, edge components with real content under and over them. **Done (2026-12-19): 144 of 144 captures, no clipping, inset or crash defect found.** Rows can only become `redesigned`/`kit` after a build with the new kit is captured the same way.

## Typeface token rule

1. **Android:** one `FontFamily` definition in one place (`Type.kt` or a file next to it, e.g. `DiveHubFont`); every type role in
   `DiveHubText` references it; no screen or component names a font family. If a separate figure face is chosen (option C), it is
   its own role (e.g. `DiveHubFigures`) used only by the figure styles (profile table cells, scrub readout).
   *Checked today (grep, 2026-12-19):* `fontFamily` / `FontFamily(` occur only in `ui/Type.kt` (the definition `PoppinsFamily`, line 13,
   and its single use in `DiveHubText.style`, line 29); no screen or component sets a font family or builds a `TextStyle` itself
   (0 `TextStyle(` outside `Type.kt`). The rule already holds; the gate keeps it that way. The name `PoppinsFamily` is the part to
   rename (K1) so the token no longer carries the face's name.
2. **Web:** one CSS custom property for the face (`--font-sans`, plus `--font-figures` if option C); no `font-family` literal
   elsewhere. *Checked today:* the literal `'Poppins', system-ui, …` is only in `apps/web/src/design/tokens.css:46`; `base.css:10`
   and `ProfilePlot.tsx:43` read `--font-sans`. The face's **files** are imported in `base.css:3-5` (`@fontsource/poppins/400|500|600`),
   so a change touches two lines in two files (token and imports); `ui.css:105` has a comment and a margin that depend on Poppins'
   width ("Poppins is a little wider than IBM Plex Sans"). The rule holds; a lint baseline keeps it (W1).
3. **Gate G1** gets a row: fail on `fontFamily =` and `FontFamily(` outside the type file (Android); on the web, W1 fails on a
   `font-family` literal outside the token file, ratcheting baseline.
4. **K1 (tokens)** includes this rule, the rename and, if the owner picks C, the figure role and its font resources.

**What the token does not hide:** widths, line wraps and heights change with another face (the German compounds are about 9 %
narrower in Plex, the table digits change columns), so **all goldens and device captures have to be taken again** and layouts
that were tuned to Poppins (such as `ui.css:105` on the web) are rechecked. The face is therefore decided **before K1**, not after
the first screens.

## Typeface decision (summary)

The shipped Poppins has no `tnum` (measured on the three TTFs and by rendering). Tested on 320, 360 and 412 dp, light and dark, in four
columns: A Poppins only, C Poppins with Plex figures in tables and the scrub readout, B IBM Plex Sans only, Roboto. Tabular figures
matter in the profile table and the scrub readout (end-aligned Poppins still shifts digits by up to 8 to 10 px per step at 28 px,
measured) and little elsewhere. Recommendation: **C**; B if one face matters more than the seam; A if neither. Details, numbers,
downsides and limits: [typeface/README.md](typeface/README.md). Not switched in the app.

## Foundation breakdown (proposal for the Product Manager to cut; not created here)

Order is kit first, screens after, every screen with an approved frame, a device pass after the first two screens.
`blocked by` lists the tickets that must be done first. `DC` = Design Consultant, `SE` = Software Engineer, `QA`, `Owner`.

### Phase 0 – decisions and kit sheet

| # | Ticket | Who | Blocked by | Done when |
|---|---|---|---|---|
| D0 | Approve this plan (card), answer Q1 to Q10; **Q8 (typeface) must be answered before K1** | Owner | this PR | card answered |
| K0 | **Kit sheet**: one mockup, with the 12 dp buttons and Lucide stroke-2 icons as recorded changes from the approved mockup (`kitChanges`) and the primary fill and selected-bar marking decided, of every kit component in all states (default, pressed, focus, disabled, loading, error), light and dark, English and German, 1.0× and 2.0× font scale, with the contrast and touch-target report; fills the "not drawn" rows | DC | D0 | owner approves the kit sheet |

### Phase 1 – kit (each ticket updates `components.md` rows and the register; nothing ships a screen)

| # | Ticket | Who | Blocked by | Done when |
|---|---|---|---|---|
| K1 | **Tokens**: the typeface token rule (one `FontFamily`, rename `PoppinsFamily`, figure role if C), `Theme.kt` colour values per Q4, new tokens (data tone, notice backgrounds, tile shadow), radii per Q3, type roles (label) per Q5, contrast unit test for every pair in both themes | SE | K0 | pair test green; no `Color(0x` outside `Theme.kt` |
| K2 | **Icons**: Lucide (stroke 2) vector drawables, `DiveHubIcon`, remove Material icons and `Icons.Filled.*`; side-by-side render per row | SE | K0 | icons.md rows `exact` against the approved drawing |
| K3 | **Buttons**: `Button` variants with pending state, focus ring, disabled per Q7; replace `PrimaryButton`, old kit wrappers and raw `Button`; raw `TextButton` call sites left for a follow-up (30, listed in [components.md](components.md#raw-platform-components-the-gate-would-flag)) | SE | K1, K2 | states.md row 2 complete |
| K4 | **Header**: `DiveHubTopBar` per kit row 3 incl. ⋮ menu slot | SE | K1, K2 | capture with content under it **and scrolled** |
| K5 | **Bottom bar**: custom `DiveHubBottomBar` (5-item capable, flat, no pill) used with today's destinations (Q10) | SE | K1, K2 | capture with content under it, scrolled, 1.0× and 2.0× |
| K6 | **Tiles, summary card, list rows, chips and segment, switch, badge/avatar, skeleton, empty state** | SE | K1, K2, K3 | kit rows 5, 6, 11 to 14, 16, 17 |
| K7 | **Notice (4 levels)** with icon shapes and live-region rules; replace the local `Notice` and `WriteQueueLine` style | SE | K1, K2 | kit row 10; owner's level table met |
| K8 | **Fields, dialog, bottom sheet**: `TextField` family, `Dialog`, `BottomSheet`; replace `OutlinedTextField`, `AlertDialog`, `ModalBottomSheet` call sites in new code | SE | K1, K2, K3 | kit rows 7 to 9 |
| K9 | **Profile chart** per signature move (single tone, flat fill, axes, reference line, crosshair) as a kit component | SE | K1, K6 | `dive_profile_*` goldens updated; DC critique |
| G1 | **Gate check against raw Material components in screens** (below) | SE (CTO to review the approach) | K3 (first component to forbid) | `pnpm check` and CI fail on a new violation |
| T1 | Navigation restructure to five destinations (N2) | SE | K5, S1, S2 and frames for Plan, Places, Gear | owner approves |

### Phase 2 – screens, in groups of two, each with an approved frame first

| # | Group | Rows | Frame (DC) | Build (SE) | Device pass |
|---|---|---|---|---|---|
| S1 | **Logbook + Dive detail** | A-11, A-11a to A-11e, A-12; A-13, A-13a to A-13e | F1 (blocked by K0) | blocked by K1 to K9, G1 | **D1: QA device pass; the owner installs the build** (first two screens) |
| S2 | Settings + account menu + dive limits | A-22, A-22a to A-22e, A-09, A-23 (needs the client duty for limits in [clients.md](../spec/clients.md)) | F2 | blocked by S1's device pass | D2 |
| S3 | Home + Plan index | A-10, A-15 | F3 | blocked by S2; Home needs its client duty | D3 |
| S4 | Dive edit (+ its sheets and dialogs) | A-14, A-14a to A-14e | F4 | blocked by S2 | D4 |
| S5 | Tools: gas plan + lead estimate; loadings + bottom-time | A-16 to A-19 | F5 | blocked by S3 | D5 |
| S6 | Instance form + sign-in; "system screens" (loading, update required, pending dialogs, conflicts) | A-01 to A-06, A-25 | F6 (one combined sheet per Q9) | blocked by S2 | D6 |
| S7 | Scan + debug | A-24, A-26 | F7 | blocked by S6 | D7 |
| S8 | Places + Gear | A-20, A-21 | F8 (Gear has no frame at all) | blocked by T1 and data availability | D8 |

Each build ticket ends with: updated goldens, the design review (`pc-design-review`) with a **capture of the running app** (not
goldens alone), the register rows set to `kit` only when equal to the approved frame side by side.

### Gate check against raw Material components (G1)

**What:** fail when a screen file uses a Material component for which a kit component exists, or a literal colour or spacing.
**Rule list:** a small registry file (`apps/android/gate/kit-registry.json`) mapping each forbidden Material import to the kit
component (`OutlinedTextField → TextField`, `AlertDialog → Dialog`, `ModalBottomSheet → BottomSheet`, `FilterChip → Chip`,
`Button`/`TextButton` → `Button`, `NavigationBar` → `DiveHubBottomBar`, `Card`/`ElevatedCard` → `Tile`, `Icons.*` →
`DiveHubIcon`, `Color(0x…)`, `RoundedCornerShape(<n>.dp)`, a literal `.dp` for spacing, `fontFamily =` and `FontFamily(` outside `Type.kt`). Each kit ticket adds its row, so the
gate never forbids something that cannot be replaced yet.
**Where it runs:** (1) `node scripts/check-android.mjs` (already part of `pnpm check` for `apps/android/app/src/main/`) as a
grep/AST-light step over `ui/**` except `ui/components/` and `Theme.kt`; (2) the same step in CI's pull-request tier.
**Baseline:** a per-file violation count (the numbers in [components.md](components.md#raw-platform-components-the-gate-would-flag)),
checked in, that **may only shrink** (a rise fails; no raising a threshold, per AGENTS.md).
**Alternative:** a custom Android Lint check in a `lint-checks` module. More precise (types, not text), but heavier (new module,
Gradle plumbing, JVM-only test) and slower to add; propose it as an upgrade once the script's registry is stable.
The CTO decides the approach; this proposal says where, not how.

### Web (later)

| # | Ticket | Blocked by | Notes |
|---|---|---|---|
| W1 | **Web gate:** an ESLint rule (`no-restricted-syntax` / `react/forbid-elements`) that forbids raw `button`, `input`, `select`, `textarea`, `dialog`, `a`-as-button and raw `<svg>` outside `apps/web/src/ui/`, and a `font-family` literal outside `design/tokens.css`, with a ratcheting baseline (`pnpm lint:baseline`) | the web follows Android; kit decisions K0 | `apps/web/src/ui/` already exports the shared components (`Button`, `TextField`, `Dialog`, `Icon`, …) |
| W2 | Web kit alignment to the approved Android kit (tile radius, buttons per Q1, icons per Q2, typeface per Q8) | D0, K0 | one decision set for both |

## What the owner approves (approval card scope)

Approving the card covers **exactly**:

1. The **register**: the 49 rows, their statuses and frames in [screens.md](screens.md), and the list of 33 rows that are frame work.
2. The **component kit**: the 19 components in [components.md](components.md) and the states in [states.md](states.md), with
   the answers given to Q1 to Q7 (Q1 as relayed: 12 dp rectangle, one loud button per screen).
3. The **icon mapping** in [icons.md](icons.md): Lucide at stroke 2, `backpack` for Gear (Q2 as relayed).
4. The **typeface choice** (Q8).
5. The **foundation breakdown**: order, blockers and the gate proposal (Q9, Q10) as the input for the Product Manager.

**Not covered, stays unapproved:** any screen's own frame; the kit sheet (K0); exact palette hex values beyond Q4; states drawn
only as `spec` or `new` in `states.md`; the web; any ADR (only the owner changes those: Q2 needs none and
Q8 needs a new ADR only if the UI face changes, option B).

## Skills used and coverage

**Skills used:** `pc-design-brief` (contract, state sources, kit check, decision log, approval scope), `pc-design-review`
(evidence rules, edge components), `impeccable` (`shape`, `critique` approach, `audit.native` approach for the register),
`better-typography` (type scale, figures, wrapping for the typeface test), `better-colors` (token and contrast handling),
`mobile-native` and `edge-to-edge` (edge components and inset rules), `accessibility` (targets, live regions). The skills
are read as method; no `impeccable` command that writes or syncs was run.

**Coverage:** the code under `apps/android/app/src/main/` (68 Kotlin files: routes in `AppRoutes.kt` and `AppNavHost.kt`,
`Theme.kt`, `Type.kt`, `Spacing.kt`, `components/`, the bottom bar, the drawables) read by search and by excerpt, not line by line.
**Looked at:** 2 of the 16 mockup captures I rendered at the android size (start dark, settings dark; the other 14 were
rendered, not looked at); **3 of 207 Roborazzi goldens** (`logbook_dark`, `dive_dark`, `settings_en_dark`) — every other row's
status comes from file names and code; 2 of 6 typeface sheets at full size (dark 360, light 320; the other 4 only by their
numbers) and the two icon sheets (light v1, dark v2 at stroke 2); **5 of the 144 QA device captures** (FAH-748: Logbook scrolled,
Dive detail, Settings, the Discard dialog; dark, 1.0×, English), which show the same old design as the goldens. The remaining
139 captures were taken by QA and are not judged by me; QA reports no clipping, inset or crash defect. **Not done:** no TalkBack
check, no axe run (no web UI is judged here), no full German UI and no 2.0× font-scale render of the typeface test (one German
line only). Statuses are `old` by golden, code and (for the rows named in the register) device capture; none is `kit` or `redesigned`.

**Evidence labels** used in the documents: *measured* (CSS, font tables, grep counts, rendered widths), *seen* (named sheet or
golden), *judged* (opinion against a named rule: the icon verdicts `close` / `different` and the typeface character notes).
