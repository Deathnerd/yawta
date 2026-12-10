# Progress

Living status doc. Read first, update at every phase boundary. Last updated: 2026-12-10.

## Current state

- Phase 1 is done: the app builds (`com.infiniteroomlabs.yawta`, one activity that shows the app name), and the gate (`mise run check`) has seven steps -- `fmt`, `lint`, `banned`, `test`, `cover`, `build`, `arch` -- green on the Windows development machine and in CI on Linux. A dirty tree fails the gate.
- Toolchain, pinned: Temurin 25 (`mise.toml`), Gradle 9.9.3 (wrapper), Android Gradle plugin 9.5.3, Kotlin 2.5.0, Compose BOM 2026.12.00, Robolectric 4.18.1, Kover 0.9.11, ktlint 1.8.0, detekt 1.23.8 as its CLI (`gradle/libs.versions.toml`), platform API 37 and Build Tools 37.0.0 (`scripts/android-sdk.sh`). `mise install` plus `mise run sdk -- --accept-licenses` is the whole setup.
- The merged manifest requests no platform permission, keeps androidx.core's own signature permission, and exports only the launcher activity; the `build` step checks all three.
- The repository is `InfiniteRoomLabs/yawta`. No ruleset exists yet; `main` takes direct pushes through Phase 2 (K-17).
- `<gate-steps>` (in `TESTING.md`) is the only template placeholder left; Phase 2 fills it once the `e2e` step exists.
- Tooling on the development machine: `mise`, `adb`, and an Android emulator image with hardware acceleration are present. `mise run redact` is wired through a gitignored `mise.local.toml`.
- The release signing key exists (created by the owner on 2026-12-10, ahead of Phase 3): the `release` environment holds the four `YAWTA_*` signing secrets and the repository variable `YAWTA_CERT_SHA256` is set. It is the organization's one Android release key (spec 12.5, STATE AS OF callout). Phase 3 confirms the names with `gh secret list --env release` instead of parking for the key.
- Every commit by the owner carries a GitHub no-reply address. New commits get it from a repository-level git setting; the earlier ones were rewritten on 2026-12-10 at the owner's request, and `main` and `phase-1/skeleton-and-gate` were force-pushed. Trees, messages, and dates did not change, but 19 of the 23 commit hashes did: the hashes cited in `GOAL.md`, in this file, and in `docs/phases/1/reports/` were updated to the new ones. The Phase 1 merge is `da444c3`. The old hashes still resolve on GitHub through pull requests 1 and 2, which keep their own copies of the old commits.

## Phase ledger

A shipped phase is identified by its pull request; the merge commit is the one `git log --merges --first-parent main` shows for that branch.

| Phase | Status | Branch / merge | Notes |
|---|---|---|---|
| 0 template-cut | SHIPPED 2026-12-09 | `phase-0/template-cut`, merge `24d0baa` | Template cut, decisions, locked spec, `GOAL.md`, work orders |
| 1 skeleton-and-gate | SHIPPED 2026-12-09 | `phase-1/skeleton-and-gate`, pull request #2 | Toolchain, Gradle skeleton, seven gate steps, CI. Reports in `docs/phases/1/reports/` |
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

## Carried into later phases

Findings of the Phase 1 review gate that were triaged as "not in this phase". Each belongs to the scope of a phase that is already approved; the lead writes them into that phase's goal block when it retargets `GOAL.md`. Sources: `docs/phases/1/reports/security.md` (SEC), `code-review.md` (CR), and the fix-round section of `implementer.md`.

| Into | Item | Source |
|---|---|---|
| Phase 2 | Pin the `mise` version the CI job installs | SEC advisory 6 |
| Phase 2 | `banned` also stops `@SdkSuppress`, `@RequiresDevice`, and `@FlakyTest` without an issue link, and a detekt rule set to `active: false` | CR-6; fix round |
| Phase 2 | The emulator and system image the SDK script adds are pinned by version; say in the spec whether a digest is available for them | SEC advisory 4 |
| Phase 3 | Gradle dependency verification (`gradle/verification-metadata.xml`, SHA-256), generated on Gradle 9.9.2 or later | SEC advisory 5 |
| Phase 3 | Release workflow: a signed build with empty signing secrets must fail, not produce an unsigned APK; the signed build runs without the configuration cache and the build cache; no `secrets: inherit` | SEC advisory 7 |
| Phase 3 | `dependenciesInfo { includeInApk = false }` for the release APK | SEC advisory 12 |
| Phase 3 | Restrict the `release` environment to `v*` tags before the release workflow reads a secret; it was created without any protection rule | spec 12.5 callout of 2026-12-10 |
| Phase 3 | The key alias is not `yawta` and the two password secrets are equal (PKCS12); the fingerprint variable uses keytool's colon-separated form | spec 12.5 callout of 2026-12-10 |
| Phase 10 | Backup rules (`dataExtractionRules`), with fact X-9 | SEC advisory 10 |

## Discoveries

- 2026-12-09: file managers share `.json` files under several MIME types, so the share filter was widened (spec section 7, STATE AS OF callout; fact X-12).
- 2026-12-09: release tags and a history rewrite exclude each other, so any rewrite must happen before v0.1.0 (spec R-12); Phase 11 is an audit.
- 2026-12-09: the development machine checks out CRLF and the repository had no `.gitattributes`; Phase 1 added it first (spec R-13).
- 2026-12-09: scripts cannot be started directly on Windows; every script needs a mise task (spec R-14). `mise run redact` was added for the redaction check.
- 2026-12-09: several platform facts are INFERRED or TODO, not confirmed; spec section 17 names the phase that must settle each.
- 2026-12-09 (Phase 1 premise): versions confirmed from primary sources (spec section 10 callout, fact X-13).
- 2026-12-09 (Phase 1): Kover 0.9.11 calls APIs that Gradle 9.8 and 9.9 deprecate, and Gradle 9.7.1, the newest release without those deprecations, is inside ten published Gradle security advisories fixed by 9.9.2. Gradle stays at 9.9.3; Kover is applied only in the `cover` step, which tolerates exactly Kover's known deprecation messages (spec section 10).
- 2026-12-09 (Phase 1): detekt 1.23.8 runs as its CLI and passes Kotlin syntax newer than 2.0 silently; in the sample QA tried, its rules still ran inside the new constructs. The phase that first uses such syntax checks that with a planted violation (spec section 10).
- 2026-12-09 (Phase 1): the command-line tools' `sdkmanager` is a wrapper that fetches an unpinned Android CLI; the SDK script installs a pinned CLI by SHA-256 instead (spec section 10).
- 2026-12-09 (Phase 1): androidx libraries add to the merged manifest. androidx.core's signature permission is kept and allowed; androidx.profileinstaller's exported receiver is removed by a build task (spec section 7).
- 2026-12-09 (Phase 1): Android Lint's "newer version available" checks are active whether or not the build names them; naming them as informational is what keeps an upstream release from failing the gate (spec section 10).
- 2026-12-10 (Phase 2 premise): the emulator runner action installs its own unpinned SDK tools and accepts licenses implicitly, so CI runs a Gradle managed device from the gate instead; the system image is `system-images;android-37.0;default;x86_64` (spec section 12.1 callout).

## Next action

In a fresh session run `/goal complete everything in @GOAL.md` to ship Phase 2 (e2e-and-ci).

## How to resume in a fresh session

1. Read this file, then `GOAL.md`, then `CLAUDE.md`.
2. `git status --porcelain` must be empty and `git log --oneline -5` should match the ledger above. If not, reconcile before starting.
3. Read only the spec sections the current phase names.
4. Start the goal.
