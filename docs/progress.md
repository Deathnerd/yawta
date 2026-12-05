# Progress

Living status doc. Read first, update at every phase boundary. Last updated: <date>.

## Current state

- Repo cut from `InfiniteRoomLabs/template-repo`. Toolchain (`mise.toml`), gate (`mise run check`), CI, LikeC4 architecture workspace, and the Claude Code harness bootstrap are in place; no product code yet.
- Not yet planned: no `GOAL.md`, no locked design spec, no phase roadmap.
- A draft design spec exists: `docs/superpowers/specs/2026-12-04-yawta-design.md`, with reference files in `docs/reference/`. It was written before `/new-goal-loop` ran and nothing in it is locked. The template has not been cut yet; the placeholder values are in the spec's Appendix A.

## Phase ledger

| Phase | Status | Branch / merge | Notes |
|---|---|---|---|
| <n> <name> | not started | `phase-<n>/<slug>` | <notes> |

## Discoveries

- <date>: <discovery that changed the plan or the spec, with a pointer to the STATE AS OF callout>

## Next action

Cut the template (README "Using this template", values in the draft spec's Appendix A), then run `/new-goal-loop <what you are building>` with the draft spec as the design input to produce the locked design spec, `GOAL.md`, and the phase work orders. Settle the spec's open decisions (section 14) first.

## How to resume in a fresh session

1. Read this file, then `GOAL.md`, then `CLAUDE.md`.
2. `git status --porcelain` must be empty and `git log --oneline -5` should match the ledger above. If not, reconcile before starting.
3. Read only the spec sections the current phase names.
4. Start the goal.
