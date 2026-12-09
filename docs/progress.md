# Progress

Living status doc. Read first, update at every phase boundary. Last updated: 2026-12-09.

## Current state

- Phase 0 is done: the repository is cut from `InfiniteRoomLabs/template-repo`, the planning session ran, and the design spec (`docs/superpowers/specs/2026-12-04-yawta-design.md`) is locked. Every open decision is settled (spec sections 3 and 14).
- The repository moved to `InfiniteRoomLabs/yawta` on 2026-12-09. No ruleset exists yet; `main` takes direct pushes through Phase 2.
- No product code yet. The gate (`mise run check`) has one step, `arch`, and is green. The LikeC4 model holds the `user` actor and the `yawta` system.
- `<toolchain>` (in `CLAUDE.md` and `README.md`) is filled by Phase 1 and `<gate-steps>` (in `TESTING.md`) by Phase 2, once they are true.
- Tooling on the development machine: `mise`, a JDK, `adb`, and an Android emulator image with hardware acceleration are present. `mise run redact` is wired through a gitignored `mise.local.toml`.
- No secrets exist yet. The signing key is created by the owner in Phase 3.

## Phase ledger

| Phase | Status | Branch / merge | Notes |
|---|---|---|---|
| 0 template-cut | SHIPPED 2026-12-09 | `phase-0/template-cut`, merge `7b8d59f` | Template cut, decisions, locked spec, `GOAL.md`, work orders |
| 1 skeleton-and-gate | in progress | `phase-1/skeleton-and-gate` | Toolchain, Gradle skeleton, seven gate steps, CI |
| 2 e2e-and-ci | not started | `phase-2/e2e-and-ci` | Instrumented test, `e2e` step, emulator in CI |
| 3 release-and-enforcement | not started | `phase-3/release-and-enforcement` | Attended once (signing key). Rulesets, release workflow, v0.1.0 |
| 4 plan-view | not started | `phase-4/plan-view` | v0.2.0 |
| 5 plan-import | not started | `phase-5/plan-import` | v0.3.0 |
| 6 tracking | not started | `phase-6/tracking` | v0.4.0 |
| 7 tracked-values-log | not started | `phase-7/tracked-values-log` | v0.5.0 |
| 8 timers | not started | `phase-8/timers` | v0.6.0 |
| 9 reminders | not started | `phase-9/reminders` | v0.7.0 |
| 10 hardening | not started | `phase-10/hardening` | Attended (manual tests on the phone). v1.0.0 |
| 11 history-scrub | not started | `phase-11/history-scrub` | Attended. Audit only unless a leak is found |

## Discoveries

- 2026-12-09: file managers share `.json` files under several MIME types, so the share filter was widened (spec section 7, STATE AS OF callout; fact X-12).
- 2026-12-09: release tags and a history rewrite exclude each other, so any rewrite must happen before v0.1.0 (spec R-12); Phase 11 is an audit.
- 2026-12-09: the development machine checks out CRLF and the repository has no `.gitattributes`; Phase 1 adds it first (spec R-13).
- 2026-12-09: scripts cannot be started directly on Windows; every script needs a mise task (spec R-14). `mise run redact` was added for the redaction check.
- 2026-12-09: several platform facts are INFERRED or TODO, not confirmed; spec section 17 names the phase that must settle each.

- 2026-12-09 (Phase 1 premise): versions confirmed from primary sources (spec section 10 callout, fact X-13). The last stable detekt predates the Gradle 9 and AGP 9 toolchain, so a pre-release may be the one exception to "latest stable" (same callout).

## Next action

In a fresh session run `/goal complete everything in @GOAL.md` to ship Phase 1 (skeleton-and-gate).

## How to resume in a fresh session

1. Read this file, then `GOAL.md`, then `CLAUDE.md`.
2. `git status --porcelain` must be empty and `git log --oneline -5` should match the ledger above. If not, reconcile before starting.
3. Read only the spec sections the current phase names.
4. Start the goal.
