# Phase 2 (e2e-and-ci) -- implementer report

Branch `phase-2/e2e-and-ci`, draft pull request 3. Not merged; the lead ships.

Status: the gate has eight steps and is green on a clean tree on the Windows development machine and in CI on Linux. The pull request's `check` run is green on two consecutive attempts of the same commit (`ae11473`), `e2e` included, with no retries.

## Pinned versions added in this phase

| What | Version | Pinned in | Newest stable? |
|---|---|---|---|
| Android Emulator | 37.3.10 (build 16970787; 37.4.3 is the dev channel) | `scripts/android-sdk.sh` | yes |
| System image | `system-images;android-37.0;default;x86_64`, revision 6 | `scripts/android-sdk.sh`, and the managed device in `app/build.gradle.kts` | yes |
| androidx.test:runner | 1.7.0 | `gradle/libs.versions.toml` | yes |
| androidx.test.uiautomator | 2.4.1 | `gradle/libs.versions.toml` | yes |
| Compose `ui-test-junit4` (instrumented) | from the existing BOM 2026.12.00 | `gradle/libs.versions.toml` | unchanged |
| mise in CI | 2026.12.6 (`jdx/mise-action` `version:`) | `.github/workflows/ci.yml` | yes; the repository's published security advisories were read and none lists 2026.12.6 in an affected range |

No version below the newest stable was chosen, so no further advisory reading was needed.

## Files

Created:

- `app/src/androidTest/kotlin/com/infiniteroomlabs/yawta/ui/ColdStartTest.kt` -- the one instrumented test.
- `docs/phases/2/reports/implementer.md` -- this report.

Changed:

- `scripts/android-sdk.sh` -- installs `emulator@37.3.10` and `system-images/android-37.0/default/x86_64@6`; header says why there is no digest.
- `scripts/check.sh` -- step `e2e` between `build` and `arch`; `banned` rules 1 (androidx.test filters) and 4 (detekt `active: false`); `#USAGE` help.
- `app/build.gradle.kts` -- `testInstrumentationRunner`, `animationsDisabled`, the managed device `api37`, the `androidTestImplementation` dependencies.
- `gradle/libs.versions.toml` -- runner and UiAutomator.
- `mise.toml` -- the `check` task description names eight steps.
- `.github/workflows/ci.yml` -- mise pin, managed device cache, KVM udev rule, instrumented reports uploaded, `timeout-minutes: 30`.
- `TESTING.md`, `CLAUDE.md`, `README.md`, `AGENTS.md`, `CHANGELOG.md`.
- `docs/superpowers/specs/2026-12-04-yawta-design.md` -- callouts in sections 7, 10, 11, 12.1, R-15, and the X-7 row.

Not touched by the implementation: `GOAL.md` and `docs/progress.md` (the lead's; the lead's premise commit `1a8fce4` on this branch changed both before the implementation started), `docs/architecture/` (no structural change: the test APK and the emulator are build and test tooling, not components of the system), `.gitignore` (the managed device lives in `.android-user/avd/gradle-managed/`, already ignored with `.android-user/`; no other directory is written inside the repository).

## Tests by taxonomy tag

| Tag | JVM unit | Robolectric | Device (instrumented) | Total |
|---|---|---|---|---|
| happy | 2 | 1 | 1 (`ColdStartTest.happy_a_cold_start_shows_the_launcher_label`) | 4 |
| sad | 1 | 0 | 0 | 1 |
| raging, edge, corner | 0 | 0 | 0 | 0 |

## Coverage

Unchanged by this phase: `application line coverage: 90%` (floor 85); `domain` still has no sources. Instrumented tests do not feed Kover (spec section 11 callout); the Kover exclusion list did not change.

## Last local `mise run check` (HEAD `ae11473`, clean tree before and after)

Wall time 143 seconds (the managed device already set up). Earlier full runs: 193 seconds at `fd68783` right after `cleanManagedDevices` (the first `e2e` creates the device and its snapshot, `e2e` 1 m 49 s), and 225 seconds at `8e8ba5a`. Tail (colour codes removed, the repository path shown as `<repo>`, `UP-TO-DATE` lines dropped):

```
== e2e ==
android-sdk: everything is at the pinned versions in <repo>/.android-sdk
e2e: adb lists no device; Gradle starts the managed device api37 (WHPX(10.0.19045) is installed and usable.)
Reusing configuration cache.

> Task :app:api37DebugAndroidTest
Running tests on devices: api37

WARNING: A terminally deprecated method in sun.misc.Unsafe has been called
WARNING: sun.misc.Unsafe::arrayBaseOffset has been called by com.google.protobuf.UnsafeUtil$MemoryAccessor (file:<gradle-home>/caches/modules-2/files-2.1/com.google.protobuf/protobuf-java/3.25.5/.../protobuf-java-3.25.5.jar)
WARNING: Please consider reporting this to the maintainers of class com.google.protobuf.UnsafeUtil$MemoryAccessor
WARNING: sun.misc.Unsafe::arrayBaseOffset will be removed in a future release

> Task :app:mergeDebugAndroidTestTestResultProtos
Test execution completed. See the report at: file:///<repo>/app/build/reports/androidTests/managedDevice/debug/allDevices/index.html

BUILD SUCCESSFUL in 1m 13s
75 actionable tasks: 3 executed, 72 up-to-date
Configuration cache entry reused.
== arch ==
...
INFO  likec4.c4:codegen total 2 files
INFO  likec4.c4:codegen done in 1s
check.sh: all OK
```

The step headers of the same run: `fmt` 6 s, `lint` 6 s, `banned`, `test` 2 s, `cover` 26 s, `build` 2 s, `e2e` 1 m 13 s, `arch`. `api37Setup` also prints the `testedAbi` warning described under discrepancies.

## Plants and the no-device failure

Each plant was removed afterwards; the tree was clean after each.

| Plant | Where it ran | Result |
|---|---|---|
| Launcher label `yawta` -> `yawtb` in `strings.xml` | `mise run check -- e2e`, connected-device branch (emulator on the managed device's AVD started by hand) | red: `connectedDebugAndroidTest FAILED`, `org.junit.ComparisonFailure: expected:<yawt[a]> but was:<yawt[b]>` |
| A failing instrumented test (`PlantedTest.happy_planted_failure`, `assertEquals(1, 2)`) | same | red: `There were failing tests`, `expected:<1> but was:<2>`; `ColdStartTest` passed in the same run |
| `@SdkSuppress(minSdkVersion = 37)` without a link, in `androidTest` | `mise run check -- banned` | red under "silenced test or suppression without a link" |
| `@RequiresDevice` without a link | same run | red, same rule |
| `@androidx.test.filters.FlakyTest(detail = "plant")` (qualified form) | same run | red, same rule |
| Untagged test `untagged_in_android_test` in `androidTest` | same run | red under "test method names must start with happy_, ..." |
| `active: false` and `active: 'no' # plant` in `config/detekt/detekt.yml` | same run | red under "detekt rule switched off without a link" (both lines) |
| Controls in the same run: `@SdkSuppress` with `# https://github.com/InfiniteRoomLabs/yawta/issues/1` on the line, and `active: false # https://github.com/InfiniteRoomLabs/yawta/issues/1` | same run | not reported |

No device and no virtualization, shown for real rather than simulated: the first CI run of the pull request (run 48684783663, commit `8e8ba5a`) ran `mise run check -- e2e` once before the udev rule, as a temporary step that passed only if the step failed with its message. On the Linux runner `adb` listed no device and the real `emulator -accel-check` printed `ProbeKVM: This user doesn't have permissions to use KVM (/dev/kvm).` with status 11; the step then printed `e2e: adb lists no device, and the emulator cannot run here: this machine offers it no hardware virtualization (KVM on Linux, the Windows Hypervisor Platform on Windows).` and `e2e: connect a device or enable virtualization; this step fails rather than skips (spec K-18).` and exited non-zero. The temporary step was removed in `fd68783`. What is not shown: a machine with neither virtualization nor `/dev/kvm` at all (the same branch, a different `accel-check` message).

The precondition in `ColdStartTest` (pressing Wait on a System UI "isn't responding" dialog) was exercised on purpose: on an emulator started by hand from the managed device's AVD, System UI was stopped with `kill -STOP`, a `startservice` to `SystemUIService` raised the same service-timeout dialog as the boot case, System UI was resumed (the dialog stays), and `mise run check -- e2e` (connected branch) passed; its logcat shows `UiObject2: Clicking on (540, 1059)` on `android:id/aerr_wait`, then the app displayed.

## Pull request and CI

Draft pull request 3, opened after the first two commits. All runs green, no retries anywhere:

| Run | Commit | Caches (SDK / managed device) | `e2e` step | Job |
|---|---|---|---|---|
| 48684783663 | `8e8ba5a` (with the temporary no-KVM step) | miss / miss | 1 m 23 s (`api37Setup` 71 s, test 3.3 s) | 7 m 08 s |
| 48686414202 | `fd68783` | hit / miss (the device key includes `app/build.gradle.kts`) | 1 m 19 s (`api37Setup` 69 s) | 6 m 01 s |
| 48687766097 attempt 1 | `ae11473` | hit / hit | 31 s (`api37Setup` only checks the snapshot) | 5 m 47 s |
| 48687766097 attempt 2 (`gh run rerun`) | `ae11473` | hit / hit | 31 s | 6 m 38 s |

Compressed cache sizes: SDK about 1.53 GB, managed device about 1.05 GB. On CI the emulator ran with the plugin's default `-gpu auto-no-window`; no System UI dialog was in the runner's snapshot in run 48684783663 (its test logcat shows `Node not found` for `aerr_wait`; the later runs' logcats were not inspected). The run for this report's own commit is not counted above.

## `git log --oneline main..phase-2/e2e-and-ci` (before this report's commit)

```
ae11473 fix(e2e): run the device tests on every gate run
fd68783 ci: drop the temporary no-KVM step and set the timeout to 30 minutes
75a1b3f docs: record the eight-step gate and what Phase 2 found
8e8ba5a ci: run the e2e step on a managed device with KVM and pin the mise version
8d74749 feat(e2e): run instrumented tests on a device or a Gradle managed device in the gate
1a8fce4 docs(spec): record the Phase 2 premise check
```

`git status --porcelain`: empty before and after the last gate run.

Every commit is green in the sense the gate can test: the full gate ran green at `8e8ba5a` (which differs from `8d74749` only in `ci.yml` and `CHANGELOG.md`, which no gate step reads), at `fd68783` (cold and warm runs), and at `ae11473`; `75a1b3f` changed documentation and a build-script comment only and is covered by the `fd68783` run.

## Spec discrepancies, ambiguities, and how they were resolved

1. No `aosp_atd` image for API 37 (section 12.1 premise callout): wrong. The separate index `sys-img/aosp_atd/sys-img2-3.xml` lists `system-images;android-37.0;aosp_atd;x86_64` revision 1 on the stable channel. Kept `default` anyway: the managed devices page lists SystemUI and Launcher3QuickStep among what ATD images remove, and E2E-05 and E2E-06 need the shade. Recorded in a 12.1 callout.
2. Digest for the emulator and system image (carried item, section 10): none can be checked; the index publishes SHA-1 only and the Android CLI downloads and unpacks the archives itself. Pinned by exact version, checked by the installed version. Section 10 callout.
3. Managed device DSL: `apiLevel` is deprecated in AGP 9.5.3 (use `sdkVersion`); `systemImageSource = "aosp"` maps to `default`; from API 37 the plugin always writes `android-37.0`; `pageAlignment` must be set or it warns; read from the plugin's bytecode and confirmed by the AVD it created (`dev37_default_x86_64_Pixel_2`). Section 10 callout.
4. `testedAbi`: set in the DSL, yet `api37Setup` still warns that it is not set. AGP 9.5.3's setup task has its own `testedAbi` property that its creation action never sets (bytecode), so no setting silences it. Left visible and documented (spec section 10, `CLAUDE.md` gotcha, build-script comment); it fails nothing. Re-check when the plugin is bumped.
5. The System UI dialog in the boot snapshot (new, section 10): the plugin snapshots 5 seconds after boot completes (not configurable); a slow first boot (2 vCPUs, 2 GB, no GPU; `SystemUIService` start over the 20-second timeout) left the dialog in two of three local snapshots, and every run from such a snapshot failed with the app never visible to UiAutomator. Fixed in the test as a precondition (press Wait; fail if the dialog names the app), not by a retry. Not seen on CI. R-3 holds: nothing retries.
6. `swiftshader_indirect` (R-15): not needed locally or in CI, and it did not change the failure above; emulator 37.3.10 printed no deprecation for it. The gate passes no GPU option. R-15 callout.
7. UiAutomator `startApp` cannot work in this app's process: it opens a local socket and the app has no `INTERNET` (C-2), so it fails with `EPERM`. The test starts the launcher intent itself. Spec section 7 callout, `CLAUDE.md` gotcha.
8. Up-to-date instrumented tests: a second gate run on an unchanged tree reported `e2e` green in 6 seconds without running a test, because the managed device test task was up-to-date. Both test tasks now run with `--rerun` (commit `ae11473`). The JVM `test` step keeps Gradle's up-to-date behaviour, as in Phase 1. Section 10 callout.
9. The test APK (section 7): adds `INTERNET`, `REORDER_TASKS`, `<queries>`, an optional XR library, and three exported androidx.test activities, all in the test package; it never ships. The manifest check covers the app's debug and release variants as before and does not check the test APK. Section 7 callout.
10. Compose's non-`v2` test rules are deprecated (warnings are errors), so the test uses `androidx.compose.ui.test.junit4.v2.createEmptyComposeRule`.

Not recorded in the spec, for the lead to fold in if wanted: the cache-hit numbers in the CI table above (the 12.1 callout gives the cold numbers only).

## Processes

- Emulators: every managed device emulator was shut down by the plugin. The two emulators started by hand for diagnosis (port 5584) were stopped by their own process ids (qemu 1876 and emulator 30728; qemu 44600 and emulator 8120).
- Gradle: the Gradle daemon that ran this phase's builds (pid 42480, mise JDK) and its Kotlin compile daemon (pid 22824) were stopped by process id after the last gate run. A second Gradle 9.9.3 daemon in this directory (pid 17228) runs on a JDK outside mise, which no `mise run` call uses, so it was not started by this work and was left running.
- The `adb` server (pid 39460) predates this work and was left running.
