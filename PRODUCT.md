# Product

<!-- impeccable:product-schema 1 -->

<!--
Drafted by the Design Consultant (FAH-657) from the repository, not from an interview. Every fact below is
taken from the spec, the ADRs or the code and links to its source. Lines marked [inferred] are the Consultant's
reading and wait for the owner's confirmation on the issue. No aesthetics here: those are in DESIGN.md.
-->

## Platform

web

<!-- [inferred] The record allows one value. Dive Hub is a web client plus a native Android client (Kotlin, Compose)
that deliberately carries the same visual identity instead of adapting to Material, so `web` fits the design language.
The Android client is named under Capabilities. If the owner prefers `android` or `adaptive`, the impeccable native
references load for every design task. -->

## Users

- **Divers who keep a logbook**: recreational and technical divers who import dives from a dive computer or watch
  (Garmin, Suunto, Oceanic+ export) and read them back: depth profiles, durations, sites, buddies, gas, equipment.
- **The person or group that hosts the instance**: a family, a dive club or a dive centre
  ([spec](docs/spec/README.md)). One instance serves several Users; one User manages one or more Divers (own, child,
  centre guest) ([ADR 0028](docs/decisions/0028-shared-divers-and-participants.md)).
- **Admins**: set up the instance, invite Users, manage Connections, backups and AI access.
- Situations [inferred]: at a desk or on a phone after a dive day (import, decide on duplicates, add notes), before a
  dive (planning tools: lead, MOD, NDL, gas plan), and between dives (equipment service reminders). Reading and keeping
  records is the main job; planning output can be safety-relevant.

## Product Purpose

A **self-hosted hub for divers**: the trunk for everything dive-related. It ingests dive data from several Sources,
stores it as the single source of truth under the User's own control, and can forward it to connected services
(SSI first). Success: the Diver's complete logbook lives on an instance they own, is correct, and is easy to read
and keep. ([spec](docs/spec/README.md))

## Positioning

Independent of any single vendor or platform: Garmin, Suunto and others are Sources, not owners. Own data model with UDDF
as an adapter ([ADR 0003](docs/decisions/0003-own-data-model-uddf-as-adapter.md)), several Recordings per Dive with
manual overrides winning, and 3-way merge on re-import. Self-hosted and source-available (BUSL 1.1, Apache-2.0 after
four years; [ADR 0086](docs/decisions/0086-busl-1-1-with-apache-2-0-change-license.md)). A hosted dive-log app cannot
truthfully offer "your data stays on your server".

## Operating Context

- Deployed with Docker Compose: one app image (API, web client, worker) plus PostgreSQL
  ([ADR 0004](docs/decisions/0004-system-architecture.md), [self-hosting](docs/self-hosting.md)).
- Clients: React web client (`apps/web`) and a native Android client (`apps/android`, Kotlin and Jetpack Compose,
  [ADR 0073](docs/decisions/0073-android-app-in-monorepo-kotlin-compose.md)), both on the same API
  ([client contract](docs/spec/clients.md)).
- Phase 1 ingestion is file import (Garmin FIT, Suunto JSON and FIT, UDDF); live arrivals, duplicate decisions
  ("Review") and Targets follow the import.
- Used on desktop, tablet and phone, in English and German, metric and imperial; light and dark follow the system.
- An MCP connector lets a User's LLM client read their logbook, read-only ([ADR 0035](docs/decisions/0035-mcp-connector.md)).

## Capabilities and Constraints

- Areas today: Logbook, Divers, Equipment (service intervals), Dive sites, Dive centres, Tools (lead estimate, MOD and
  bottom time, gas plan), Settings (Display, security, Connections, AI access, Devices, Administration).
- Domain vocabulary is fixed by the [glossary](docs/glossary.md) (Dive, Diver, User, Recording, Source, Target, Dive
  site, Operator, …); German UI terms are listed per glossary entry. German uses informal "du".
- Dive assessment gives findings with value, threshold, source and recommendation, never a score
  ([ADR 0036](docs/decisions/0036-dive-assessment.md)).
- Safety-relevant output exists (limits, out-of-range values, gas rules: [ADR 0032](docs/decisions/0032-mod-and-no-decompression-limits.md),
  [ADR 0033](docs/decisions/0033-gas-plans-rules-and-groups.md)). It is advice, not a dive computer.
- Stored in SI-based units, converted only for display; the unit system is a User preference.
- Undecided: what roles exist beyond admin; relationship to existing dive log apps ([spec, open questions](docs/spec/README.md#open-questions)).

## Brand Commitments

- Name: **Dive Hub** (`translate="no"`). The mark is the **diver-down flag** (red and white).
- Binding visual commitments are already decided and live in DESIGN.md and the
  [design system](docs/spec/design-system.md): Poppins ([ADR 0014](docs/decisions/0014-design-system-and-localization.md)),
  the framed sheet ([ADR 0064](docs/decisions/0064-ui-overhaul.md)), tonal surfaces and one comfortable density
  ([ADR 0019](docs/decisions/0019-tonal-surfaces.md)).

## Evidence on Hand

- Real dive files and fixtures in `samples/`; research notes in `docs/research/`; UI review notes
  ([UI review](docs/research/2026-10-03-ui-review.md)) and three design audits recorded on FAH-644.
- Absent, never to be invented: customer or user numbers, testimonials, benchmarks, pricing, hosted-service claims.

## Product Principles

1. **The logbook is the product.** Reading and keeping dive records comes first; everything else supports it.
2. **Your data, your server.** No lock-in; sources and targets are replaceable, imports are reversible and merges visible.
3. **Numbers must be right and explained.** Every limit, finding or estimate shows its value, its threshold and its source.
4. **The User decides when it is ambiguous.** Duplicates, merges and pushes ask, say what will happen, and offer undo.
5. **Works for a whole club.** Several Users and Divers, two languages, two unit systems, any phone.

## Accessibility & Inclusion

WCAG 2.2 AA on web and Android: keyboard and TalkBack operable, contrast measured in both schemes, text scales to 200 %,
no sideways scroll from 320 px, `prefers-reduced-motion` respected, English and German complete
([design system, accessibility baseline](docs/spec/design-system.md#accessibility-baseline)).
