---
title: Domain docs
summary: Where agents find Dive Hub's glossary and ADRs, their format and who decides them.
status: living
date: 2026-12-18
---

# Domain docs

How engineering work uses Dive Hub's domain documentation. The usual defaults (`GLOSSARY.md` at the root, ADRs in
`docs/adr/`, a skill's own ADR format) do not apply here.

## Where they are

- **Glossary:** [docs/glossary.md](../glossary.md), single context.
- **ADRs:** [docs/decisions/](../decisions/), numbered `NNNN-title.md`, new ones copied from
  [template.md](../decisions/template.md) (not the skill's ADR format).
- **Who decides:** the owner. `docs/decisions/**` needs the owner's review ([CODEOWNERS](../../.github/CODEOWNERS)),
  so ADRs go in their own pull request; the glossary can ride along in it.

## Before exploring, read these

The glossary is searched, not read through ([AGENTS.md](../../AGENTS.md#working-economically)): look up the terms of
the area you work in. Find the ADRs that touch that area through [docs/index.md](../index.md) and read those in full.

## Use the glossary's vocabulary

Name domain concepts (issue titles, proposals, hypotheses, test names, interfaces) with the glossary's terms. A
concept missing from it is either invented language (reconsider) or a real gap (note it as a glossary gap).

## Flag ADR conflicts

If your output contradicts an accepted ADR, say so explicitly ("contradicts ADR NNNN, but worth reopening because
…"). Accepted ADRs change only through a new ADR.

## When to write an ADR

Only for a decision that is hard to reverse, surprising without context, and the result of a real trade-off. The
discussion stays in the Paperclip issue; the ADR links to it.
