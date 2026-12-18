---
title: Releases and CI
summary: Where Dive Hub's release procedure and CI workflows are, and what a release agent may and may not do with them.
status: living
date: 2026-12-18
---

# Releases and CI

Project rules for cutting Dive Hub releases and changing its CI.

- **Procedure:** [docs/releases.md](../releases.md), followed exactly: tag on `main`, then dispatch the lane with that
  tag. A failed run is repaired by dispatching the same tag again; a release tag is never deleted or re-pushed.
- **Workflows:** `.github/workflows/` - `check.yml` (the pull-request tier: the selected part plus `@smoke`; the
  full check runs nightly, on demand and on a release tag; the jobs are in `check-jobs.yml`), `release.yml` (the
  server image, gated by a full check on the tag's commit), `android-release.yml` (Android app), `dco.yml`
  (sign-off check), `code-graph.yml` and `repo-map.yml` (navigation artefacts on every merge to `main`).
- **Dry run before the first real release:** before the first real release on a new or changed release workflow, run it
  once on a throwaway tag and check that every artifact path in the run and the GitHub Release resolves.
- **The end of a release:** a green publish run and the GitHub Release. Deploying to an instance and announcing are
  the owner's steps.
