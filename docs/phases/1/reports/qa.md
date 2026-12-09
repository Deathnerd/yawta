# Phase 1 (skeleton-and-gate) -- QA lane report

Verdict: **NEEDS WORK** (3 blocking, 9 advisory).

Subject: `phase-1/skeleton-and-gate` at `2dd3607` (12 commits ahead of `main`), on the Windows development machine, 2026-12-09. Everything below was run, not read, unless it says "by reading". Paths are relative to the repository root; `<repo>` stands for the absolute checkout path. Raw logs are in `build/qa/` (gitignored, local only); the file name is given with each result.

The gate itself is green and every step bites. The verdict is NEEDS WORK because one gate step lets through what the spec says it stops (finding 1), a documented tripwire does not exist (finding 2), and the shipped manifest exports a component nothing records or checks (finding 3). All three are small fixes. One fix proposed by another lane would break the gate and should not be applied (finding 4).

## 1. The gate on the current tree

`mise run check > build/qa/gate-full.log 2>&1` at `2dd3607`: exit 0, about 2 min 50 s. `git status --porcelain` was empty before and after. Run three times in all (at the start, and twice at the end after all plants were removed): exit 0 each time, tree clean each time. The second run passed but printed the stale-cache stack trace described in finding 5; the third, after that was repaired, shows a normal `lint` step again.

```text
== fmt ==      BUILD SUCCESSFUL
== lint ==     BUILD SUCCESSFUL
== banned ==   banned: clean
== test ==     BUILD SUCCESSFUL
== cover ==
application line coverage: 90%          (whole app, floor 85)
No sources                              (domain: nothing to measure yet, floors 95 line / 90 branch pass vacuously)
BUILD SUCCESSFUL
== build ==    BUILD SUCCESSFUL  (91 actionable tasks)
== arch ==     Valid (3 files); All 3 file(s) are formatted; codegen done
check.sh: all OK
```

Two caveats on that first run, both closed afterwards:

- Most tasks were `UP-TO-DATE`, including `:app:testDebugUnitTest`. Forced re-execution: `mise run gradle -- :app:testDebugUnitTest --rerun` -> BUILD SUCCESSFUL; the result files show `DomainImportRuleTest` tests=1 skipped=0 failures=0 errors=0 and `MainActivityTest` tests=1 skipped=0 failures=0 errors=0 (the Robolectric test took about 18 s, a real activity launch).
- A full gate in a fresh clone with the Gradle build cache off executed every task and was green (section F).

## 2. Deliverables (GOAL.md stage 2)

| # | Deliverable | Result | Evidence |
|---|---|---|---|
| 1 | `.gitattributes` | met | `git ls-files --eol`: 63 files `i/lf w/lf`, `gradlew.bat` `i/lf w/crlf` (attr `eol=crlf`), the wrapper jar `-text`, one empty `.gitkeep`. `gradlew` and all five `scripts/*.sh` are `w/lf`, mode 100755. Same in a fresh clone on this machine (`core.autocrlf=true`) |
| 2 | `mise.toml` | met | `mise tasks` lists `arch:dev`, `arch:fmt`, `arch:gen`, `arch:validate`, `check`, `gradle`, `redact`, `sdk`. JDK pinned in `[tools]`; `ANDROID_HOME` is `.android-sdk/` (`git check-ignore` matches it). The clone run needed nothing else |
| 3 | `scripts/android-sdk.sh` | met for what was run | Second run: `mise run sdk` -> `android-sdk: everything is at the pinned versions in <repo>/.android-sdk`, exit 0. Install from nothing on Linux: CI run 48400103983 log shows the cache miss, both downloads, and "installed command-line tools 24.0 Android CLI 1.1.17123800 platforms/android-37.2@2 build-tools/37.0.0@37.0.0 platform-tools@37.0.3". Not re-run by QA: the wrong-checksum path and the missing-flag path (150 MB download each; see "Not verified") |
| 4 | Gradle | met | Clone gate with `-Dorg.gradle.caching=false`: 0 tasks from cache, all seven steps green. By reading: `distributionSha256Sum` present, configuration cache on, `warning.mode=fail`, repositories as in spec section 10 |
| 5 | Module `app` | met | `aapt2 dump badging` on both APKs: package `com.infiniteroomlabs.yawta`, versionCode 1, versionName `0.0.0-dev`, `minSdkVersion:'26'`, `targetSdkVersion:'37'`, compileSdk 37, `application-label:'yawta'`, launchable activity `...ui.MainActivity`; `application-debuggable` only in debug. `app-debug.apk` 12.9 MB, `app-release-unsigned.apk` 785 KB (minified, no signature entries). `aapt2 dump permissions` on both APKs: none. But see finding 3 for an exported component |
| 6 | Tests | met | Two tests, both `happy_`, both in the `test` step. The domain rule re-proven red by QA (section D) |
| 7 | Gate steps | met, with two exceptions | Seven steps in order, each ran alone (`mise run check -- <step>`), each went red on a plant (section 6), unknown step exits 2, dirty tree exits 1. Exceptions: `banned` does not stop everything the spec table lists (finding 1); "warnings are errors everywhere" has one hole (finding 7) |
| 8 | CI | met for the pushed head only | `gh pr checks 2` -> `check pass 4m29s`, run 48403993702, head `3097f33`. Local HEAD `2dd3607` is not pushed (finding 6) |
| 9 | Architecture | met | `docs/architecture/model.c4:13-19` has `yawta.ui` and `user -> yawta.ui`; the `arch` step is green and goes red on a stale diagram |
| 10 | Docs | met, with one false statement | No `<toolchain>` placeholder left in `CLAUDE.md` or `README.md`; `<gate-steps>` still in `TESTING.md:3`; `.gitignore` covers `.android-sdk/`, `.android-user/`, `.gradle/`, `build/`, `local.properties` (`git check-ignore -v`); `CHANGELOG.md` `[Unreleased]` has the entries. `CLAUDE.md:101` states something that is not true (finding 2) |
| 11 | Acceptance | met locally; CI green on `3097f33` | Sections 1 and F |

Ship-stage items (stage 4, not judged here): `docs/progress.md:9-10` and the ledger row still describe the pre-Phase-1 state, and `GOAL.md` is not retargeted yet.

## 3. Fidelity to the oracle (hand-derived expectation vs observed)

| Source | Expected | Observed | Command |
|---|---|---|---|
| K-15 | application id `com.infiniteroomlabs.yawta` | same | `aapt2 dump badging` on the release APK |
| K-14 | launcher label is the literal `yawta` | `application-label:'yawta'` | same |
| Spec 10 | defaults `0.0.0-dev`, `1` | versionName `0.0.0-dev`, versionCode `1` | same |
| Spec 10 | bad version input fails the build | `yawta.versionCode must be a whole number from 1 to 2100000000, got '0'`; `yawta.commit must be 'dev' or a lowercase hex commit id of 7 to 40 characters, got 'NOTHEX'` | `mise run gradle -- -Pyawta.versionCode=0 help`; `... -Pyawta.commit=NOTHEX help` |
| Spec 10 | signing is all four variables or none | with one dummy variable set: `Release signing needs all of ...; not set: YAWTA_KEYSTORE_FILE, YAWTA_KEYSTORE_PASSWORD, YAWTA_KEY_PASSWORD` (names only, no value) | `YAWTA_KEY_ALIAS=<dummy> mise run gradle -- help` |
| Spec 10 | no signing variables -> unsigned release | `app-release-unsigned.apk` | `mise run check -- build` |
| Spec 7 | `INTERNET` fails; a permission outside the table fails; `SCHEDULE_EXACT_ALARM` needs `maxSdkVersion="32"`; `VIBRATE` passes | three problems listed, `VIBRATE` not listed, both variants failed | plant in `app/src/main/AndroidManifest.xml`, `mise run check -- build` |
| Spec 11 | floors 85 line (app), 95 line and 90 branch (`domain`) | "expected minimum is 85", "expected minimum is 95", "expected minimum is 90" | plant, `mise run check -- cover` |
| Spec 9 | a `domain` class naming an `android.*` or `androidx.*` type fails a unit test | red, three entries named | section D |

## 4. Seams

Phase 1 promised one JVM test and one Robolectric test. `MainActivityTest` launches the real `MainActivity` through `createAndroidComposeRule` on Robolectric (offline framework jar), reads the real `YawtaApplication.container`, and mocks nothing. `DomainImportRuleTest` reads the real compiled classes. No stores, alarms, or notifications exist yet.

## 5. Test quality

Both test names carry a tag (`happy_`). No skipped, ignored, or assumption-gated test, no retry, no sleep (by reading both files; the result files show skipped=0). The Kover exclusion list is three entries, each with a reason (`app/build.gradle.kts:200-207`); this phase sets the baseline. Weaknesses: findings 9 and 10.

## 6. The gate still bites (every plant removed afterwards)

| Step | Plant | Observed | Log |
|---|---|---|---|
| `fmt` | `fun  qaPlantedFmt( )` in a new file | five ktlint findings, `:ktlintCheck FAILED`, exit 1 | `H-fmt-plant.log` |
| `lint` (detekt) | three magic numbers | `Analysis failed with 3 weighted issues`, `:detekt FAILED` | `A-lint-guard.log` |
| `lint` (Android Lint) | unused string, `CAMERA` permission | `Lint found 2 errors, 0 warnings, 1 hint`, `:app:lintRelease FAILED`, `:app:lintDebug FAILED` | `I-lint-android-plant.log` |
| `banned` | plain `@Ignore`, plain `@Suppress`, two untagged tests | all four reported, exit 1 (but see finding 1) | `B1-banned.log` |
| `test` | `domain` class using Android types | red, readable message | `D-test-domain-plant.log` |
| `cover` | untested `domain` class | `Rule 'domain' violated` (0 of 90 branch, 0 of 95 line) and `Rule 'whole app, ...' violated: lines covered percentage is 75.000000, but expected minimum is 85` | `G-cover-domain-plant.log` |
| `build` | forbidden permissions | `Merged manifest AndroidManifest.xml requests a forbidden permission:` with three lines; both variant tasks FAILED | `J-build-permission-plant.log` |
| `arch` | title changed in `model.c4`, no regeneration | `arch-gen: committed diagrams are stale -- run 'mise run arch:gen' and commit the result` | `L-arch-plant.log` |
| dirty tree | any untracked file | step output, then `check.sh: <step> FAILED (dirty tree)`, exit 1 | several |

## 7. Outside the spec, or missing

- Permissions in the merged manifest outside spec section 7: none (zero `uses-permission`, zero `permission`).
- An exported library receiver that spec section 7 does not list: finding 3.
- Nothing promised for stage 2 is missing.

## Findings

### 1. BLOCKING -- `banned` reports "clean" on a file with seven unlinked suppressions and skips

- Where: `scripts/check.sh:44` (suppression pattern), `scripts/check.sh:58` (test-name pattern).
- Expected (spec section 10 table): the step fails on `@Ignore`, `@Suppress`, `@SuppressLint`, and the `assume*` skips without an issue link, and on any untagged test method.
- Observed, run 1 (`B1-banned.log`): of the planted forms only the plain `@Ignore` and the plain `@Suppress("unused")` were reported.
- Observed, run 2 (`B1b-banned-missed-only.log`): a test file holding only `@file:Suppress("unused")`, `@kotlin.Suppress("unused")`, `@org.junit.Ignore`, `@android.annotation.SuppressLint("NewApi")`, `@get:Suppress("unused")`, `@[Suppress("unused")]`, `org.junit.Assume.assumeNotNull(...)`, and an untagged method under `@org.junit.Test` printed `banned: clean`. The only failure was the dirty-tree banner.
- Command: `mise run check -- banned`.
- This confirms code-review finding 1 by execution. The regex proposed there was not run by QA.

### 2. BLOCKING -- detekt 1.23.8 does not fail on Kotlin syntax newer than 2.0; three documents say it does

- Where: `CLAUDE.md:101`, `docs/superpowers/specs/2026-12-04-yawta-design.md:257`, `docs/phases/1/reports/implementer.md:44`.
- Expected per those lines: a file using post-2.0 syntax fails the `lint` step, and that failure is the signal to move to detekt 2.
- Observed: detekt exits 0 and prints nothing about the file. Details in answer A. The tripwire the documents describe does not exist.
- What QA also observed, which is better news than the code-review lane feared: on the two constructs tried (a `when` guard and multi-dollar interpolation) detekt still reported every ordinary violation planted before, inside, and after them. No finding was lost and no bogus finding appeared in that sample. Two constructs are a sample, not a proof for every rule.
- Fix: reword the three places to the observed behaviour. If a trigger for moving to detekt 2 is still wanted, it has to be something that can fail, for example a premise-check step in the phase that first uses newer syntax: plant one ordinary violation inside the newest construct and confirm detekt reports it.

### 3. BLOCKING -- the release APK carries an exported receiver that no document records, and the manifest check cannot see exported components

- Where: `app/src/main/AndroidManifest.xml:21-37` (nothing removes it); `app/build.gradle.kts:256-263` (the check reads only `uses-permission` and `uses-permission-sdk-23`).
- Expected (spec section 7): one activity and, later, three receivers of the app's own; the security work order allows nothing exported except the launcher activity.
- Observed: `androidx.profileinstaller.ProfileInstallReceiver`, `android:exported="true"`, `android:permission="android.permission.DUMP"`, four intent filters, in the merged manifest of both variants and in the release APK itself (`aapt2 dump xmltree`). Details in answer C. The security lane's claim is confirmed.
- Observed: a planted unguarded `<receiver android:exported="true">` with an intent filter, plus a planted `<permission>` declaration, passed `:app:checkManifestPermissions` with BUILD SUCCESSFUL and an empty report (`K-manifest-exported-plant.log`).
- Risk is low (the guard is `DUMP`). It blocks because the artifact differs from the oracle with no record and no check; either remedy the security lane names closes it. QA did not test the removal.

### 4. ADVISORY, with an action for the lead -- do not apply code-review finding 4 as written (`NewerVersionAvailable`)

- Where: `app/build.gradle.kts:118`.
- Code-review claim: the check is off by default, naming it turns it on, and removing it stops the Maven Central lookups.
- Observed: the opposite on both counts. With the entry removed and the JUnit pin temporarily lowered by one patch, `:app:lintDebug` FAILED with `gradle/libs.versions.toml:17: Error: A newer version of junit:junit than 4.13.1 is available: 4.13.2 [NewerVersionAvailable]`. With the entry present, the same situation is a `Hint` and the task passes. So the check is active in this Lint version whether or not it is named, and the entry is what keeps it from failing the gate. The lookups to Maven Central, the plugin portal, and the Gradle version service happened in both configurations. Details in answer E.
- Consequence: removing the entry would make the gate fail the day ktlint, detekt, JUnit, or Robolectric publishes a release. Spec line 258 ("three checks") is right as written.

### 5. ADVISORY -- a Lint analysis restored from the Gradle build cache can be stale after an edit to the version catalog; QA reproduced a false failure

- Where: `gradle.properties:5` (`org.gradle.caching=true`) together with how the Android Gradle plugin keys `:app:lintAnalyzeDebug`.
- Expected: editing `gradle/libs.versions.toml` re-runs the Lint analysis that reports on that file.
- Observed, three times:
  - After lowering only the JUnit pin, `:app:lintAnalyzeDebug` was `FROM-CACHE` and the report lacked the finding that a forced re-run (`--rerun`) then produced (`E5-*.log` vs `E5b-*.log`).
  - After restoring the pin, the full gate on a clean tree restored the analysis made with the old pin: the `lint` step printed a stack trace of about 60 lines (`Couldn't compute fix edits ... Did not find "4.13.1" in ""4.13.2""`) and still passed, because the finding is informational (`Z-gate-final.log`).
  - With finding 4's proposed change applied on a clean catalog, the same stale entry made `:app:lintDebug` FAIL with an error about a version the file no longer contains (`Y2a-*.log`).
- Reproduce: lower a test-only or tool-only version in the catalog, `mise run gradle -- :app:lintAnalyzeDebug --rerun`, restore the catalog, `mise run check -- lint`.
- QA cleanup: both stale entries were in this machine's local Gradle build cache (outside the repository) and were replaced by re-running the analysis on the clean tree (`Y1-*.log`, `Y2b-*.log`); the last gate run shows a normal `lint` step again (`Z2-gate-final.log`). The stale entries existed only because of QA's own experiment; no other cache was touched.
- Impact today is limited to the informational version checks. Worth a `CLAUDE.md` gotcha ("a Lint message that contradicts the catalog is a stale cache entry; re-run `:app:lintAnalyzeDebug` and `:app:lintAnalyzeRelease` with `--rerun`"). Declaring the catalog as an input of the Lint analysis tasks may close it; not tested.

### 6. ADVISORY -- the green CI run is for `3097f33`, not for the current head

- `gh pr view 2`: `headRefOid` `3097f33`, `check` SUCCESS (run 48403993702). Local HEAD is `2dd3607`; `git ls-remote origin` shows the branch at `3097f33`. `git diff --stat 3097f33..2dd3607` is three report files, 407 insertions, no code.
- So the code under review is the code CI passed, but "CI green for the current head" is not literally established, and the fix commit will change code. Push and read `gh pr checks 2` again before the merge.

### 7. ADVISORY -- the `test` step prints two manifest merger warnings and stays green

- Where: `app/src/main/AndroidManifest.xml:14-19` (the two `tools:node="remove"` entries).
- Expected (GOAL deliverable): "warnings are errors everywhere".
- Observed whenever `:app:mergeDebugUnitTestManifest` actually executes, locally (`M-test-rerun.log`) and in CI (run 48403993702, in the `== test ==` section): `Warning: permission#com.infiniteroomlabs.yawta.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION was tagged at AndroidManifest.xml:14 to remove other declarations but no other declaration present`, and the same for `uses-permission` at line 17. The main manifest merge prints no warning.
- Either record it as a known, accepted warning (it follows from deviation 6) or find a form that does not warn. It depends on how finding 3 and code-review finding 5 are settled.

### 8. ADVISORY -- `banned` can exit 1 with no message

- Where: `scripts/check.sh:54` and `scripts/check.sh:78`.
- Observed in a throwaway clone (answer B, part 2): with no test `.kt` file in the index, and separately with no `.kts` file in the index, the whole output is `== banned ==` followed by mise's own `[check] ERROR task failed`, exit 1. No `banned:` line and no dirty-tree banner.
- Not reachable in this repository today (both file sets are non-empty) and it fails closed. `|| true` on the two `grep`s, as the simplify lane says, would make it print a result.

### 9. ADVISORY -- the domain rule is vacuous today and blind to inlined constants

- Where: `app/src/test/kotlin/com/infiniteroomlabs/yawta/domain/DomainImportRuleTest.kt:19-30`.
- The positive control works (answer D). But a `domain` class whose only Android use is `android.app.AlarmManager.RTC_WAKEUP` passed the `test` step: BUILD SUCCESSFUL, only the dirty-tree banner failed (`D2-test-inlined-constant.log`). The compiler inlines the constant, so the class file never names the type. Confirms the code-review lane's note by execution. `domain.schedule` is exactly where such a constant would be tempting.

### 10. ADVISORY -- no test pins the launcher label that K-14 locks

- Where: `app/src/test/kotlin/com/infiniteroomlabs/yawta/ui/MainActivityTest.kt:22-24`.
- Expected: changing the label away from `yawta` fails something.
- Observed: with `app_name` changed to `planted`, `mise run check -- test` ran both tests with 0 failures (`P-test-label-plant.log`); only the dirty-tree banner failed. The shipped label is correct today (section 3).

### 11. ADVISORY -- Android Lint prints only the first failure of a variant to the console

- Observed with two planted errors: the console showed `Lint found 2 errors ... First failure:` and the `CAMERA` error only; the unused-resource error was only in `app/build/reports/lint-results-*.txt` and the HTML report. CI uploads those reports, so nothing is lost, but an agent reading only the log fixes one error per run.

### 12. ADVISORY -- what QA did not run

See "Not verified" at the end.

## Answers to the lead's extra orders

### A. detekt and newer Kotlin syntax

Plant: `app/src/main/kotlin/com/infiniteroomlabs/yawta/QaPlantedGuard.kt`, removed afterwards.

- Run 1, `mise run check -- lint`, file with a magic number before the guard, one inside the guarded branch (`is String if x.isNotEmpty() -> 7171`), and one after it. detekt: three `[MagicNumber]` findings at lines 4, 9, and 14, `Analysis failed with 3 weighted issues`, `:detekt FAILED`. No parse error. `:app:compileDebugKotlin` and `:app:compileReleaseKotlin` executed without error, and `:app:lintDebug` and `:app:lintRelease` passed, so the Kotlin 2.5.0 compiler (with `allWarningsAsErrors`) accepts the construct.
- Run 2, `mise run gradle -- --continue detekt :app:compileDebugKotlin`, the guard alone with nothing else to flag: `BUILD SUCCESSFUL`. detekt printed only its JDK `Unsafe` warnings. **It passes silently.** `mise run check -- fmt` on the same file: ktlint passed too.
- Run 3, same command plus `ktlintCheck`, harder case: a magic number inside the guard expression itself (`is String if x.length > 4242`), an empty `catch` inside the guarded block, a magic number in that block, a second guarded entry with a magic number, and a multi-dollar string (`$$"cost $$${x * 7272} in $"`). detekt reported all six: `[EmptyCatchBlock]` 9:48, `[SwallowedException]` 9:22, `[MagicNumber]` at 6:33, 11:13, 14:23, and 24:64. The compiler accepted the file.

Answer: detekt 1.23.8 neither fails nor warns on post-2.0 syntax; it passes silently, and in this sample its rules still ran on the whole file, including inside the new constructs. The code-review lane is right that there is no failure; the "may be partly unanalysed" worry did not show up in what was tried.

### B. The `banned` step

Part 1, `mise run check -- banned` on a throwaway test file:

| Form | Caught |
|---|---|
| `@file:Suppress("unused")` | no |
| `@kotlin.Suppress("unused")` | no |
| `@org.junit.Ignore` | no |
| `@android.annotation.SuppressLint("NewApi")` | no |
| plain `@Ignore` | yes |
| plain `@Suppress("unused")` | yes |
| extra: `@get:Suppress(...)`, `@[Suppress(...)]`, `Assume.assumeNotNull(...)` | no, no, no |
| extra: untagged method under `@org.junit.Test` | no |
| extra: untagged `@Test fun x()` on one line, untagged method under plain `@Test` | yes, yes |

With only the missed forms in the file the step printed `banned: clean`.

Part 2, the silent exit. Exercised in a throwaway clone outside the repository (deleted afterwards), because `git ls-files --cached` keeps listing files that are only removed from disk:

- `git rm -r app/src/test`, then `mise run check -- banned`: output is exactly `[check] $ scripts/check.sh banned`, `== banned ==`, `[check] ERROR task failed`; exit 1.
- `git rm build.gradle.kts settings.gradle.kts app/build.gradle.kts`, then the same: identical three lines, exit 1.

So the path is real, and the operator sees a red step with no reason. It cannot be reached in this repository while it has a test and a build script.

### C. Merged manifest

`mise run check -- build` on the clean tree after deleting the manifest outputs (`check.sh: build OK`), then `mise run gradle -- :app:processReleaseMainManifest --rerun :app:processDebugMainManifest --rerun` so the merge itself executed. File: `app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`. This is the artifact the gate task reads (`SingleArtifact.MERGED_MANIFEST`); it is byte-identical to the later-stage copies under `merged_manifests/` and `packaged_manifests/`, and the debug variant differs only by `android:debuggable="true"`.

1. `<uses-permission>` elements: none. `<permission>` elements: none. `aapt2 dump permissions` on both APKs prints only the package line.
2. Components with `android:exported="true"`:
   - `com.infiniteroomlabs.yawta.ui.MainActivity` -- no permission (launcher, `MAIN` / `LAUNCHER`).
   - `androidx.profileinstaller.ProfileInstallReceiver` -- guarded by `android.permission.DUMP`; actions `INSTALL_PROFILE`, `SKIP_FILE`, `SAVE_PROFILE`, `BENCHMARK_OPERATION`.
   - The only other component, the provider `androidx.startup.InitializationProvider`, is `exported="false"`.

The security lane's claim is **confirmed**, in the merged manifest and in the release APK (`aapt2 dump xmltree --file AndroidManifest.xml`). The gate's manifest check does **not** look at exported components or at `<permission>` declarations at all: see the plant under finding 3.

### D. Positive control for `DomainImportRuleTest`

Plant: `app/src/main/kotlin/com/infiniteroomlabs/yawta/domain/QaPlanted.kt` with a property of type `androidx.activity.ComponentActivity?` and a call to `android.os.SystemClock.elapsedRealtime()`, no imports. `mise run check -- test`:

```text
DomainImportRuleTest > happy_domain_classes_reference_neither_android_nor_androidx FAILED
    java.lang.AssertionError: domain must not use android.* or androidx.* expected:<[]> but was:<[com/infiniteroomlabs/yawta/domain/QaPlanted.class -> ()Landroidx/activity/ComponentActivity;, com/infiniteroomlabs/yawta/domain/QaPlanted.class -> Landroidx/activity/ComponentActivity;, com/infiniteroomlabs/yawta/domain/QaPlanted.class -> android/os/SystemClock]>
2 tests completed, 1 failed
> Task :app:testDebugUnitTest FAILED
```

Red, readable, names the class and the type. Removed; the directory is gone. The one blind spot found is in finding 9.

### E. Lint `NewerVersionAvailable`

- What the `lint` step prints about it on the clean tree: nothing on the console. The reports (`app/build/reports/lint-results-debug.txt` and `-release.txt`) hold one entry, and it is a different check: `gradle/wrapper/gradle-wrapper.properties:4: Hint: A newer version of Gradle than 9.7.1 is available: 9.9.3 [AndroidGradlePluginVersion]`, then `0 errors, 0 warnings, 1 hint`. There is no `NewerVersionAvailable` or `GradleDependency` entry, because every pin is the newest release.
- Network lookups do happen: after emptying `app/build/intermediates/lint-cache/lintAnalyzeDebug` and re-running the analysis, it held freshly written `maven-metadata.xml` files for ktlint, detekt, JUnit, Robolectric, and the Robolectric framework jar (Maven Central), for the Kotlin Compose and Kover plugin markers (plugin portal), for Gradle itself, plus Google's Maven index and SDK index. The same set appeared with `NewerVersionAvailable` removed from `app/build.gradle.kts:118`, so naming it is not what causes them.
- Is networking irrelevant to the result: yes. `mise run gradle -- --offline :app:lintDebug --rerun-tasks` with the cache emptied: BUILD SUCCESSFUL, nothing fetched, report `No issues found.` (the Gradle hint needs the lookup and disappears offline). `mise run check -- lint` passes online and the hint cannot fail it.
- Is the check really on: yes, and it is on without being named. See finding 4 for the run that shows it as `Error` when the entry is removed and as `Hint` when it is present.

### F. Clean-clone claim

Verified by running:

- `git clone --branch phase-1/skeleton-and-gate <repo> <temp>/yawta`, outside the repository. HEAD `2dd3607`, clean, line endings as in deliverable 1. The clone had no `.android-sdk/`, `.android-user/`, `.gradle/`, `.kotlin/`, `build/`, `local.properties`, or `mise.local.toml`.
- The installed SDK directory was copied into the clone in place of `mise run sdk` (471 MB; nothing else was copied). `.android-user/` was not copied.
- `mise run check` in the clone with `GRADLE_OPTS=-Dorg.gradle.caching=false` and the clone trusted for that one command through an environment variable: exit 0 in about 3 minutes, `check.sh: all OK`, 0 tasks `FROM-CACHE`, `application line coverage: 90%`, both tests ran, both APKs built, `git status --porcelain` empty afterwards. The build created `.android-user/` itself (only the debug keystore), so that directory is not a precondition. The clone was deleted.

Verified by reading:

- No build script or gate script reads `local.properties` or `mise.local.toml`; `mise.local.toml` on this machine sets only `REDACTION_TERMS_RESOLVER`, which only `mise run redact` uses.

Not verified on this machine:

- `mise install` on a machine without the tools, and the download half of `mise run sdk`. The Gradle user home was shared with the main checkout, so dependency downloads were not exercised either.

CI as the clean-machine data point: `gh pr checks 2` -> `check pass`, run 48403993702 on `3097f33` (not the current head, finding 6); all steps including `mise run sdk -- --accept-licenses` and `mise run check` succeeded on `ubuntu-latest`. That run restored the SDK from cache; the from-nothing install on Linux is in run 48400103983 (which then failed at `lint` for the `ANDROID_SDK_ROOT` reason the implementer fixed).

## Not verified

- The wrong-checksum and missing-license-flag paths of `scripts/android-sdk.sh` (not re-run; implementer evidence and the code-review lane's reading stand).
- Whether the fixes proposed by the other lanes work. QA ran none of them, except to show that code-review finding 4's change turns the gate red.
- detekt on post-2.0 constructs other than the two tried.
- CI on `2dd3607`.

## Tree state

`git status --porcelain` was empty before the first gate run and after the last one. Every plant is removed (`git diff --stat` empty). Tracked files changed temporarily and restored with `git checkout --`: `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `docs/architecture/model.c4` (and the diagram the `arch` step regenerated). Nothing was committed or pushed. The only new file is this report.
