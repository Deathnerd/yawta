# GOAL.md -- autonomous next-phase goal

Run with `/goal complete everything in @GOAL.md`. Each run ships exactly one phase of `yawta` through the pipeline: verify premise -> implement -> four-lane review gate -> merge -> ship -> retarget this file. The design oracle is `docs/superpowers/specs/2026-12-04-yawta-design.md` (the "spec"); `CLAUDE.md` holds the conventions and dispatch rules; `docs/progress.md` is where we are.

**Shipped so far:** Phase 0 (template cut and planning session, 2026-12-09; lesson: the redaction check was a silent no-op until `REDACTION_TERMS_RESOLVER` was wired, and it then found a personal account name already on `main`). Next default target: **Phase 1 (skeleton-and-gate)**. Full roadmap in *Retarget* at the bottom.

---

## Goal (current target: Phase 1 -- skeleton-and-gate)

> **Goal -- don't stop until Phase 1 (skeleton-and-gate) ships:**
>
> 1. **Verify the premise before building.** Read the spec sections 2, 3, 9, 10, 11, 12.1, 13, 15 (R-13 to R-15), 17 (X-13) and `CLAUDE.md`. Confirm from the official release pages, not from memory or a search summary: the latest stable Android API level, Android Gradle Plugin, Gradle, Kotlin, Compose BOM, Robolectric (and that it runs against that API level), Kover, ktlint, and detekt versions, and the newest JDK LTS that this AGP and Gradle pair supports; the SHA-256 of the Android command-line tools archives for Windows and Linux and of the Gradle distribution; that `mise` can install that JDK on Windows and on `ubuntu-latest`. Confirm `mise run check` is green on a clean `main` and `mise run redact` reports clean (if it says the term list is not configured, wire `mise.local.toml` as `CLAUDE.md` Gotchas describes before going on). Anything wrong: fix the spec with a `> **STATE AS OF YYYY-MM-DD**` callout in the affected section, note it in `docs/progress.md`, and continue.
> 2. **Implement** on branch `phase-1/skeleton-and-gate` by dispatching ONE implementer (`general-purpose`, `model: "opus"`, work order from `docs/phases/_templates/implementer.md`, pointers to spec sections 2, 3, 7 (permission table only), 9, 10, 11, 12.1). Deliverables, each with an acceptance criterion:
>    - `.gitattributes` first (spec R-13) -- `git ls-files --eol` shows `i/lf` for every text file; `gradlew` and `scripts/*.sh` are LF in the working tree on Windows.
>    - `mise.toml`: pinned JDK in `[tools]`; `ANDROID_HOME` in `[env]` pointing at a gitignored directory inside the repo; one task per script and per gate step (spec R-14) -- `mise tasks` lists `check`, `sdk`, `redact`, and the `arch:*` tasks; no task needs a tool outside `mise install` plus `mise run sdk`.
>    - `scripts/android-sdk.sh` (`#USAGE` script, task `mise run sdk`): verifies the command-line tools archive SHA-256, then installs pinned platform, build tools, and platform tools; license acceptance only through an explicit flag (K-19: an agent may pass it); no emulator or system image yet (Phase 2) -- a second run is a no-op; a wrong checksum fails before anything is unpacked; works in Git Bash on Windows and on Linux.
>    - Gradle: committed wrapper with `distributionSha256Sum`, Kotlin DSL, `gradle/libs.versions.toml`, configuration cache on, `org.gradle.warning.mode=fail`, repositories limited as in spec section 10 -- `mise run check -- build` passes from a clean clone with only `mise install` and `mise run sdk` run first.
>    - Module `app`: application id `com.infiniteroomlabs.yawta` (K-15), launcher label `yawta` (K-14), minSdk 26, compileSdk and targetSdk at the verified latest stable level, single `MainActivity` with a Compose screen that shows the app name, `AppContainer` owned by the `Application` (K-07), version and signing inputs as in spec section 10 (unsigned release when the signing variables are absent), all UI strings as resources -- debug and minified release APKs build; the merged manifest requests no permission at all in this phase.
>    - Tests: one real JVM unit test in `domain` (the rule that `domain` imports neither `android.*` nor `androidx.*`, proven to fail on a planted violation and then cleaned up) and one Robolectric test that the activity shows the app name; every test name starts with a taxonomy tag (`happy_`, `sad_`, `raging_`, `edge_`, `corner_`) -- both run in the `test` step.
>    - Gate steps `fmt`, `lint`, `banned`, `test`, `cover`, `build`, `arch` in `scripts/check.sh`, in that order, each runnable alone, exactly as the table in spec section 10 defines them (the `e2e` step is Phase 2); warnings are errors everywhere; no baseline or suppress file; Kover floors from spec section 11 enforced with the exclusion list in the build file; the `build` step fails on any permission outside spec section 7 and on `INTERNET`; the dirty-tree banner becomes `exit 1` -- for each step, show one planted violation that turns it red, then remove it.
>    - CI (`.github/workflows/ci.yml`): still one job named `check` running `mise run check`; adds `mise run sdk`, Gradle setup with caching and wrapper validation, a concurrency group that cancels superseded pull request runs, `timeout-minutes`, and upload of test reports, the coverage report, and the debug APK even on failure; every action pinned to a full commit SHA with a version comment; `permissions: contents: read`; no secrets -- the run on the pushed branch is green.
>    - Architecture: `yawta.ui` component added to `docs/architecture/model.c4` with its `user -> yawta.ui` relationship, diagrams regenerated with `mise run arch:gen` in the same commit.
>    - Docs: `<toolchain>` filled in `CLAUDE.md` and `README.md` with the Appendix A wording made true; `.gitignore` covers the SDK directory, Gradle and build output, and `local.properties`; `CHANGELOG.md` `[Unreleased]` entries; `CLAUDE.md` Gotchas gains every trap hit; `<gate-steps>` in `TESTING.md` stays until Phase 2.
>    - Acceptance: `mise run check` green on a clean tree on this Windows machine AND in CI on Linux.
> 3. **Four-lane gate** -- dispatch code-review, simplification, and security lanes in parallel (read-only), then the QA lane (the only lane that runs the gate); all `general-purpose`, **`model: "fable"`**. Work orders from `docs/phases/_templates/`. Reports to `docs/phases/1/reports/<lane>.md` AND via `SendMessage` to `team-lead`. Triage, ONE fix commit `fix(skeleton-and-gate): apply the review-gate findings`, re-run the gate, confirm `git status --porcelain` is empty. Stop each agent with `TaskStop` once its report is acted on.
> 4. **Ship** -- update `CHANGELOG.md` and `docs/progress.md` and retarget THIS file to Phase 2 (see *Self-advance*) on the phase branch; run `mise run redact -- --range main..phase-1/skeleton-and-gate`; merge `phase-1/skeleton-and-gate` into `main` with `--no-ff` (body summarises the gate results and any lead overrides); push `main` (K-17: direct pushes are allowed through Phase 2); confirm the CI run on `main` is green.
>
> **Done when:** `mise run check` passes all seven steps locally on a clean tree and in CI on `main`, a clean clone builds with only `mise install` and `mise run sdk`, every deliverable above meets its criterion, `docs/progress.md` and `CHANGELOG.md` are updated, **and `GOAL.md` is retargeted to Phase 2.** **Also done when** the `## Blocked on user` section below names one concrete action only the user can take and the lead has committed it and stopped -- a parked attended step is a clean exit, not a failure. **Stop only** for that, for a genuine decision you + an advisor skill cannot confidently make, or for a permission the harness will not grant.
>
> **When blocked on the user:** write the action under `## Blocked on user`, commit, say so once, and stop **without any further tool calls** (no polling the remote, no status re-prints -- the goal hook treats tool use as progress and re-prompts every few seconds). Never poll for a human.

## Blocked on user

Nothing is parked.

### Self-advance (do this as the last Ship step, every run)

Leave `GOAL.md` pointed at the **next** phase so the following `/goal` run is paste-ready:
- Update **"Shipped so far"** and strike the shipped row in the **Retarget table** (mark `SHIPPED`, add merge sha + one-line lesson).
- Rewrite the **`## Goal` heading + block** for the next phase: stage 1 verifies that phase's premise (include the section 17 facts whose "Re-check in" column names it); stage 2 names the branch, implementer model (from the Retarget table), work-order template, and concrete deliverables with acceptance criteria; stage 3 is the gate with the reviewer model one tier above; stage 4 is ship + retarget.
- From Phase 3 on, stage 4 ships through a pull request: push the phase branch, open the pull request, wait for the `check` run, merge with `gh pr merge --merge`, then push the release tag and confirm the release workflow published the APK (K-21). The retarget is committed on the phase branch before the merge, because `main` takes no direct push.
- Append anything you learned to **Lessons** (process traps only -- feature notes go in `docs/progress.md` and spec callouts).
- **Advance only within the approved roadmap.** If the next row in *Approved roadmap* exists, rewrite the `## Goal` block for it. If it does not, the roadmap is exhausted: write the maintenance/park block below instead of inventing a phase.
- Any follow-on work the lanes surfaced this run goes under *Proposed (needs user approval)*, not into the approved roadmap. It runs only after the user approves it (which moves it up into *Approved roadmap*).
- **Next approved phase after Phase 1: Phase 2 (e2e-and-ci).**

### Parking when the roadmap is exhausted

When no approved phase remains, replace the `## Goal` block with a park block: state that the approved roadmap is done, list the *Proposed* rows (each waiting on the user to approve or on an attended input), and set **Done when** to "the user has approved a proposed row (moved it into *Approved roadmap*) and rewritten this block into that phase, or decided none runs." Mark it **Blocked on user**. A `/goal` run that lands here reads `## Blocked on user`, sees nothing approved changed, and stops after one turn with no tool call.

---

## Lessons from prior runs (read before starting)

- **Verify the premise before implementing.** Autonomous runs regularly discover the goal's own premise wrong (missing features, mislabeled components, stale counts). The oracle's actual behavior wins over the spec; fix the spec in the same run with a `STATE AS OF` callout.
- **Model tiers are pinned in agent definitions, not inherited.** Omitting `model:` on an `Agent` call silently uses whatever the agent file pins (often haiku). Pass `model:` explicitly on every dispatch; reviewers one tier above the implementer (sonnet -> opus, opus -> fable). Never use haiku where a permission prompt could occur -- it has no auto mode and stalls the run.
- **Check the agent's `tools:` list before writing its prompt.** Curated review agents often lack `Bash` or `SendMessage` and will appear to end silently. `general-purpose` (tools `*`) works for every lane.
- **Tell agents HOW to deliver.** A named background agent's final text does not reach the lead by itself. Instruct it to call `SendMessage` to **`team-lead`** (not `main`) with the full report in `message` (not `summary`), AND to write the report to `docs/phases/<n>/reports/<lane>.md`.
- **Only the QA lane runs the gate.** Concurrent gate runs in one tree collide on build/coverage outputs and produce spurious reds. Code-review, simplification, and security lanes are read-only (`git`, `grep`, read).
- **A green HEAD says nothing about a dirty working tree.** Verify `git status --porcelain` is empty before reporting a gate result or claiming a fix landed.
- **The changelog guard is a Claude hook, not a git hook.** Commits on `main` are blocked unless `CHANGELOG.md` is staged; write the changelog entry with the commit, not after. The version guard requires `git add` and `git commit` as **separate tool calls** (no `-a`/`-am`, no `&&` chaining).
- **Bash `cd` persists across tool calls.** Use absolute paths or `git -C <dir>`; never rely on the cwd a previous call left behind.
- **The docs that describe a scrub leak the thing they scrubbed.** A goal's acceptance criterion or a lane report that quotes the real value defeats the scrub, and the redaction check passes if the term list does not know the value yet. Add the project's secret-shaped identifiers to the redaction term list before the first commit that could mention them, and write "the real <thing>" instead of the value everywhere.
- **Lane reports quote what they flag.** Grep every report for the redaction terms and for template placeholders before committing it.
- **(Phase 0) A redaction check that prints "not configured" has checked nothing.** It exits 0 without a resolver. Read its last line, not its exit code; "clean" is the only pass.
- **(Phase 0) On Windows, run scripts through `mise run <task>`.** Starting `scripts/*.sh` directly fails on the `usage` shebang, and `mise exec -- <script>` fails with a Win32 error. A script without a mise task is a missing task.
- **(Phase 0) The arch step compares the working tree with the index.** After `mise run arch:gen`, stage the regenerated files before running the gate, or the staleness check fails on files that are in fact current.
- **(Phase 0) Until `.gitattributes` exists, a gate run on Windows dirties the tree.** The arch step rewrites `docs/architecture/README.md` with mixed line endings. Check `git diff --ignore-cr-at-eol` before believing a dirty-tree report, and make `.gitattributes` the first commit of Phase 1.
- **(Phase 0) A subagent's web research comes back through a summarizing fetch.** Treat its quotes as INFERRED until the page is read directly; spec section 17 records which facts still need that.

## Reference

- **Spec:** `docs/superpowers/specs/2026-12-04-yawta-design.md`. Section 3 is locked; sections 4 to 12 are the build oracle; section 13 is this process and the roadmap; section 17 is the fact ledger.
- **Conventions + dispatch rules:** `CLAUDE.md`. **Status:** `docs/progress.md`. **Testing rules:** `TESTING.md`.
- **Work orders:** `docs/phases/_templates/{implementer,code-review,simplify,security,qa}.md`. Phase artifacts: `docs/phases/<n>/reports/`.
- **Oracle / ground truth:** the spec; `docs/reference/plan.schema.json` and `docs/reference/sample.plan.json` (plan format); `docs/reference/plan-viewer.html` (look and behaviour; the spec wins where they differ); the Android platform documentation at developer.android.com for every platform behaviour in spec section 7.
- **Toolchain:** everything through `mise run <task>`. `mise run check` is the gate; `mise run check -- <step>` runs one step.
- **Exemplars to mirror:** within this repo, the most recently shipped phase. Outside: none; Phase 1 and Phase 4 set the patterns the later phases follow.

## Retarget / roadmap

### Approved roadmap

The phases the user signed off on 2026-12-09 (spec section 13.1 has the full deliverables, exits, and architecture changes). This is the ceiling: the loop runs these and stops. Strike and mark `SHIPPED` as they land. "Attended" means the lead parks for the user at that point. Adding a row here requires the user's approval -- the lead may reorder these but never append a new one on its own.

| Phase | Branch | Implementer -> Reviewers | Effort | Notes |
|---|---|---|---|---|
| ~~**0 template-cut**~~ | `phase-0/template-cut` | lead inline | low | SHIPPED 2026-12-09, merge `7b8d59f`. Template cut, decisions settled, spec locked, repository moved to the organization. |
| **1 skeleton-and-gate** | `phase-1/skeleton-and-gate` | opus -> fable | high | Toolchain, Gradle skeleton, seven gate steps, CI. No release. |
| **2 e2e-and-ci** | `phase-2/e2e-and-ci` | opus -> fable | med | Instrumented test, `e2e` step, emulator in CI. No release. |
| **3 release-and-enforcement** | `phase-3/release-and-enforcement` | opus -> fable | med | **Attended once:** parks for the owner to create the signing key and set the secrets (spec 12.5). Rulesets applied; first pull-request ship; v0.1.0. |
| **4 plan-view** | `phase-4/plan-view` | opus -> fable | high | Plan model, validator, read-only Plan and Notes screens, theme. v0.2.0. |
| **5 plan-import** | `phase-5/plan-import` | sonnet -> opus | med | Settings plan section, picker and share import. v0.3.0. |
| **6 tracking** | `phase-6/tracking` | opus -> fable | high | Stores, sets and checks, progress, rollover. v0.4.0. |
| **7 tracked-values-log** | `phase-7/tracked-values-log` | sonnet -> opus | med | Tracked fields with carry-forward, Log screen. v0.5.0. |
| **8 timers** | `phase-8/timers` | opus -> fable | high | Timer bar, end alarm, notifications. v0.6.0. |
| **9 reminders** | `phase-9/reminders` | opus -> fable | med | Reminder scheduling, system event receiver. v0.7.0. |
| **10 hardening** | `phase-10/hardening` | sonnet -> opus | med | **Attended:** parks for the manual tests on the owner's phone. v1.0.0. |
| **11 history-scrub** | `phase-11/history-scrub` | opus -> fable | low | **Attended.** Always the final row. `public-readiness` audit over tree + full history + commit messages. Release tags cannot move (spec R-12), so this phase rewrites nothing unless the audit finds a leak; then the owner decides. Precondition for nothing else, since the repository is already public. |

**Batch option:** none. Each phase runs in its own `/goal` run.

### Proposed (needs user approval)

Follow-on work the review lanes surfaced mid-run. The lead writes rows here freely; the loop does **not** run them. Each stays here until the user promotes it into *Approved roadmap*. When the approved roadmap is exhausted and this list is non-empty, the run parks (see *Parking when the roadmap is exhausted*) rather than promoting one itself.

| Proposed phase | Why (surfaced by) | Effort | Attended? |
|---|---|---|---|
| Report the template's placeholder-grep inconsistency upstream | Phase 0: spec Appendix A, "Known template inconsistency" | trivial | yes (opens an issue on another repository) |
