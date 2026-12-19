---
title: Review
summary: What a review of a Dive Hub change checks against, on top of the code-review skill's smell baseline, and where the review goes.
status: living
date: 2026-12-18
---

# Review

What a review of a change checks against, on top of the `code-review` skill's smell baseline. A documented rule here
always wins over the baseline.

## Standards sources

- [.claude/agents/architecture-review.md](../../.claude/agents/architecture-review.md): the checklist - module
  boundaries ([ADR 0053](../decisions/0053-module-boundaries.md)), baselines that may only shrink, the ADRs the diff
  touches, repository rules, surgical changes.
- [AGENTS.md](../../AGENTS.md): tests first and the test rules, knowledge in `docs/`, the client contract for new API
  duties, owner-decided paths.
- [docs/skills.md](../skills.md#overrides): the project's overrides of the stack skills the change uses.
- For UI changes: the [design system](../spec/design-system.md) and its page rules.

## Checks the reviewer does not repeat

The edit hook, `pnpm check` and CI's pull-request tier (the selected part plus `@smoke`; the full check runs
nightly) already enforce lint, types, formatting, dependency rules, tests and the license scan. A review reads the
result, it does not rerun or restate them.

## Draft pull requests

Pull requests open as drafts. The last agent review stage marks them ready for the owner (`pc-implement`,
`pc-code-review`, `pc-design-review`). If the issue has no agent review stage after yours, mark the pull request ready
yourself (`gh pr ready <number>`) before you hand the issue to the owner, and say so in your comment.

## Where the review goes

The full review goes on the Paperclip issue; the pull request gets one short comment with the verdict, the number of
findings per axis and a link to the issue.
