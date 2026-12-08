---
title: Releases and CI
summary: Where Dive Hub's release procedure and CI workflows are, and what a release agent may and may not do with them.
status: living
date: 2026-12-09
---

# Releases and CI

Project rules for cutting Dive Hub releases and changing its CI.

- **Procedure:** [docs/releases.md](../releases.md), followed exactly: tag on `main`, then dispatch the lane with that
  tag. A failed run is repaired by dispatching the same tag again; a release tag is never deleted or re-pushed.
- **Workflows:** `.github/workflows/` - `check.yml` (the PR gate, `pnpm check:full`), `release.yml` (the server
  image), `android-release.yml` (Android app), `dco.yml` (sign-off check), `code-graph.yml` and `repo-map.yml`
  (navigation artefacts on every merge to `main`).
- **The end of a release:** a green publish run and the GitHub Release. Deploying to an instance and announcing are
  the owner's steps.
