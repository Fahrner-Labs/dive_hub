---
title: QA
summary: How Dive Hub is tested by hand and on the device - browser test setup, review capture, the Android app on the test phone.
status: living
date: 2026-12-18
---

# QA

Project rules for verifying Dive Hub in the browser and on the Android test device.

## Browser

- The repository's Playwright setup: tests in `apps/web/e2e`, run with `pnpm check --tests <filter>` (records what
  passes) or `pnpm --filter @dive-hub/web test:e2e`; every test carries an area tag ([development.md](../development.md)).
  The `playwright-cli` skill drives a browser by hand.
- Review material: `pnpm --filter @dive-hub/web review:capture` with `REVIEW_AREAS` for the affected areas.
- Test data and test accounts only: the seeded e2e User and Dive, or accounts created for the test. Never real
  accounts, credentials or cookies from a real browser.
- **Older restore or import formats:** none. Dive Hub has no older restore or import format: `.divehub-backup` is
  version 1 only (other versions are refused), and file imports (FIT, Suunto JSON/FIT, UDDF) have no older version.

## Android app on the device

- Packages: release `com.fahrnerlabs.divehub`, debug `com.fahrnerlabs.divehub.debug`; they install side by side.
  Install a build with `adb install -r <apk>`, clear its data with `adb shell pm clear com.fahrnerlabs.divehub`
  (release) or `adb shell pm clear com.fahrnerlabs.divehub.debug` (debug).
- Logs: `adb logcat` filtered to the app's process (`--pid=$(adb shell pidof com.fahrnerlabs.divehub)` for release,
  `--pid=$(adb shell pidof com.fahrnerlabs.divehub.debug)` for debug) and the tags the issue names (for example
  `FirebaseApp`, `PushWorker` for push).
- Debug builds have no push (no FCM registration and no token); use a release build to test push. They still sync by
  polling and the foreground stream.
- Name the build in every report: the release tag, or the commit for a debug build.
- Goldens never come from the device: they are recorded by Roborazzi on the JVM.
