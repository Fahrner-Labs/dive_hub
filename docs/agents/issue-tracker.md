---
title: Issue tracker
summary: Where agent skills find and publish work for Dive Hub - Paperclip, not GitHub Issues - and its conventions for specs, tickets and labels.
status: living
date: 2026-12-18
---

# Issue tracker: Paperclip

Work for Dive Hub is tracked in Paperclip ([ADR 0065](../decisions/0065-work-runs-through-paperclip.md)), not in
GitHub Issues.

## Conventions

- A feature or epic is one Paperclip issue. Its spec is that issue's document `spec`; the grilling notes are its
  document `grill`, the ticket breakdown its document `tickets`.
- Tickets are child issues of that issue, with Paperclip's native blocking links (`blockedByIssueIds`). One ticket =
  one branch = one pull request.
- Every issue for the Software Engineer (a ticket, a bug, a follow-up, a critique request) carries the project
  (`projectId`) and the issue it comes from (`parentId`). Without a project his run has no repository and fails at
  setup; the review gate hands such an issue back to whoever created it.
- Each ticket is a vertical slice: once merged, a person can use what it adds, or it stays hidden until the ticket
  that completes it. Its tests, browser test included, are part of the same ticket (tests first).
- When one issue builds a shared component, every other issue that uses it names that issue and component.
- Language: English for everything written in the work, from the grilling questions and notes, spec and tickets to
  comments, question cards, commits and pull requests. German lives only in the product's German texts.
- Labels describe the kind of work, nothing else: `ui` (changes what a person sees: web screens, components,
  Android UI), `no-code` (no code change). Review stages are set by the review gate, never by hand or by a skill.
- No triage labels.

## Bugs

- **Clear bug** (what is wrong and what should happen instead fit in two sentences, no product decision): one issue,
  assigned to the Software Engineer, fixed with `pc-diagnose`. The issue says what happens, what is expected, where
  (web or Android, which screen) and how to trigger it if known, and carries `ui` when the fix changes what a person
  sees.
- **Open questions** (maybe intended behaviour, several possible fixes, or more than one ticket of work): the issue
  goes to the Product Manager, who either cuts it straight into one ticket or grills first.
- An engineer who finds that a bug needs a product decision asks the owner with a question card; if the answer
  turns it into a feature, the owner hands the issue to the Product Manager.

## When a skill says "publish to the issue tracker"

Write the issue document or create the child issues through the Paperclip API (the `paperclip` skill). In a local
session without Paperclip access, write the text to a file and say where it is, so it can be added to the issue.

## When a skill says "fetch the relevant ticket"

Read the Paperclip issue (description, comments) and, for a ticket, its parent's `spec` document.
