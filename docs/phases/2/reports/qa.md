# Phase 2 (e2e-and-ci) -- QA lane report

Verdict: **NEEDS WORK** (1 blocking, 9 advisory).

Subject: `phase-2/e2e-and-ci` at `78e7bb7` (8 commits ahead of `main`), pull request 3, on the Windows development machine, 2026-12-10. Everything below was run, not read, unless it says "by reading". Paths are relative to the repository root; `<repo>` stands for the absolute checkout path. Raw logs are in `build/qa/` and `build/qa/p2/` (gitignored, local only); the file name is given with each result.

The gate is green, eight steps, three times, on a clean tree, and the device test really runs each time. The verdict is NEEDS WORK for one reason: the `e2e` step reports success when no test ran (finding 1), which is the skip K-18 forbids. The code-review lane said its finding 1 becomes blocking if QA sees green; QA saw green three ways. The fix is about ten lines and QA ran it. Every other lane fix that QA could run worked, two of them only with corrections given below.

## 1. The gate on the current tree

`mise run check > build/qa/gate-full.log 2>&1` at `78e7bb7`. `git status --porcelain` was empty before and after every run.

| Run | Exit | Wall time | Instrumented result file (`app/build/outputs/androidTest-results/managedDevice/debug/api37/TEST-api37.xml`) | Log |
|---|---|---|---|---|
| 1 | 0 | 148 s | `tests="1" failures="0" errors="0" skipped="0"`, timestamp `01:44:01Z`, test time 8.658 s | `build/qa/gate-full.log` |
| 2, directly after | 0 | 118 s | rewritten: `tests="1"`, timestamp `01:46:12Z`, test time 8.682 s | `build/qa/p2/gate-full-2.log` |
| 3, after every plant was removed | 0 | 149 s | rewritten: `tests="1"`, timestamp `02:13:28Z`, test time 10.507 s | `build/qa/p2/gate-full-final.log` |

The second run is not an up-to-date skip: its log shows `> Task :app:api37Setup`, `> Task :app:api37DebugAndroidTest`, `Running tests on devices: api37`, `75 actionable tasks: 3 executed, 72 up-to-date`, and the result file has a new timestamp. Tail of run 3 (colour codes removed, `UP-TO-DATE` lines dropped):

```text
== fmt ==      BUILD SUCCESSFUL in 7s
== lint ==     BUILD SUCCESSFUL in 6s
== banned ==   banned: clean
== test ==     BUILD SUCCESSFUL in 3s
== cover ==
No sources                               (domain: nothing to measure yet; floors 95 line / 90 branch pass vacuously)
application line coverage: 90%           (whole app, floor 85)
BUILD SUCCESSFUL in 26s
== build ==    BUILD SUCCESSFUL in 3s   (93 actionable tasks)
== e2e ==
android-sdk: everything is at the pinned versions in <repo>/.android-sdk
e2e: adb lists no device; Gradle starts the managed device api37 (WHPX(10.0.19045) is installed and usable.)
> Task :app:api37DebugAndroidTest
Running tests on devices: api37
BUILD SUCCESSFUL in 1m 15s
75 actionable tasks: 3 executed, 72 up-to-date
== arch ==     Valid (3 files); All 3 file(s) are formatted; codegen done in 1s
check.sh: all OK
```

The `e2e` step alone took about 60 to 95 seconds in ten further managed device runs.

## 2. Deliverables (GOAL.md stage 2)

| # | Deliverable | Result | Evidence |
|---|---|---|---|
| 1 | `scripts/android-sdk.sh` | met | `mise run sdk` -> `android-sdk: everything is at the pinned versions in <repo>/.android-sdk`, exit 0 (`H-sdk-noop.log`); the same line opens every `e2e` step. Linux, from nothing: CI run 48684783663 log, `Cache not found`, then `android-sdk: installing platforms/android-37.2@2 build-tools/37.0.0@37.0.0 platform-tools@37.0.3 emulator@37.3.10 system-images/android-37.0/default/x86_64@6`, then `android-sdk: installed ...` 31 seconds later. The digest statement is in the spec section 10 callout (security finding 3 disputes its wording; not a QA matter) |
| 2 | One instrumented test | met | `ColdStartTest.happy_a_cold_start_shows_the_launcher_label`, tagged `happy_`, ran on the managed device (table above), on a hand-started emulator through `connectedDebugAndroidTest`, and on the Linux runner. Label plant `yawta` -> `yawtb`: red on both branches, `org.junit.ComparisonFailure: expected:<yawt[a]> but was:<yawt[b]>` (section 6). By reading: `createEmptyComposeRule` plus UiAutomator, `animationsDisabled = true`, bounded waits, no sleep; `git grep` for retry, orchestrator, and runner arguments in the build files finds nothing |
| 3 | Gate step `e2e` | **not met** on "it never skips" | Position, single-step form, both branches, `--warning-mode=fail` on both Gradle calls, and the red on a failing test are all met. The no-device failure is real: CI run 48684783663, temporary step "e2e without KVM fails", printed `ProbeKVM: This user doesn't have permissions to use KVM (/dev/kvm).` and the two `e2e:` lines. But the step is green with zero tests executed: finding 1 |
| 4 | `banned` additions | met for the forms the deliverable names | `@SdkSuppress`, `@RequiresDevice`, `@FlakyTest` (qualified forms), block-form `active: false`, `active: 'no'`, and an untagged test in `androidTest` all reported; the same forms with an issue link on the line are not (`A1-banned-before.log`). Forms that slip through: findings 3 and 4 |
| 5 | Manifest check | met | `app/build/reports/manifest-permissions/debug.txt` and `release.txt` after the gate: the androidx.core signature permission requested and declared, `MainActivity` exported, nothing else. `aapt2 dump badging` on the test APK: package `com.infiniteroomlabs.yawta.test`, `INTERNET`, `REORDER_TASKS`, optional `com.android.extensions.xr`, as the spec section 7 callout says. The release APK holds only the signature permission |
| 6 | CI | met for the pushed head | One job `check`; KVM rule, two Android caches, mise `2026.12.6`, `timeout-minutes: 30`, `permissions: contents: read` (by reading `.github/workflows/ci.yml`). Two consecutive green runs of one commit: `gh api .../runs/48687766097/attempts/1` and `/2` -> `ae11473 success` twice. A test executed on the cache-hit runs: see section 8. The pushed head is `bf83f62`, not `78e7bb7` (finding 10) |
| 7 | Docs | met | No `<gate-steps>` left in `TESTING.md`, `CLAUDE.md`, `README.md`, `AGENTS.md`; each names the eight steps and what `e2e` needs; `git check-ignore -v` matches `.android-user/avd/gradle-managed` and `.android-sdk`; spec section 11 callout on coverage is there; `git diff main..HEAD -- app/build.gradle.kts` touches no Kover exclusion. One contradiction in `CHANGELOG.md` (finding 9) |
| 8 | Architecture | met | `git diff --stat main..HEAD -- docs/architecture` is empty; the `arch` step is green |
| 9 | Acceptance | met locally; CI green on `bf83f62` | Section 1; run 48690033087 |

## 3. Fidelity to the oracle (hand-derived expectation vs observed)

| Source | Expected | Observed | Command |
|---|---|---|---|
| K-14 | the launcher label is the literal `yawta`, and changing it fails a device test | `application-label:'yawta'`; plant -> `ComparisonFailure` on the package-manager assertion | `aapt2 dump badging app-debug.apk`; `mise run check -- e2e` with the plant |
| K-18 | `e2e` never skips: no path ends green without a test having run | green with `tests="0"`, and green with no result file at all | finding 1 |
| K-18 | no device and no virtualization fails with a message | fails, message names KVM and the Windows Hypervisor Platform | CI run 48684783663 log |
| Spec 10 | a second gate run on an unchanged tree still runs the device test | new result file each run | section 1 |
| Spec 10 | the SDK script is a no-op when everything is installed, and the gate never installs | `everything is at the pinned versions`, exit 0 | `mise run sdk`; every `e2e` log |
| Spec 7 | the test APK's additions stay in the test package and the app's manifests are unchanged | as listed in deliverable 5 | `aapt2`, the two manifest reports |
| R-3 | nothing retries | no retry or orchestrator setting; a failing run fails once and stops | `git grep`; `E1-e2e-label-plant.log` |
| Spec 11 | test names carry a taxonomy tag in `androidTest` too | untagged plant reported | `A1-banned-before.log` |

## 4. Seams

The instrumented test runs in the installed app's process on a real Android 17 (API 37) system image, starts the launcher intent, and reads the screen through UiAutomator and the Compose tree. Nothing is mocked. On the development machine the "System UI isn't responding" precondition is not a rare path: the local boot snapshot holds the dialog, so every managed device run here presses Wait (test logcat: `Clicking on (540, 1059)`, window title `System UI isn't responding`). The Linux runner's snapshot does not hold it (logcat of run 48690033087: `Node not found with selector ... aerr_wait`). So the precondition is exercised on every local run and on no CI run.

## 5. Test quality

One device test, tagged `happy_`; result files show `skipped="0"`. No skipped, ignored, or assumption-gated test, no retry, no sleep (by reading). The Kover exclusion list is unchanged. Weakness: the gate's console shows no reason when a device test fails (finding 6).

## 6. The gate still bites (every plant removed afterwards)

| Step | Plant | Observed | Log |
|---|---|---|---|
| `e2e`, managed device | label `yawta` -> `yawtb` in `app/src/main/res/values/strings.xml` | `> Task :app:api37DebugAndroidTest FAILED`, `There were failing tests`, `BUILD FAILED in 59s`; result file `tests="1" failures="1"`, `expected:<yawt[a]> but was:<yawt[b]>` | `E2-e2e-label-plant-managed.log` |
| `e2e`, connected device | the same, on a hand-started emulator | `> Task :app:connectedDebugAndroidTest FAILED`, `BUILD FAILED in 14s`, same failure text in the result file | `E1-e2e-label-plant.log` |
| `banned` | `@androidx.test.filters.SdkSuppress(minSdkVersion = 37)`, `@androidx.test.filters.RequiresDevice`, `@androidx.test.filters.FlakyTest(detail = "plant")`, an untagged test, `active: false`, `active: 'no'` | all six reported under the three headlines, exit 1; the linked controls not reported | `A1-banned-before.log` |
| `e2e` after a red run | restore the tree, run again at once | `Calculating task graph as no cached configuration is available`, then green: the configuration cache guard works for this step | `G3-red-then.log`, `G4-after-red.log` |

The implementer's plants claim is confirmed for the label case (both branches) and for the `banned` cases, with one correction: the comparison text is in the result file and the HTML report, not in the gate's output (finding 6).

## 7. Outside the spec, or missing

- Permissions in the app's merged manifests outside spec section 7: none.
- A connected-device run removes the app from the device afterwards, including an app that was installed before the run. No document says so (finding 2).
- Nothing promised for stage 2 is missing except what finding 1 describes.

## 8. CI: did a test execute on the cache-hit runs?

Yes. Run 48690033087 (`bf83f62`, the newest), log: `Cache hit for: android-sdk-Linux-...`, `Cache hit for: managed-device-Linux-...`, `e2e: adb lists no device; Gradle starts the managed device api37 (KVM (version 12) is installed and usable.)`, `> Task :app:api37DebugAndroidTest`, `Running tests on devices: api37`, `BUILD SUCCESSFUL in 27s`, `check.sh: all OK`. Its `test-reports` artifact (downloaded to `build/qa/p2/ci/`) holds `outputs/androidTest-results/managedDevice/debug/api37/TEST-api37.xml`:

```text
<testsuites tests="1" failures="0" errors="0" skipped="0" ... timestamp="2026-12-11T01:31:13">
  <testcase name="happy_a_cold_start_shows_the_launcher_label" classname="com.infiniteroomlabs.yawta.ui.ColdStartTest" time="3.272" />
```

The artifact also holds `reports/androidTests/` and the test's logcat, so both new upload paths work. Run 48687766097 attempt 2 (`ae11473`, both caches hit) shows the same lines in its log; its artifact was not downloaded.

## Findings

### 1. BLOCKING -- `e2e` is green when no instrumented test ran

- Where: `scripts/check.sh:216` and `:226` (the step trusts the Gradle exit status).
- Expected (K-18, GOAL deliverable): the step never skips.
- Observed, plant (a), `testInstrumentationRunnerArguments["notClass"] = "com.infiniteroomlabs.yawta.ui.ColdStartTest"` in `defaultConfig` (`C1-e2e-notClass.log`): the emulator boots, then

  ```text
  > Task :app:api37DebugAndroidTest
  Running tests on devices: api37
  > Task :app:mergeDebugAndroidTestTestResultProtos
  Test execution completed. See the report at: file:///<repo>/app/build/reports/androidTests/managedDevice/debug/allDevices/index.html
  BUILD SUCCESSFUL in 1m 22s
  75 actionable tasks: 5 executed, 4 from cache, 66 up-to-date
  ```

  and the result file is `<testsuites tests="0" failures="0" errors="0" skipped="0" ... />`. The step printed nothing else; the only failure was the dirty-tree banner.
- Observed, plant (b), `ColdStartTest.kt` moved out of the tree (`C2-e2e-no-test-file.log`): no emulator is started at all. `> Task :app:api37DebugAndroidTest` prints nothing, no `Running tests on devices` line, `BUILD SUCCESSFUL in 9s`, and no `TEST-*.xml` is written. Again only the dirty-tree banner failed.
- Observed, third way: `android.testInstrumentationRunnerArguments.notClass=...` as a line in `gradle.properties` has the same effect (`tests="0"`, `BUILD SUCCESSFUL in 55s`; `C4-e2e-property-with-fix.log`). QA planted it in the project file; the same property in a `gradle.properties` of the Gradle user home is outside the tree and outside the dirty-tree check. Not run in the user home.
- Observed, fourth way: an import alias of `@SdkSuppress` on the test (finding 4) passes `banned` and ends in `BUILD SUCCESSFUL in 22s` with `tests="0"`.
- Code-review finding 1: **CONFIRMED**. The proposed fix **works**, with one correction. QA applied it and ran it:

  ```bash
  e2e_results=app/build/outputs/androidTest-results

  e2e_ran_a_test() {
    local ran
    ran=$(grep -rlE --include='TEST-*.xml' '<testsuites [^>]*tests="[1-9][0-9]*"[^>]*skipped="0"' "$e2e_results" 2>/dev/null || true)
    if [ -z "$ran" ]; then
      echo "e2e: no instrumented test ran (no result file under $e2e_results reports a test); this step fails rather than skips (spec K-18)."
      return 1
    fi
  }
  ```

  with `rm -rf "$e2e_results"` before each of the two Gradle calls and `e2e_ran_a_test` after each. With the property plant: `BUILD SUCCESSFUL in 55s`, then `e2e: no instrumented test ran ...`, exit 1. Without a plant: green, `tests="1"` (`C5-e2e-fix-only.log`), on the connected branch too (`D4-select-absent.log`).
- The correction: the connected task names its result file after the device, with spaces and parentheses (`connected/debug/TEST-dev37_default_x86_64_Pixel_2(AVD) - 17.xml`). A line QA added to print the counts split that name and printed two `grep: ... No such file or directory` errors. Keep the check to the one `grep -rl` above and never expand the file list unquoted.
- Optional and not run: adding `testInstrumentationRunnerArguments` to `banned` rule 1 and `*.properties` to `banned_files`. With the check above a filter can no longer produce a green step, so this only improves the message.

### 2. ADVISORY (deadline: before Phase 4, and before a release is installed on a real phone) -- a connected-device run removes the app from the device

- Where: `scripts/check.sh:213-218`; `app/build.gradle.kts:60` (one application id for debug and release).
- Expected by the two lanes: the connected task uninstalls afterwards. Neither had run it.
- Observed on an emulator started by hand from the repository's SDK with the managed device's AVD (`-read-only`, port 5584), never a physical device (`D1-e2e-connected.log`):

  ```text
  before install: []
  after install:  [package:com.infiniteroomlabs.yawta]      (adb install app-debug.apk -> Success)
  mise run check -- e2e -> e2e: on the device(s) adb lists: emulator-5584 ... BUILD SUCCESSFUL in 41s, check.sh: e2e OK
  after e2e:      []                                         (adb shell pm list packages com.infiniteroomlabs.yawta)
  ```

  The app that was on the device before the run is gone after it, and so is the test package. A red run removes it too (after the label plant: `[]`). Smaller: the three animation scales were unset before the run and are `1.0` afterwards.
- Code-review finding 2 and security finding 1: **CONFIRMED** for the uninstall. Not run: a device holding a build signed with another key (no such build exists yet), and any physical device.
- The proposed emulator-only selection: `adb -s emulator-5584 shell getprop ro.kernel.qemu` prints `1` on this image (`ro.boot.qemu` is `1` and `ro.build.characteristics` is `emulator` as well), so the test **works here**. The fix as the security lane wrote it needs three corrections, all run:
  - Choosing serials in the script does not restrict Gradle: `connectedDebugAndroidTest` takes every connected device. The script has to pass the chosen serials on. The Android Gradle plugin 9.5.3 honours `ANDROID_SERIAL`: with `ANDROID_SERIAL=emulator-9999` the task failed with `com.android.builder.testing.api.DeviceException: Connected device with serial 'emulator-9999' not found!`, and with `ANDROID_SERIAL=emulator-5584` it ran (`D2-serial-bogus.log`, `D3-serial-emulator.log`).
  - `adb shell pm path com.infiniteroomlabs.yawta` exits 1 when the app is absent. Under `set -o pipefail` that needs `|| true` inside the command substitution, or the step stops there with no message.
  - A skipped device must fall through to the managed device, and the "adb lists no device" wording of `check.sh:225` is then no longer true.
- What QA ran (`build/qa/p2/fix2-selection-and-ran-a-test.patch`, local only): for each listed serial, use it when an explicit variable names it; else skip it with a message when `ro.kernel.qemu` is not `1`; else skip it with a message when `pm path` prints a path; else use it; then `ANDROID_SERIAL="$serials" gradle :app:connectedDebugAndroidTest --rerun`. Results: app absent -> ran on the emulator, green (`D4`); app present -> `e2e: not using emulator-5584: the app is installed there...`, the managed device ran the test, and the app was still installed afterwards (`D6`); app present and the serial named explicitly -> ran on the emulator and the app was removed (`D5`). Not run: the not-an-emulator branch (needs hardware), and a list of two serials.
- QA's view: the fix is small and now tested; taking it in this phase's fix commit removes a deadline nobody has to remember. If the lead defers it, it needs a row in "Carried into later phases".

### 3. ADVISORY -- `banned` rule 4 misses four YAML spellings of `active: false`

- Where: `scripts/check.sh:130`.
- Plant: twelve lines appended to `config/detekt/detekt.yml`. Before (`A1-banned-before.log`), reported: `active: false` and `active: 'no' # plant`. Not reported: `MagicNumber: {active: false}`, `WildcardImport: { active: false, excludeImports: [] }`, `active : false`, `"active": false`, `'active': false`.
- After replacing the pattern with the code-review lane's (`A2-banned-after.log`): all seven reported; the two lines with an issue link and the two `active: true` lines not reported; the unplanted tree is still `banned: clean` (`A3-banned-after-clean.log`).
- Code-review finding 3: **CONFIRMED**. The proposed regular expression **works as written**: `'^[^#]*active["'\'']?[[:space:]]*:[[:space:]]*["'\'']?(false|no|off)["'\'']?([[:space:],}]|#|$)'`.

### 4. ADVISORY -- `banned` rule 1 misses an import alias, a type alias, `AssumptionViolatedException`, and `@CustomFilter`

- Where: `scripts/check.sh:82`.
- Plant: a throwaway `androidTest` file. Before, reported: the qualified `@Suppress`, `@SdkSuppress`, `@RequiresDevice`, `@FlakyTest`. Not reported: `import androidx.test.filters.SdkSuppress as OnlyOn` with `@OnlyOn(minSdkVersion = 99)`, `typealias Sometimes = androidx.test.filters.FlakyTest` with `@Sometimes`, `throw AssumptionViolatedException("plant")`, and `@androidx.test.filters.CustomFilter(...)`.
- The alias is not theoretical. Put on `ColdStartTest` itself it compiles, `banned` prints `banned: clean`, and `e2e` ends `BUILD SUCCESSFUL in 22s` with `tests="0"` (`F-alias-banned.log`, `F-alias-e2e.log`). `fmt` went red on that plant only because QA put the alias import in the middle of the import list; ktlint wants aliases last and says nothing else about them.
- `androidx.test.filters` in runner 1.7.0, read from `classes.jar` in the resolved `runner-1.7.0.aar`: `AbstractFilter`, `CustomFilter`, `FlakyTest`, `LargeTest`, `MediumTest`, `RequiresDevice`, `SdkSuppress`, `SmallTest`, `Suppress`. There is no `RequiresDisplay` in this version; `CustomFilter` exists and is the one name worth adding.
- Code-review finding 4: **CONFIRMED**. The fix it describes **works**; the pattern QA ran, which also adds `CustomFilter`:

  ```text
  @([[:alnum:]_]+:)?(\[[^]]*)?([[:alnum:]_]+\.)*(Ignore|Disabled|Suppress|SdkSuppress|RequiresDevice|FlakyTest|CustomFilter)|assume[A-Z][[:alnum:]]*[[:space:]]*\(|AssumptionViolatedException|import[[:space:]].*\.(Ignore|Disabled|Suppress|SdkSuppress|RequiresDevice|FlakyTest|CustomFilter)[[:space:]]+as[[:space:]]|typealias[[:space:]].*(Ignore|Disabled|Suppress|SdkSuppress|RequiresDevice|FlakyTest|CustomFilter)|noinspection|tools:ignore
  ```

  With it all nine planted lines are reported, including the plain `import org.junit.AssumptionViolatedException` line, and the unplanted tree stays `banned: clean`.

### 5. ADVISORY -- the dialog precondition and the two comment edits: applied and run

- Where: `app/src/androidTest/kotlin/com/infiniteroomlabs/yawta/ui/ColdStartTest.kt:34`, `:62`, `:68-69`.
- Applied together: `check(title.isNotEmpty() && LABEL !in title)` (code-review finding 5, first bullet), "spec section 10" in the KDoc (simplification item 1), and the KDoc line over the test removed (simplification item 3).
- `fmt`: `BUILD SUCCESSFUL`. `lint`: `BUILD SUCCESSFUL` with a short message; removing the KDoc line raises no detekt finding, so the default excludes do cover `androidTest` (`B2-fmt.log`, `B2-lint.log`). `e2e` with the three edits: `BUILD SUCCESSFUL in 1m 33s`, `tests="1"`, on a snapshot that holds the dialog, so the title was found and is not empty (`B-e2e.log`).
- All three: **CONFIRMED, work**. One trap: QA's first wording of the message made the line too long and detekt failed with `ColdStartTest.kt:68:1: Line detected, which is longer than the defined maximum line length in the code style. [MaxLineLength]` while ktlint passed. The line that passed: `check(title.isNotEmpty() && LABEL !in title) { "not a dialog to press Wait on: '$title'" }`.
- Simplification items 2, 4, and 5 are documentation only; nothing to run.

### 6. ADVISORY -- a failing device test prints no reason in the gate's output

- Where: `scripts/check.sh:216`, `:226`.
- Observed on both branches with the label plant: the console has `> Task :app:api37DebugAndroidTest FAILED` and `There were failing tests. See the report at: file:///<repo>/app/build/reports/androidTests/...`, and nothing about which test or why. The comparison text is only in `TEST-*.xml` and the HTML report. The JVM `test` step prints the assertion (`testLogging`); this step does not.
- CI uploads the reports, so nothing is lost, but an agent reading the log has to fetch the artifact. Not run: a fix. One that fits the result-file check of finding 1: on a failed test task, print the `<failure>` elements of the result files before returning.
- The implementer report's plant table reads as if the gate printed the `ComparisonFailure`; it is in the result file.

### 7. ADVISORY -- the managed device outlives its Gradle task by a few seconds, and leaves helper processes

- Observed twice right after a managed device run ended (once green, once red): `adb devices` still listed `emulator-5554 device`; ten seconds later the list was empty. An `e2e` step started inside that window would take the connected branch on an emulator that is shutting down. QA tried to hit it with two back-to-back `mise run check -- e2e` runs, twice, and did not: both took the managed device branch and passed (`G1`, `G2`, `G3`, `G4`). So it is a narrow window, recorded so the symptom is recognised: "on the device(s) adb lists: emulator-5554" in a run nobody started an emulator for.
- Each managed device run also leaves one `emulator -kill <process id> -sleep 600` helper for ten minutes. They are the emulator's own watchdogs and exit by themselves.

### 8. ADVISORY -- security finding 5 (`github_token: ""` on the mise action): NOT RUN, and not judgeable without CI

- By reading the action at the pinned commit (`action.yml`, `src/index.ts:353-361` and `:982-983`): the input defaults to the job token; when it is empty the action does not export `MISE_GITHUB_TOKEN`, prints the warning "No MISE_GITHUB_TOKEN provided. You may hit GitHub API rate limits when installing tools from GitHub.", and lists mise releases without authorization.
- Whether the gate's tool installs then still work depends on GitHub's rate limit for the runner's address at that moment. A local run cannot show it, and one green CI run would not either: on a mise cache hit (every run after the first; the log says `mise already installed` and `4 already installed`) nothing is fetched. The first half of the security lane's fix, correcting the comment at `.github/workflows/ci.yml:27-28`, needs no run. The log of run 48690033087 confirms the observation itself: `MISE_GITHUB_TOKEN: ***` is in the environment of every later step.

### 9. ADVISORY -- small items, confirmed by reading

- `CHANGELOG.md:35` says the timeout "drops from 45 to 30 minutes" and `:39`, in the same `[Unreleased]` block, still says "times out after 45 minutes" (code-review finding 6, first bullet: CONFIRMED).
- `git diff --stat main..HEAD` includes `GOAL.md` and `docs/progress.md`, so the implementer report's "not touched" line is loose (code-review finding 6, third bullet: CONFIRMED).

### 10. ADVISORY -- the green CI run is for `bf83f62`, not for the current head

- `gh pr view 3`: `headRefOid` `bf83f62`, `check` SUCCESS (run 48690033087). Local HEAD is `78e7bb7`; `git ls-remote origin` shows the branch at `bf83f62`. `git diff --stat ae11473..HEAD` is four report files and no code, so the code under review is the code CI passed three times. The fix commit will change `scripts/check.sh`; read `gh pr checks 3` again after it is pushed.

## Other lanes' findings: status

| Finding | Status | Proposed fix |
|---|---|---|
| Code-review 1 (`e2e` green with zero tests) | CONFIRMED, both plants and two more | works; keep file names quoted (finding 1) |
| Code-review 2 / security 1 (connected run uninstalls the app) | CONFIRMED on a hand-started emulator | `ro.kernel.qemu` works on this image; the selection needs `ANDROID_SERIAL` and `|| true` on `pm path` (finding 2) |
| Code-review 3 (YAML spellings) | CONFIRMED, five lines missed | works as written |
| Code-review 4 (alias, `typealias`, `AssumptionViolatedException`) | CONFIRMED; `RequiresDisplay` does not exist in runner 1.7.0, `CustomFilter` does | works; add `CustomFilter` |
| Code-review 5, first bullet | CONFIRMED to compile, pass `fmt`, `lint`, and `e2e` with the dialog present | works; mind the line length limit |
| Code-review 5, other bullets | NOT RUN (a design note for Phase 4, and the comment that simplification item 1 fixes) | -- |
| Code-review 6 | first and third bullets CONFIRMED by reading; the `adb` message NOT RUN (cosmetic) | -- |
| Code-review, "confirm a test executed on the cache-hit runs" | CONFIRMED (`tests="1"`, run 48690033087) | -- |
| Simplification 1 and 3 | applied, `fmt` and `lint` green | work |
| Simplification 2, 4, 5 | NOT RUN: documentation only | -- |
| Security 1 | see code-review 2 | -- |
| Security 2, 3, 4, 7, 8 | NOT RUN: design rules for Phase 3, wording, or metadata; nothing a local run can show | -- |
| Security 5 | NOT RUN: needs CI, and one run would not settle it (finding 8) | -- |
| Security 6 | NOT RUN; the logcat shows the test clicks one node, `android:id/aerr_wait`, once | -- |
| Implementer: label plant turns `e2e` red | CONFIRMED on both branches | -- |
| Implementer: `banned` plants | CONFIRMED | -- |
| Implementer: second gate run runs the test | CONFIRMED | -- |
| Implementer: no-device failure shown in CI | CONFIRMED from the log of run 48684783663 | -- |
| Implementer: two green attempts of `ae11473` | CONFIRMED (`gh api`) | -- |

## Not verified

- Any physical device, and an installed build signed with another key.
- The no-virtualization branch on a machine without `/dev/kvm` at all, or on Windows without the hypervisor platform.
- A runner-argument property in the Gradle user home (planted in the project's `gradle.properties` instead).
- `ANDROID_SERIAL` with more than one serial.
- That the new pins are the newest stable releases, the cache sizes, and the action tags (security lane's evidence stands).
- CI on `78e7bb7`.

## Tree state and processes

`git status --porcelain` was empty before the first gate run and after the last one. Tracked files changed temporarily and restored with `git checkout --`: `scripts/check.sh`, `app/build.gradle.kts`, `gradle.properties`, `config/detekt/detekt.yml`, `app/src/main/res/values/strings.xml`, `app/src/androidTest/kotlin/com/infiniteroomlabs/yawta/ui/ColdStartTest.kt`; one throwaway test file was created and deleted. Nothing was committed or pushed. The only new file is this report.

The emulator QA started by hand (port 5584) was shut down with `adb -s emulator-5584 emu kill`, and its two processes were confirmed gone. The Gradle daemon and the Kotlin compile daemon that QA's runs started on the mise JDK, and six emulator watchdog helpers left by QA's managed device runs, were stopped by process id. A Gradle daemon on another JDK and the `adb` server both predate this work and were left running. `adb devices` listed no device that QA had not started at any point.
