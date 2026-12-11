# Phase 2 (e2e-and-ci) -- code-review lane

Verdict: **APPROVE** (0 blocking, 6 advisory). Findings 1, 3, and 4 are small, cheap for QA to run, and worth taking in the fix commit; finding 1 becomes BLOCKING if QA's run of it comes back green. Finding 2 is a decision for the lead or the owner.

Subject: `phase-2/e2e-and-ci` at `bf83f62`, `git diff main...phase-2/e2e-and-ci`, 16 files, pull request 3. Read-only review: this lane ran no gate, Gradle, emulator, build, or test, and no `gh` command. Paths are relative to the repository root.

## What was checked, and how

By reading the code and the files already on disk (not taken from the implementer report):

- `scripts/check.sh`: eight steps in the spec order (`:247`), `e2e` between `build` and `arch`, `#USAGE` help names it (`:2`). Every path through `run_e2e` (`:200-227`) was traced under `set -euo pipefail`; see "The lead's questions" below.
- `scripts/android-sdk.sh`: the two new packages are in the same list as the others (`:59-60`), so the license flag, the "decide from local files only" pass, and the post-install version check cover them unchanged. `run_e2e` starts the script through `bash` without the flag (`check.sh:211`), so the gate can never install anything.
- `app/build.gradle.kts`: `testInstrumentationRunner`, `animationsDisabled = true`, one managed device `api37`; no orchestrator, no `testInstrumentationRunnerArguments`, no retry setting anywhere in the tracked build files (`git grep`). The Kover exclusion list is the same three entries as on `main`.
- The test APK: the packaged manifest on disk (`app/build/intermediates/packaged_manifests/debugAndroidTest/.../AndroidManifest.xml`) holds exactly what the spec section 7 callout lists: package `com.infiniteroomlabs.yawta.test`, `INTERNET`, `REORDER_TASKS`, three `<queries>` packages, the optional XR library, three exported androidx.test activities with a `LAUNCHER` category and no `MAIN` action. The callout is accurate.
- The result file on disk (`app/build/outputs/androidTest-results/managedDevice/debug/api37/TEST-api37.xml`) shows one test, `ColdStartTest.happy_a_cold_start_shows_the_launcher_label`, 0 failures, 0 skipped.
- `.github/workflows/ci.yml`: one job named `check`, `permissions: contents: read`, no secrets, no new action (the four existing SHAs are unchanged; the KVM step is a `run`), `mise` pinned by `version:`, `timeout-minutes: 30`, the two instrumented report paths match where the plugin wrote them on disk. Departing from the emulator runner action is recorded in a spec 12.1 callout with reasons, as the goal allows.
- `.gitignore`: `git check-ignore` confirms `.android-user/avd/gradle-managed` and `.android-sdk` are ignored by the existing entries.
- Architecture: `docs/architecture/` is untouched and still true. The phase adds a test APK, an emulator, and a gate step; none is a component, datastore, or relationship of the system. `yawta.ui` and `user -> yawta.ui` still match the code.
- Docs against code: `TESTING.md:3` matches Appendix A; `CLAUDE.md`, `README.md`, `AGENTS.md`, and `mise.toml` name the eight steps in the order `check.sh` runs them and say what `e2e` needs; the spec callouts in sections 10, 11, 12.1, R-15, and X-7 describe the step, the device DSL, the cache keys, and the workflow as they are in the diff. No non-ASCII text was added.

Not verified by this lane (claims in the implementer report that need a network or a run): that the new pins are the newest stable releases; the four CI runs and their timings; the plants; the Windows Hypervisor Platform and KVM observations. One of these is worth a minute of QA time: the implementer read the test logcat only for the first CI run, and the two cache-hit runs report `e2e` in 31 seconds. Confirm from the log or the `test-reports` artifact of the newest run that a test executed there (`tests="1"`), not only that the step was green.

## The lead's questions

- **Can `e2e` skip?** No path returns 0 without a Gradle test task having succeeded. `ANDROID_HOME` unset returns 1 (`:203-206`). The SDK script failing, `adb` failing (through `pipefail` on `:213`), and either Gradle call failing all reach `errexit`, because `run_step` is never called inside a condition. No device plus a failed `-accel-check` returns 1 with the message (`:219-224`). The line that prints the acceleration text (`:225`) cannot fail the step or hide a failure.
- **Can it pass without running a test?** `--rerun` on both tasks closes the up-to-date path. What is left is a run in which the task succeeds with zero tests: finding 1.
- **Unauthorized or offline device.** `awk '$2 == "device"'` (`:213`) keeps only devices in the `device` state, so an `unauthorized` or `offline` entry counts as no device and the step goes on to the managed device; a test still runs. With one usable and one unusable device listed, the connected task runs on the usable one. A device that drops out between the listing and the Gradle call fails the task ("no connected devices"); it does not skip. From memory of the plugin, not run: a listed device below API 26 is reported as incompatible and the task fails when no compatible device is left.
- **The System UI dialog: precondition or hidden retry?** A precondition. It runs once, before the app is started, never re-runs an action or an assertion, and nothing after the launch dismisses a dialog, so an app that stops responding still fails the test. R-3 holds. Two tightenings in finding 5.
- **`banned` additions.** The three annotations and the block form of `active: false` are caught in every annotation form the Phase 1 rule already knew. Forms that slip through: findings 3 and 4.
- **Architecture and docs.** Both hold; small items in finding 6.

## Findings

### 1. ADVISORY (BLOCKING if QA sees green) -- `e2e` trusts the Gradle exit status and never checks that a test ran

`scripts/check.sh:216` and `:226`. The step is green whenever the test task succeeds. Two ways that can happen with no test executed:

- The instrumented source set has no test class left (the one test is deleted, moved, or loses its `@Test`). As far as this lane remembers the plugin source, the device test task then returns early with "No tests found, nothing to do." at info level, which the gate's console never shows. Not run by this lane.
- A runner filter removes every test. `testInstrumentationRunnerArguments` in a build script (`notClass`, `notAnnotation`, `size`, `tests_regex`) or `android.testInstrumentationRunnerArguments.<name>=...` in a `gradle.properties` does that, and the second can sit in the Gradle user home, outside the repository. `banned` looks for neither, and `*.properties` is not in `banned_files` (`:55-56`). This is the same class as the Phase 1 point that a user-home `gradle.properties` must not be able to relax the warning mode.

K-18 says the step never skips; a green step with zero tests is a skip that reports success.

Fix: before each Gradle call delete `app/build/outputs/androidTest-results`, and after it require at least one result file whose root element has `tests` of 1 or more and `skipped="0"` (the file on disk has `<testsuites tests="1" failures="0" errors="0" skipped="0" ...>`); otherwise print "e2e: no instrumented test ran" and return 1. Optionally add `testInstrumentationRunnerArguments` to rule 1 of `banned` and `*.properties` to `banned_files`.

QA can run this cheaply (one `e2e` run each, read the step's own output, the dirty-tree line at the end is expected): (a) add `testInstrumentationRunnerArguments["notClass"] = "com.infiniteroomlabs.yawta.ui.ColdStartTest"` to `defaultConfig`; (b) move `ColdStartTest.kt` out of the tree. If either ends in `BUILD SUCCESSFUL`, the finding is confirmed and the fix belongs in the fix commit.

### 2. ADVISORY -- the connected-device branch runs on any phone that happens to be plugged in

`scripts/check.sh:213-218`, `CLAUDE.md:114`. Any device in the `device` state takes the gate to `connectedDebugAndroidTest`. The debug build has the same application id as the release (`app/build.gradle.kts:60`, no suffix), and the connected test task installs the debug APK and, by default, uninstalls the app and the test APK when the run ends (plugin behaviour from memory; not run). Consequences once the app holds data (Phase 6) or a signed release exists (Phase 3):

- a debug build on the phone with the owner's real plan and history is replaced and then removed, data included, by a routine `mise run check`;
- a release build on the phone makes the install fail on the signature mismatch, so the gate is red for a reason unrelated to the tree;
- a locked or busy phone fails the test. The gate's result then depends on what is attached to the machine, which is the opposite of what R-3 asks for.

The goal's deliverable asked for exactly this branch, so the implementation is as ordered; the hazard is in the design. Options for the lead or the owner: (a) the managed device is always the gate's device and a connected one is opt-in (an environment variable naming the serial); (b) take only emulators automatically (`$1 ~ /^emulator-/` in the `awk` on `:213`) and require the opt-in for hardware; (c) keep it and add a `CLAUDE.md` gotcha and a `README.md` line that say "unplug the phone or the gate installs over and removes the app". QA can confirm the uninstall on a hand-started emulator (install the debug APK, run `mise run check -- e2e`, then `adb shell pm list packages`); that needs an emulator started by hand, so it is not as cheap as the others.

### 3. ADVISORY -- `banned` rule 4 misses valid YAML spellings of `active: false`

`scripts/check.sh:130`. The pattern needs `active:` unbroken and a space, `#`, or end of line after the value. Read against the pattern, these switch a detekt rule off with no link and are not reported:

- `MagicNumber: {active: false}` and `MagicNumber: { active: false, ignoreNumbers: [] }` (flow style: `}` or `,` follows the value)
- `active : false` (a space before the colon)
- `"active": false` and `'active': false` (a quoted key)

Fix (not run by this lane): `^[^#]*active["'\'']?[[:space:]]*:[[:space:]]*["'\'']?(false|no|off)["'\'']?([[:space:],}]|#|$)`. QA can run it in seconds: plant the four lines above plus the existing controls and run `mise run check -- banned`.

Two limits to record rather than fix, unless the lead wants them: the rule reads only `config/detekt/` while the config path is an argument in `build.gradle.kts:65-66`, so a second config file elsewhere is not read (applying the rule to every `*.yml` in `banned_files` closes it; `config/detekt/detekt.yml` is the only one today); and a rule can be neutralised without `active` at all (`excludes: ['**']` on a rule, a `weights` entry of 0, a raised `maxIssues`, `warningsAsErrors: false`). Those stay a review matter; the comment at `config/detekt/detekt.yml:1-3` is the statement a reviewer checks.

### 4. ADVISORY -- `banned` rule 1: ways to skip a device test that the new names do not cover

`scripts/check.sh:82`. The three new names are matched in bare, qualified, use-site, and bracket form. Not matched:

- An import alias or a type alias: `import androidx.test.filters.SdkSuppress as OnlyOn` followed by `@OnlyOn(minSdkVersion = 99)`. Neither line contains `@` plus a listed name. This gap predates the phase and holds for `Ignore` and `Suppress` too. Fix: also report `import .*\.(Ignore|Disabled|Suppress|SdkSuppress|RequiresDevice|FlakyTest)[[:space:]]+as[[:space:]]` and a `typealias` line that names one of them.
- `throw AssumptionViolatedException(...)`: the direct form of an `assume*` call. Add the class name to the pattern.
- Other filters in `androidx.test.filters`: as far as this lane recalls, the package also has `RequiresDisplay` and `CustomFilter` (which lets a project define its own skipping annotation). Check the names against runner 1.7.0 before adding them.
- Runner arguments: see finding 1.

QA can run each plant in seconds with `mise run check -- banned`.

### 5. ADVISORY -- the dialog precondition: two tightenings

`app/src/androidTest/kotlin/com/infiniteroomlabs/yawta/ui/ColdStartTest.kt:66-72`.

- `:68-69`: when the title element is not found, `orEmpty()` gives an empty string, the `LABEL !in title` check passes, and the test presses Wait on a dialog it could not identify. Before the launch an "isn't responding" dialog about the app is unlikely, but the guard is meant to be exact. Fix: `check(title.isNotEmpty() && LABEL !in title)`, with a message that prints the title. QA can run it with the existing `e2e` step; it only changes behaviour when the dialog is present, which the implementer's `kill -STOP` method reproduces (not cheap).
- The lookup at `:67` is a single look with no wait. If the dialog appears after it (a device still settling), the test fails with "the app did not come to the foreground". That is a red, not a false green, so the direction is safe; it is the flake to recognise if it ever shows up in CI. No change proposed.
- The helper is private to one class, and `CLAUDE.md:115` tells every later end-to-end test to "do the same". When the second device test arrives (Phase 4), move it into one shared JUnit rule under `androidTest` so the precondition cannot be forgotten or copied with variations.
- `:62`: the KDoc cites spec section 12.1 for the snapshot dialog; the description is in the section 10 callout (12.1 only notes that the CI snapshot did not have it). Cite section 10.

### 6. ADVISORY -- small items

- `CHANGELOG.md:35` and `:39` are both under `[Unreleased]`: one says the CI timeout "drops from 45 to 30 minutes", the other still says the job "times out after 45 minutes". Reword `:39` (drop the number or say 30) so the first release notes do not state both.
- `docs/progress.md:7`, `:11`, and the ledger row for Phase 2 still describe seven steps, an open `<gate-steps>` placeholder, and "not started". That is the lead's ship step; listed so it is not missed.
- `docs/phases/2/reports/implementer.md:38` says `GOAL.md` and `docs/progress.md` were not touched; the branch diff changes both, in the premise commit `1a8fce4`. The changes are correct (the Phase 1 merge commit, one discovery line); only the sentence is loose.
- `scripts/check.sh:213`: when `adb` itself fails, the step stops through `errexit` with only `adb`'s own text. A line such as "e2e: the repository's adb could not list devices" would match the other failure messages. QA can run it by pointing `ANDROID_HOME` at an empty directory, though the SDK script will fail first, so this is cosmetic.

## Hot spots with no finding

- `scripts/android-sdk.sh`: idempotent for the new packages, same flag, same checks; the header and the spec section 10 callout say plainly that no digest can be compared for SDK packages and why.
- `--rerun` (`check.sh:216`, `:226`): applies to the named task only, and the comment and the spec say why it is there.
- The instrumented test: holds the literal `yawta` (K-14) instead of reading the resource, asserts the launcher entry's label, the foreground window, the on-screen text through UiAutomator, and the Compose node; waits are bounded conditions, not sleeps; no time, random, or retry. Changing the label fails the first assertion. Tagged `happy_`; KDoc on the class, the rule, and the test.
- CI: the managed device cache has no restore key and its key covers the SDK pins, the device definition, and the plugin version, so an AVD from other pins is never reused; uploads stay under `!cancelled()`.
- Spec: the wrong premise note ("no `aosp_atd` image for API 37") is corrected by a dated callout instead of being rewritten, and X-7 moves to CONFIRMED with the run that showed it.
