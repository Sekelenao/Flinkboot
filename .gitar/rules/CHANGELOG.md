---
title: "Changelog Update"
description: "Verify CHANGELOG.md is updated for user-facing changes"
type: check
when: "PRs introducing user-facing features, breaking changes, configuration schema updates, or bug fixes"
actions: "Verify CHANGELOG.md has an entry under the current unreleased section; ignore internal refactorings, docs-only, test-only, or CI/chore PRs"
---

# Changelog Update

Check whether the pull request introduces a user-facing change:

- If yes, verify that `CHANGELOG.md` is updated under the current unreleased section following the repository's existing format.
- If the PR is strictly an internal refactoring, test-only, documentation-only, CI, or repository tooling/chore change, pass without requiring a `CHANGELOG.md` entry.
