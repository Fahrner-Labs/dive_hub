---
title: Agent skills
summary: The agent skills installed in the repository and the project rules that win over them.
status: living
date: 2026-12-18
---

# Agent skills

Rule (see [AGENTS.md](../AGENTS.md#skills)): load the skills your task names. Before using one, read its entry under
[Overrides](#overrides). Skills for DiveHub's stack (its frameworks and libraries) live here, so every agent and
person working in this repository has them. Generic skills for a role (design taste, icons, review method) live in the
Paperclip company library and are given per agent; their DiveHub rules still go under [Overrides](#overrides) here.

## How to search and install

- Search: `npx skills find <topic>`, or browse [skills.sh](https://skills.sh/).
- Vet: author/affiliation, repo activity, the SKILL.md and every bundled file (scripts,
  remote fetches), overlap with skills we already have. Install counts alone are not a signal.
- Install at project level, copied and pinned: `npx skills add <owner/repo> -s <skill> --copy`
  (files land in `.claude/skills/`, the version is pinned in `skills-lock.json`).
- Project-specific adjustments go under [Overrides](#overrides), never into the skill files.

## Installed

| Skill | Source | For | Since |
|---|---|---|---|
| vitest | antfu/skills | unit and integration tests | 2026-10-02 |
| vite | antfu/skills | web client build | 2026-10-02 |
| pnpm | antfu/skills | monorepo, workspaces | 2026-10-02 |
| tanstack-query-best-practices | deckardger/tanstack-agent-skills | server state in the web client | 2026-10-02 |
| vercel-react-best-practices | vercel-labs/agent-skills | React performance (SPA rules only) | 2026-10-02 |
| fastify-best-practices | mcollina/skills | Fastify routes, plugins, schemas, OpenAPI | 2026-10-02 |
| postgres-drizzle | ccheney/robust-skills | Drizzle schema, queries, migrations | 2026-10-02 |
| playwright-cli | microsoft/playwright-cli | driving a browser, writing and debugging Playwright tests | 2026-10-03 |
| better-auth-best-practices | better-auth/skills (20c9e88) | Better Auth server and client config, adapters, sessions, plugins | 2026-12-08 |
| better-auth-security-best-practices | better-auth/skills (20c9e88) | rate limits, secrets, CSRF, trusted origins, cookies, sessions | 2026-12-08 |

Install with telemetry off: `DISABLE_TELEMETRY=1 npx skills add <owner/repo> -s <skill> -a claude-code --copy -y`.

## Overrides

Where a skill and this project disagree, these rules win.

- **vercel-react-best-practices**: our web client is a Vite SPA, not Next.js. Ignore the
  `server-*` rules (React Server Components, server actions).
- **tanstack-query-best-practices**: community skill, not from TanStack; official docs win on conflict.
- **playwright-cli**: tests live in `apps/web/e2e` and run with `pnpm --filter @dive-hub/web test:e2e` (every test has an area tag, [ADR 0023](decisions/0023-faster-checks.md))
  (installed Edge/Chrome; don't run `npx playwright install`). Keep tests at the User's level: roles,
  labels and visible text, not CSS classes. A new page or state gets a case in `e2e/ui-quality.spec.ts`
  ([page rules](spec/design-system.md#rules-every-page-follows)).
- **better-auth-\***: follow [ADR 0011](decisions/0011-better-auth.md). Run the auth CLI at the project's pinned
  version (not `@latest`), generate into its own schema file, never `drizzle-kit push` (migrations are generated,
  reviewed and committed, and the owner decides them), and don't run `npx auth mcp`.
- **frontend-design** (Paperclip library, not installed here): the brief is already written — the
  [design system](spec/design-system.md) with [ADR 0019](decisions/0019-tonal-surfaces.md) and
  [ADR 0064](decisions/0064-ui-overhaul.md). Skip its
  "identify the subject matter" step, and don't re-open palette, typeface (Poppins) or tokens
  (`design/tokens.css`): use the skill to critique a new or reshaped screen against the generic defaults it
  names. Its copy guidance applies to the English source strings (i18next; German ships alongside), where
  sentence case is already the rule.
