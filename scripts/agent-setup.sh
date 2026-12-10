#!/bin/sh
# Prepares a fresh checkout for work: dependencies and git hooks.
# Paperclip agents run this when their workspace is created (one convention across Fahrner-Labs
# repositories: each repo provisions itself), humans can run it once per clone.
set -eu
cd "$(dirname "$0")/.."

pnpm install --frozen-lockfile
pnpm hooks:install
