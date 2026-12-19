---
title: "ADR 0095: Android release key replaced and application ID moved to com.fahrnerlabs.divehub"
summary: The lost Android release signing key is replaced with a new key and the application ID moves to com.fahrnerlabs.divehub; the old releases keep their signature and ID and are not updated, users reinstall once, and a new key-custody rule records the certificate fingerprint and verifies the backup.
status: proposed
date: 2026-12-19
---

# ADR 0095: Android release key replaced and application ID moved to com.fahrnerlabs.divehub

## Status
Proposed – 2026-12-19. Amends [ADR 0077](0077-android-app-distribution.md) D2 (key custody) and D6 (the release/debug
signing boundary and fresh installs). Drafted on the Paperclip issue [FAH-801](https://paperclip.privatenode.de/FAH/issues/FAH-801). The
owner accepts it by merging its pull request: `docs/decisions/**` is CODEOWNERS-protected.

## Context
The Android release signing key is lost. [ADR 0077](0077-android-app-distribution.md) D2 required a confirmed
encrypted cold backup before the first release-candidate tag; it was not made. GitHub Actions secrets are write-only,
so neither the keystore nor its passwords can be read back or recovered. Android refuses updates signed by a
different key, and an application ID identifies one installed app, so the old line cannot be continued.

The owner replaces the key and, in the same step, moves the Android application ID to
`com.fahrnerlabs.divehub` (matching `com.fahrnerlabs.nomadtrack` for NomadTrack). Both changes make every existing
install a fresh install, so they are done once, together, before any Play Store presence (ADR 0077 D1: none).

## Decision
- **A new release key.** The owner generates it, keeps it in his password manager and sets the four GitHub Actions
  secrets (`ANDROID_RELEASE_KEYSTORE_BASE64`, `ANDROID_RELEASE_KEYSTORE_PASSWORD`, `ANDROID_RELEASE_KEY_ALIAS`,
  `ANDROID_RELEASE_KEY_PASSWORD`). The release lane and its secrets are unchanged.
- **New application ID `com.fahrnerlabs.divehub`.** The installed package and its authorities use the new ID. The
  Kotlin `namespace` stays `dev.divehub.android`, so package names, imports and manifest component names are not
  renamed in this change.
- **The old line is closed.** `android-v0.1.0` to `android-v0.3.0` keep their old signature and application ID and
  are not updated by the new line. A user installs the new app next to or instead of the old one. The old releases
  stay on the Releases page marked as superseded, as the owner chooses.
- **What changes for users.** The new app is a fresh install: sign in again, and the local read store is rebuilt by
  sync from the server (ADR 0075; sync phases and the feed bootstrap in ADR 0083 D6). Server-side accounts and
  logbooks are untouched. Device-local-only data is not carried over: the active session, app preferences (instance
  address, polling interval), the local diagnostics buffer, and any queued offline writes or scan actions not yet
  replayed (ADR 0084) — including the scan results tied to them.
- **What changes for self-hosters.** Firebase matches an Android app by its package name, so operators must
  register the Android app with `com.fahrnerlabs.divehub` in their own Firebase project and update
  `DIVEHUB_FCM_CLIENT_CONFIG`; the old `app.divehub.android` registration does not reach the new app.
- **Key custody that closes the gap.** The keystore, alias and both passwords are stored in the owner's password
  manager **before** the GitHub secrets are set. The backup is verified by restoring it once. This ADR records the
  new certificate's public SHA-256 fingerprint so a later release check can compare
  `apksigner verify --print-certs` against it:

  **SHA-256 fingerprint:** _pending — the owner supplies it in a comment on [FAH-801](https://paperclip.privatenode.de/FAH/issues/FAH-801) once the new key is generated._

## Consequences
- Existing users install the new app once; the old app remains separately installed until they remove it.
- A future key rotation again means a new signing identity and reinstall; the custody rule and fingerprint check make
  an accidental loss visible before a release.
- Self-hosters who use push with the official app register the new Firebase package name once.
- The Kotlin namespace rename is left out; the code tree keeps `dev.divehub.android`.
