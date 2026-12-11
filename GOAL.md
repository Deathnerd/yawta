# GOAL.md -- autonomous next-phase goal

Run with `/goal complete everything in @GOAL.md`. Each run ships exactly one phase of `yawta` through the pipeline: verify premise -> implement -> four-lane review gate -> merge -> ship -> retarget this file. The design oracle is `docs/superpowers/specs/2026-12-04-yawta-design.md` (the "spec"); `CLAUDE.md` holds the conventions and dispatch rules; `docs/progress.md` is where we are.

**Shipped so far:** Phase 0 (template cut and planning session, 2026-12-09; lesson: the redaction check was a silent no-op until `REDACTION_TERMS_RESOLVER` was wired, and it then found a personal account name already on `main`). Phase 1 (skeleton-and-gate, 2026-12-09, pull request #2; lesson: a review lane's proposed fix is a hypothesis until someone runs it -- one would have broken the gate, and the pinned Gradle sat inside ten security advisories that only the security lane looked for). Phase 2 (e2e-and-ci, 2026-12-10, pull request #3; lesson: a green test task is not a test that ran -- the `e2e` step passed with zero tests until QA planted a filter, and the step would have removed the app from any connected phone). Next default target: **Phase 3 (release-and-enforcement)**. Full roadmap in *Retarget* at the bottom.

---

## Goal (current target: Phase 3 -- release-and-enforcement)

> **Goal -- don't stop until Phase 3 (release-and-enforcement) ships v0.1.0:**
>
> 1. **Verify the premise before building.** Read the spec sections 3 (K-11, K-17, K-21, K-22), 2 (C-7), 10 (signing and version inputs), 12.2 to 12.5 (with the 12.5 callout of 2026-12-10), 15 (R-12), the section 17 facts whose "Re-check in" column names Phase 3, `CLAUDE.md`, and the Phase 3 rows of "Carried into later phases" in `docs/progress.md`. Confirm from the primary sources, not from memory or a search summary: `gh secret list --env release` shows the four `YAWTA_*` names and `gh variable list` shows `YAWTA_CERT_SHA256` (names only; never a value -- if any is missing, park under `## Blocked on user`); the GitHub REST documentation for repository rulesets (the JSON shape for a pull request rule, a required status check with "up to date", allowed merge methods, tag rules) and for environment deployment branch and tag policies; how a called workflow (`workflow_call`) inherits permissions and secrets; the Gradle documentation for dependency verification on the pinned Gradle; the Android Gradle plugin documentation for `signingConfigs` and `dependenciesInfo`; `apksigner verify --print-certs` output on the pinned Build Tools; the latest release and commit SHA of every action the release workflow adds. Record the Phase 2 merge commit (`git log --merges --first-parent main`) in the Retarget table. Confirm `mise run check` is green on a clean `main` and `mise run redact` reports clean. Anything wrong: fix the spec with a `> **STATE AS OF YYYY-MM-DD**` callout in the affected section, note it in `docs/progress.md`, and continue.
> 2. **Implement** on branch `phase-3/release-and-enforcement` by dispatching ONE implementer (`general-purpose`, `model: "opus"`, work order from `docs/phases/_templates/implementer.md`, pointers to spec sections 10, 12.2 to 12.5, C-7, K-11, K-21, R-12). Have it push the branch and open ONE draft pull request early. Deliverables, each with an acceptance criterion:
>    - Signing in `app/build.gradle.kts`: the release build signs from `YAWTA_KEYSTORE_FILE`, `YAWTA_KEYSTORE_PASSWORD`, `YAWTA_KEY_ALIAS`, `YAWTA_KEY_PASSWORD`; with none set it stays unsigned so the gate still builds the minified APK; with some but not all set, or with a property that demands a signed build and an empty value, the build FAILS (carried item) -- shown with throwaway values and a throwaway keystore made for the test, never the real key; `dependenciesInfo { includeInApk = false }` (carried item).
>    - Gradle dependency verification: `gradle/verification-metadata.xml` with SHA-256 for every artifact the gate resolves, generated on the pinned Gradle (carried item) -- the gate is green with it and a changed checksum turns it red; `CLAUDE.md` says how to regenerate it on a version bump.
>    - `mise.lock` committed (carried item) and the SDK script's header no longer says a digest "cannot" be compared; the spec section 10 records the decision whether Build Tools are fetched and verified by the script (they sign the release) -- either done, or declined with the reason.
>    - `scripts/changelog-section.sh` (a `#USAGE` script with a mise task): prints the body of one version's section of `CHANGELOG.md`, fails when the section is missing or empty -- shown on a sample.
>    - `.github/workflows/release.yml` as spec 12.3 describes: `guard`, `gate` (calls `ci.yml` through `workflow_call`), `build` in the `release` environment, `publish` with `contents: write`. Carried rules: the job that holds the signing secrets restores NO cache (no `actions/cache`, no mise cache, no Gradle cache), installs the SDK fresh from the pins, runs without the configuration cache and the build cache, is a separate job from the `workflow_call`, never uses `secrets: inherit`, fails when a signing secret is empty, reads the alias from its secret, and compares the certificate SHA-256 with `YAWTA_CERT_SHA256` after normalising both sides; the keystore file is removed in an always-run step; every action pinned to a full commit SHA with a version comment; no secret value ever reaches a log.
>    - The `release` environment accepts only `v*` tags (deployment tag policy through `gh api`, as code in the apply script) BEFORE any workflow that reads a secret is on `main` (carried item) -- `gh api` shows the policy.
>    - Rulesets as code: `.github/rulesets/main.json` and `.github/rulesets/tags.json`, `scripts/rulesets.sh` (a `#USAGE` script with a mise task, idempotent create-or-update by name), repository settings to match (merge commits only, delete branch on merge) -- applied by the lead once the pull request's `check` is green (K-21), and a throwaway pull request with a failing test is shown to be unmergeable, then closed.
>    - `e2e` leftover (Phase 2 fix round): a serial named in `E2E_DEVICE_SERIAL` that `adb` does not list fails the step with a message instead of falling through.
>    - `docs/release.md`: the owner's key steps exactly as the 12.5 callout records them (no vault item name, no value), how to cut a release, how to verify a downloaded APK, what to do when a release fails. MT-001 written in `app/src/test/manual/` in the agent-ops manual-test format.
>    - Version and changelog: `[Unreleased]` becomes `[0.1.0] - <date>` with a new empty `[Unreleased]`; version name and code come from the tag in the release build.
>    - Architecture: element `releases` and its relationships in `docs/architecture/*.c4`, with `mise run arch:gen` output staged in the same commit.
>    - Docs: `CLAUDE.md` (Shipping, Commands, Gotchas), `README.md`, `AGENTS.md`, `TESTING.md` where they change; spec callouts for everything the platform did differently.
>    - Acceptance: `mise run check` green on a clean tree on this Windows machine AND in CI; v0.1.0 published by the pipeline with an APK whose signing certificate matches the variable.
> 3. **Four-lane gate** -- dispatch code-review, simplification, and security lanes in parallel (read-only); commit their three reports (the gate fails on a dirty tree); then dispatch the QA lane (the only lane that runs the gate), with an order to run every fix the other lanes propose that it can run cheaply, and every claim two lanes disagree on. All `general-purpose`, **`model: "fable"`**. Work orders from `docs/phases/_templates/`. Reports to `docs/phases/3/reports/<lane>.md` AND as the agent's final text. The security lane reads `release.yml` as an attacker would: which job can read which secret, what code ran before it, what a pull request from a fork can reach. Commit the QA report, triage, ONE fix commit `fix(release-and-enforcement): apply the review-gate findings` (dispatch a fresh `opus` implementer with the triaged list and QA's report as the authority; it runs the gate, pushes, and waits for the pull request's `check` run), re-run the gate yourself, read the diff of the workflows, the scripts, and the build files, confirm `git status --porcelain` is empty. Stop each agent with `TaskStop` once its report is acted on.
> 4. **Ship** -- update `CHANGELOG.md` and `docs/progress.md` and retarget THIS file to Phase 4 (see *Self-advance*; write the Phase 4 rows of the "Carried into later phases" table into its deliverables) on the phase branch; run `mise run redact -- --range main..phase-3/release-and-enforcement`; push; apply the environment tag policy and the rulesets (`mise run` tasks); mark the pull request ready; wait for its `check` run on that exact commit; merge with `gh pr merge --merge` (body summarises the gate results and any lead overrides); confirm the CI run on `main` is green; push tag `v0.1.0` on the merge commit; confirm the release workflow published the APK and its checksum, download the APK and verify its certificate SHA-256 against `YAWTA_CERT_SHA256` (K-21). A failed release is fixed by a new patch version through a new pull request, never by moving the tag (R-12).
>
> **Done when:** `mise run check` passes locally on a clean tree and in CI on `main`, the rulesets and the environment policy are applied, v0.1.0 is published by the pipeline and its certificate verified, every deliverable above meets its criterion, `docs/progress.md` and `CHANGELOG.md` are updated, **and `GOAL.md` is retargeted to Phase 4.** **Also done when** the `## Blocked on user` section below names one concrete action only the user can take and the lead has committed it and stopped -- a parked attended step is a clean exit, not a failure. **Stop only** for that, for a genuine decision you + an advisor skill cannot confidently make, or for a permission the harness will not grant.
>
> **When blocked on the user:** write the action under `## Blocked on user`, commit, say so once, and stop **without any further tool calls** (no polling the remote, no status re-prints -- the goal hook treats tool use as progress and re-prompts every few seconds). Never poll for a human.

## Blocked on user

Nothing is parked.

### Self-advance (do this as the last Ship step, every run)

Leave `GOAL.md` pointed at the **next** phase so the following `/goal` run is paste-ready:
- Update **"Shipped so far"** and strike the shipped row in the **Retarget table** (mark `SHIPPED`, add the pull request number + one-line lesson). The retarget is committed before the merge, so the merge sha is not known yet: the next run's premise check records it.
- Rewrite the **`## Goal` heading + block** for the next phase: stage 1 verifies that phase's premise (include the section 17 facts whose "Re-check in" column names it); stage 2 names the branch, implementer model (from the Retarget table), work-order template, and concrete deliverables with acceptance criteria; stage 3 is the gate with the reviewer model one tier above; stage 4 is ship + retarget.
- From Phase 3 on, stage 4 ships through a pull request: push the phase branch, open the pull request, wait for the `check` run, merge with `gh pr merge --merge`, then push the release tag and confirm the release workflow published the APK (K-21). The retarget is committed on the phase branch before the merge, because `main` takes no direct push.
- Append anything you learned to **Lessons** (process traps only -- feature notes go in `docs/progress.md` and spec callouts).
- **Advance only within the approved roadmap.** If the next row in *Approved roadmap* exists, rewrite the `## Goal` block for it. If it does not, the roadmap is exhausted: write the maintenance/park block below instead of inventing a phase.
- Any follow-on work the lanes surfaced this run goes under *Proposed (needs user approval)*, not into the approved roadmap. It runs only after the user approves it (which moves it up into *Approved roadmap*).
- **Next approved phase after Phase 3: Phase 4 (plan-view).** Not attended.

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
- **(Phase 1) A lane's proposed fix is a hypothesis until it is run.** The code-review lane said a Lint check was off by default and should be un-named; QA ran it and the change turned the gate red. Give QA the other lanes' reports and order it to run every disputed claim and every cheap proposed fix before triage.
- **(Phase 1) Commit the read-only lanes' reports before QA starts.** The gate fails on a dirty tree, so untracked report files make every QA gate run red. QA writes its own report after its evidence run; the lead commits it before the fix round.
- **(Phase 1) CI does not run on a plain branch push.** The triggers are `pull_request`, `push` to `main`, and `workflow_call`. Open one draft pull request for the phase branch early; pushing `main` with the merge commit then marks it merged.
- **(Phase 1) A version pin chosen to dodge a warning needs a security look.** The implementer stepped Gradle back two minor versions for a deprecation and landed inside ten published advisories. When a premise check or an implementer picks anything but the newest stable release, read that project's security advisories for the chosen version first.
- **(Phase 1) Do not pipe the gate.** `mise run check | tail` never returns from Git Bash: the Gradle daemon keeps the pipe open. Redirect to a file under `build/` and read the file; say so in every work order that runs the gate.
- **(Phase 1) A red run can poison the next green one.** Gradle stores a configuration cache entry even when configuration-time deprecations fail the build, and the build cache can restore a Lint analysis made with other versions. The gate now guards both; outside the gate, distrust a green that directly follows a red or a version edit (`CLAUDE.md` Gotchas).
- **(Phase 1) The fix round is real implementation work.** Its commit was larger than several lanes' findings suggested (a manifest transform, a conditional plugin, a cache guard) and found three problems no lane had. Re-run the gate yourself afterwards and read the diff of the gate script and the build files before merging.
- **(Phase 1) A subagent's final text reaches the lead as a hand-back.** The work orders' `SendMessage` to `team-lead` is not needed in this harness; the report file is the durable copy.
- **(Phase 2) A green task is not a test that ran.** A test task succeeds with zero tests when a filter or an empty source set removes them. Any step that claims "tests passed" must read the result counts, and QA should plant "no test at all" next to "a failing test".
- **(Phase 2) "It does not exist" needs every index.** The premise check read one of several system image indexes and recorded that an image did not exist; it did. A claim of absence is INFERRED until every place the thing could be listed was read.
- **(Phase 2) Ask what a test tool does to the machine it runs on.** The connected-device test task removes the app, data included, from every device it ran on. Two read-only lanes predicted it and QA showed it on an emulator; the gate now takes only emulators without the app unless a serial is named. For every new tool the gate starts, have the security lane ask what it installs, deletes, or leaves running.
- **(Phase 2) Give the fix round QA's report as the authority.** Two of the lanes' fixes worked only with QA's corrections (pass the chosen serial to Gradle; tolerate a non-zero `pm path`). The fix implementer started from QA's tested versions and still re-verified them.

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
| ~~**0 template-cut**~~ | `phase-0/template-cut` | lead inline | low | SHIPPED 2026-12-09, merge `24d0baa`. Template cut, decisions settled, spec locked, repository moved to the organization. |
| ~~**1 skeleton-and-gate**~~ | `phase-1/skeleton-and-gate` | opus -> fable | high | SHIPPED 2026-12-09, pull request #2, merge `da444c3`. Toolchain, Gradle skeleton, seven gate steps, CI. Lesson: run a lane's proposed fix before applying it; check security advisories for any pin below the newest release. |
| ~~**2 e2e-and-ci**~~ | `phase-2/e2e-and-ci` | opus -> fable | med | SHIPPED 2026-12-10, pull request #3, merge `222f168`. Instrumented test, `e2e` step on a Gradle managed device, KVM in CI. Lesson: a step that reports tests must check that one ran; ask what each new tool does to the machine it runs on. |
| **3 release-and-enforcement** | `phase-3/release-and-enforcement` | opus -> fable | med | The signing key and its secrets exist since 2026-12-10 (spec 12.5 callout), so this phase parks only if `gh secret list --env release` no longer shows the four names. Rulesets applied; first pull-request ship; v0.1.0. Carries items from the Phase 1 and Phase 2 gates and from the key setup (`docs/progress.md`, "Carried into later phases"). |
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
