# Phase 1 (skeleton-and-gate) -- implementer report

Status: done. `mise run check` passes all seven steps on a clean tree on the Windows development machine (HEAD `8090532`) and in CI on Linux (draft pull request #2, run 48401530654, conclusion `success`). Everything is committed and pushed to `phase-1/skeleton-and-gate`. Nothing is merged; the pull request is still a draft.

Paths below are relative to the repository root; `<repo>` stands for the absolute checkout path in captured output.

## Pinned versions and where they are pinned

| What | Version | Pinned in |
|---|---|---|
| JDK | Temurin `25.0.5.1+2.0.LTS` | `mise.toml [tools] java` |
| usage, node, pnpm (unchanged) | 6.0.0, 24.14.0, 11.4.0 | `mise.toml [tools]` |
| LikeC4 (unchanged) | 1.59.2 | `mise.toml [env] LIKEC4_VERSION` |
| Gradle | 9.7.1, distribution SHA-256 `acd53f1edaf02f1a8ff99879f8a34b302661a057d9b063ae9e35b552f804d20a`; wrapper jar is the official 9.7.1 jar (SHA-256 `7a9ce74c...262c5d`) | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle plugin | 9.5.3 (built-in Kotlin, no `kotlin-android` plugin) | `gradle/libs.versions.toml` |
| Kotlin (Compose compiler plugin, which also selects the Kotlin Gradle plugin) | 2.5.0 | `gradle/libs.versions.toml` |
| Compose BOM | 2026.12.00 | `gradle/libs.versions.toml` |
| activity-compose | 1.13.0 | `gradle/libs.versions.toml` |
| Kover | 0.9.11 | `gradle/libs.versions.toml` |
| JUnit | 4.13.2 | `gradle/libs.versions.toml` |
| Robolectric | 4.18.1 | `gradle/libs.versions.toml` |
| Robolectric framework jar | `org.robolectric:android-all-instrumented:17-robolectric-16653203-i7` (API 37, read from Robolectric's `DefaultSdkProvider`) | `gradle/libs.versions.toml` (`robolectricAndroidAll`) |
| androidx.test.ext:junit | 1.3.0 | `gradle/libs.versions.toml` |
| ktlint | 1.8.0 (CLI, shadowed jar) | `gradle/libs.versions.toml` |
| detekt | 1.23.8 (CLI) | `gradle/libs.versions.toml` |
| Command-line tools | 24.0 (build 17093898), SHA-256 per OS | `scripts/android-sdk.sh` |
| Android CLI | 1.1.17123800, SHA-256 per OS | `scripts/android-sdk.sh` |
| SDK packages | `platforms/android-37.2@2`, `build-tools/37.0.0@37.0.0`, `platform-tools@37.0.3` | `scripts/android-sdk.sh` |
| compileSdk / targetSdk / minSdk / Build Tools | 37.2 / 37 / 26 / 37.0.0 | `app/build.gradle.kts` |
| Java and JVM bytecode target | 17 | `app/build.gradle.kts` |
| CI actions | checkout v7.0.1, mise-action v4.3.0, actions/cache v6.1.0 (unchanged); `gradle/actions/setup-gradle` v6.4.1 `8da46b539cd8fe6ab27ca75128919a18d757604c`; `actions/upload-artifact` v7.0.2 `cf430e030ddbb5b0abf93d22962f4752f3646cd9`; all by full commit SHA | `.github/workflows/ci.yml` |

## JDK: Temurin 25 LTS

Tried first, as the rule says, and kept: Gradle 9.7.1, the Android Gradle plugin, the Kotlin compiler, ktlint 1.8.0, detekt 1.23.8, Robolectric 4.18.1, Kover, and Android Lint all run on it, locally and on `ubuntu-latest`. No tool failed, so there is no fallback to 21. Two JDK 25 notices remain, neither a failure:

- ktlint and detekt print the JDK's `sun.misc.Unsafe` deprecation warning, raised inside the Kotlin compiler they embed. It is the tools' internals and not a build warning; I left it visible rather than hiding it with a JVM flag.
- Robolectric's native runtime triggered "A restricted method in java.lang.System has been called ... Use --enable-native-access=ALL-UNNAMED". The test JVM now gets `--enable-native-access=ALL-UNNAMED`: that is the grant the JDK asks for (it will refuse the load in a future release without it), not a suppression.

## detekt: 1.23.8, as its CLI

- The 1.23.8 Gradle plugin failed under `org.gradle.warning.mode=fail`: it calls `ReportingExtension.file(String)`, deprecated in Gradle 9 ("scheduled to be removed in Gradle 10").
- The other mechanism, the 1.23.8 CLI resolved from the version catalog and run by a `JavaExec` task (`detekt` in the root `build.gradle.kts`), runs on JDK 25 and analyses this phase's Kotlin 2.5.0 sources with zero issues. So the stable release stays, and the 2.0.0-alpha pre-release was not needed. Kotlin stays at 2.5.0.
- Caveat for later phases: detekt 1.23.8 parses with Kotlin 2.0.21; Kotlin syntax newer than 2.0 will fail to parse, which is the signal to move to detekt 2 (recorded in the spec callout and `CLAUDE.md`).
- detekt never ships in the APK (it is a root-project tool classpath, not an app dependency).

## Files

Created: `.gitattributes`, `.editorconfig`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`, `config/detekt/detekt.yml`, `scripts/android-sdk.sh`, `scripts/gradle.sh`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/com/infiniteroomlabs/yawta/AppContainer.kt`, `app/src/main/kotlin/com/infiniteroomlabs/yawta/YawtaApplication.kt`, `app/src/main/kotlin/com/infiniteroomlabs/yawta/ui/MainActivity.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/colors.xml`, `app/src/main/res/mipmap-anydpi/ic_launcher.xml`, `app/src/main/res/drawable/ic_launcher_foreground.xml`, `app/src/test/kotlin/com/infiniteroomlabs/yawta/domain/DomainImportRuleTest.kt`, `app/src/test/kotlin/com/infiniteroomlabs/yawta/ui/MainActivityTest.kt`, this report.

Changed: `mise.toml` (JDK, `ANDROID_HOME`, `ANDROID_USER_HOME`, `ANDROID_SDK_ROOT = false`, tasks `sdk` and `gradle`), `scripts/check.sh` (seven steps, hard dirty-tree failure), `scripts/arch-gen.sh` (strip CRs), `.github/workflows/ci.yml`, `.gitignore`, `.claudeignore`, `docs/architecture/model.c4`, `docs/architecture/generated/yawta.mmd`, `docs/superpowers/specs/2026-12-04-yawta-design.md` (callouts in sections 7, 9, 10), `CLAUDE.md`, `README.md`, `CHANGELOG.md`. `TESTING.md`, `GOAL.md`, and `docs/progress.md` are untouched by me (`docs/progress.md` changed on the branch only in the lead's premise-check commit).

`mise tasks` lists: `arch:dev`, `arch:fmt`, `arch:gen`, `arch:validate`, `check`, `gradle`, `redact`, `sdk`.

## Tests by taxonomy tag

| Tag | JVM unit | Robolectric | Total |
|---|---|---|---|
| happy | 1 (`DomainImportRuleTest.happy_domain_classes_reference_neither_android_nor_androidx`) | 1 (`MainActivityTest.happy_launching_the_app_shows_its_name`) | 2 |
| sad, raging, edge, corner | 0 | 0 | 0 |

Both run in the `test` step (`:app:testDebugUnitTest`): 2 tests, 0 failures, 0 skipped.

## Coverage (Kover, debug unit tests)

- Whole app, excluding `@Composable` functions, `ComposableSingletons*`, and `BuildConfig`: 90 percent of lines (9 of 10), no branches. Floor 85: passes. The one uncovered line is the `lateinit` getter's "not initialized" throw in `YawtaApplication.container`. `MainActivity` is not excluded; the Robolectric test covers it.
- `domain`: no classes yet, so Kover reports "No sources" and the 95 percent line / 90 percent branch floors pass vacuously. The planted class below proves they bite.

## Tail of the last local `mise run check` (HEAD `8090532`, clean tree)

ANSI colours removed, the absolute checkout path replaced by `<repo>`, and LikeC4's check mark shown as `[ok]` (docs are ASCII-only); everything else verbatim.

```text
== build ==
...
> Task :app:lintVitalRelease
> Task :app:packageRelease
> Task :app:assembleRelease
> Task :app:createReleaseApkListingFileRedirect UP-TO-DATE
BUILD SUCCESSFUL in 2s
91 actionable tasks: 4 executed, 87 up-to-date
Configuration cache entry reused.
== arch ==
20:54:05.466 INFO  likec4.c4:validate [ok] Valid (3 files)
20:54:08.170 INFO  likec4.c4:format All 3 file(s) are formatted
20:54:11.038 INFO  likec4.c4:codegen format mermaid
20:54:11.038 INFO  likec4.c4:codegen outdir <repo>\docs\architecture\generated
20:54:11.179 INFO  likec4.c4:codegen generated docs\architecture\generated\index.mmd
20:54:11.180 INFO  likec4.c4:codegen generated docs\architecture\generated\yawta.mmd
20:54:11.181 INFO  likec4.c4:codegen done in 975ms
check.sh: all OK
```

Step summary of that run: `fmt` BUILD SUCCESSFUL, `lint` BUILD SUCCESSFUL, `banned: clean`, `test` BUILD SUCCESSFUL, `cover` "application line coverage: 90%" BUILD SUCCESSFUL, `build` BUILD SUCCESSFUL, `arch` valid, formatted, diagrams current; exit 0; `git status --porcelain` empty before and after.

## Planted violations (each removed afterwards; tree clean after each)

- **fmt** (bad spacing appended to `AppContainer.kt`):
  ```text
  <repo>/app/src/main/kotlin/com/infiniteroomlabs/yawta/AppContainer.kt:12:4: Single space expected after the fun keyword (standard:fun-keyword-spacing)
  ...
  > Task :ktlintCheck FAILED
  ```
- **lint, detekt** (an undocumented public function):
  ```text
  <repo>\app\src\main\kotlin\com\infiniteroomlabs\yawta\AppContainer.kt:12:5: The function plantedUndocumented is missing documentation. [UndocumentedPublicFunction]
  Analysis failed with 2 weighted issues.
  > Task :detekt FAILED
  ```
- **lint, Android Lint** (an unused string resource; a warning, promoted by `warningsAsErrors`):
  ```text
  <repo>\app\src\main\res\values\strings.xml:5: Error: The resource R.string.planted_unused appears to be unused [UnusedResources]
  > Task :app:lintRelease FAILED
  ```
- **banned** (a bare `@Suppress`, a test renamed without a tag, and `app/lint-baseline.xml`, in one run):
  ```text
  banned: silenced test or suppression without an issue link on the same line:
  app/src/main/kotlin/com/infiniteroomlabs/yawta/AppContainer.kt:12:@Suppress("MagicNumber")
  banned: test method names must start with happy_, sad_, raging_, edge_, or corner_:
  app/src/test/kotlin/com/infiniteroomlabs/yawta/ui/MainActivityTest.kt:21: launchingTheAppShowsItsName
  banned: baseline files or baseline configuration:
  app/lint-baseline.xml
  ```
  The same `@Suppress` with `// https://github.com/InfiniteRoomLabs/yawta/issues/1` on its line printed `banned: clean`.
- **test** (the domain import rule: `domain/Planted.kt` calling `android.util.Log`):
  ```text
  DomainImportRuleTest > happy_domain_classes_reference_neither_android_nor_androidx FAILED
      java.lang.AssertionError: domain must not use android.* or androidx.* expected:<[]> but was:<[com/infiniteroomlabs/yawta/domain/Planted.class -> android/util/Log]>
  2 tests completed, 1 failed
  ```
  The first plant also listed `Landroidx/compose/runtime/internal/StabilityInferred;`, which the Compose compiler adds to every class; see discrepancy 7.
- **cover, domain floor** (a pure-Kotlin `domain/PlantedUncovered.kt` with no test; the import rule passed on it):
  ```text
  > Rule 'domain' violated:
      branches covered percentage is 0.000000, but expected minimum is 90
      lines covered percentage is 0.000000, but expected minimum is 95
  ```
- **cover, whole-app floor** (an uncovered `PlantedUncovered.kt` in the root package):
  ```text
  > Rule 'whole app, excluding UI composables and generated code' violated: lines covered percentage is 69.230800, but expected minimum is 85
  ```
- **build** (`INTERNET`, `CAMERA`, and `SCHEDULE_EXACT_ALARM` without `maxSdkVersion` in the manifest; the message for `INTERNET` now cites spec C-2):
  ```text
  > Merged manifest AndroidManifest.xml requests a forbidden permission:
      - android.permission.INTERNET: the app never talks to the network (spec section 2)
      - android.permission.CAMERA: not in the permission table of spec section 7
      - android.permission.SCHEDULE_EXACT_ALARM: must carry android:maxSdkVersion="32" (spec section 7), has ''
  ```
  Both the debug and the release manifest checks failed.
- **arch** (the `ui` title changed in `model.c4` without regenerating):
  ```text
  arch-gen: committed diagrams are stale -- run 'mise run arch:gen' and commit the result
  ```
- **dirty tree** (any step on an uncommitted change; here the issue-link check above): `banned: clean`, then `check.sh: banned FAILED (dirty tree)`, exit 1.
- **sdk** (earlier in the phase): a wrong pinned checksum (a planted `0000...` value) stops before unpacking -- `android-sdk: checksum mismatch for commandlinetools-win-17093898_latest.zip: expected 0000..., got 38b0...; nothing was unpacked or installed` (hashes shortened here). Anything missing without the flag -- `android-sdk: installing <missing items> needs the Android SDK license terms accepted (https://developer.android.com/studio/terms); run 'mise run sdk -- --accept-licenses'`. A second run is a no-op with no network -- `android-sdk: everything is at the pinned versions in <ANDROID_HOME>`. On CI the script installed everything on Linux (`mise run sdk -- --accept-licenses`).

## Pull request and CI

- Draft pull request: #2, "Phase 1: skeleton and gate" (https://github.com/InfiniteRoomLabs/yawta/pull/2).
- First run (48400103983) failed at `lint`: GitHub's runner exports `ANDROID_SDK_ROOT` for its preinstalled SDK and the Android Gradle plugin refuses two SDK locations. Fixed in `a9b8a53` (`ANDROID_SDK_ROOT = false` in `mise.toml`).
- Green run: https://github.com/InfiniteRoomLabs/yawta/actions/runs/48401530654 -- job `check`, conclusion `success`, about 5.5 minutes; all seven steps passed (`check.sh: all OK`); artifacts `test-reports`, `coverage-report`, `lint-reports`, `debug-apk` uploaded; no annotations. This report's commit is docs-only and will trigger one more run.

## `git log --oneline main..phase-1/skeleton-and-gate` (before this report's commit)

```text
8090532 docs(spec): record how the domain import rule reads compiled classes
0796be0 chore(gate): report every failing lint and coverage check, and print test failures in full
a9b8a53 fix: keep CI on the repository's SDK and ignore the Compose stability marker
a91dd16 ci: run the full gate with the pinned Android SDK and keep its reports
41ed6d7 feat(gate): run fmt, lint, banned, test, cover, build, and arch in check.sh
2c98aca feat(app): add the Gradle build and an app that shows its name
625d31c feat(build): pin the JDK and install the Android SDK with mise run sdk
f0f1923 fix(arch): write the generated diagrams with LF line endings
bd67c60 chore: add .gitattributes and renormalize line endings
acc3f81 docs(spec): record the Phase 1 premise check
```

`acc3f81` is the lead's. `git status --porcelain`: empty (before and after the last gate run).

## Spec discrepancies, exceptions, and ambiguities

Every item with a spec impact has a `STATE AS OF 2026-12-09` callout in the section named.

1. **Gradle 9.7.1, not 9.9.3** (section 10). Kover 0.9.11, the newest release, calls `Configuration.setVisible` (deprecated in Gradle 9.8) and `Task.getAnt` (deprecated in 9.9); `warning.mode=fail` turns both into failures. Both are fixed on Kover's main branch (issues 836 and 842) but unreleased. I tried the other levers first: there is no newer Kover, and a Kover-free mechanism would have replaced the tool the spec names. 9.7.1 is the newest Gradle without the deprecations and satisfies the Android Gradle plugin's minimum. Reason recorded in `gradle/libs.versions.toml` next to Kover. Consequence: Lint's `AndroidGradlePluginVersion` check reports the older Gradle; it is informational (item 3).
2. **detekt as its CLI** (section 10). See above; stable 1.23.8 kept.
3. **Lint "newer version" checks informational** (section 10). The one Lint exception: `AndroidGradlePluginVersion`, `GradleDependency`, and `NewerVersionAvailable` still print in the report but do not fail the gate, because their result changes when upstream publishes, not when the code changes (K-22: versions move by hand inside a phase). Configured with `lint { informational += ... }` in `app/build.gradle.kts` with that reason; there is no baseline or suppress file.
4. **The Android CLI replaces `sdkmanager`** (section 10). Since command-line tools 24.0, `sdkmanager` is a wrapper around the Android CLI, and the bundled launcher fetches the latest CLI on first use. The script instead downloads one pinned CLI build, checks its SHA-256, and puts it where the launcher looks. Every CLI call passes `--sdk="$ANDROID_HOME"` (without it the CLI defaults to an SDK elsewhere on the machine) and `--no-metrics`. License acceptance is enforced by the script's own `--accept-licenses` flag before any download.
5. **`ANDROID_USER_HOME`** (section 10). Not in the spec: added so the pinned CLI, the debug key the Android Gradle plugin generates, and its analytics opt-out file stay inside the repository (`.android-user/`, gitignored). No `YAWTA_*` variable was read or set; the debug key is AGP's own.
6. **androidx.core receiver permission removed** (section 7). androidx.core adds `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (declared and requested). Spec section 7 and the phase goal allow no permission, so the manifest removes both entries with `tools:node="remove"`. I checked the dependency jars: the only library caller of `ContextCompat.registerReceiver` is Compose UI's `AndroidComposeView`, which passes flag 2 (`RECEIVER_EXPORTED`) and so never needs it. A future `RECEIVER_NOT_EXPORTED` caller would crash on API 26 to 32; the manifest comment and `CLAUDE.md` say so. Both merged manifests (debug, release) request zero permissions.
7. **Domain rule versus the Compose compiler** (section 9). The Compose compiler stamps every class in the module with the class-file-only annotation `androidx.compose.runtime.internal.StabilityInferred`, so any domain class would have failed the rule. The rule ignores exactly that one name; anything else from `android/` or `androidx/` in a domain class file fails. Found by the planted violation.
8. **Build Tools pinned** (section 10). The plugin defaults to Build Tools 36.0.0, which `mise run sdk` does not install; `buildToolsVersion = "37.0.0"` names the installed one, and `android.builder.sdkDownload=false` keeps the plugin from downloading anything.
9. **Robolectric offline** (section 10). Robolectric would download its framework jar into `~/.m2` at test time, outside the directories this phase may touch. Gradle resolves it from the catalog instead and Robolectric runs with `robolectric.offline=true`. `~/.m2` was not created.
10. **CI cache provider.** setup-gradle v6 defaults to an "enhanced" commercial caching component; the workflow uses `cache-provider: basic` (the open-source GitHub Actions cache). Wrapper validation is on (`validate-wrappers: true`). The SDK and the pinned CLI are cached by the hash of `scripts/android-sdk.sh`. Concurrency is set on the `check` job (group per workflow and ref); in-progress runs are cancelled for pull requests only.
11. **`mise run gradle -- <tasks>`** (not in the deliverable list). Added so every Gradle invocation outside the gate (for example `ktlintFormat`) still goes through a mise task, as R-14 and section 10 require.
12. **LikeC4 writes CRLF on Windows.** `scripts/arch-gen.sh` strips the carriage returns; `.gitattributes` alone did not stop the gate from dirtying `docs/architecture/`.
13. **Kover exclusions** are three lines in `app/build.gradle.kts`, each with a reason: `BuildConfig` (generated), `@Composable` functions (spec section 11), and `ComposableSingletons*` (generated by the Compose compiler). The activity entry point is not excluded because the Robolectric test covers it.
14. **`banned` scope and patterns.** The grep rules read tracked and new, non-ignored `*.kt`, `*.kts`, `*.java`, `*.xml`, `*.pro`, `*.keep`, `*.yml`, and `*.toml` files outside `docs/` and `.github/`. `@Suppress` also matches `@SuppressLint` and `@SuppressWarnings`; an issue link is any `http(s)://.../issues/<number>`. The test-name rule finds each `@Test` and checks the next `fun` name. The baseline rule rejects any file named `*baseline*.xml` and any `baseline =` or `baseline(` in a build script.
15. **`AppContainer` is empty.** It holds nothing until the stores and alerts exist; `YawtaApplication` creates it in `onCreate`, and the Robolectric test asserts it is there.
16. **Release APK** is `app-release-unsigned.apk` (about 785 KB after R8, against 12.9 MB for debug) because no signing variables are set, as section 10 intends.
17. **Template comment corrected.** `check.sh` said `arch-gen.sh --check` "never writes"; it regenerates in place and fails if anything changed. The comment now says that.
18. **Gate iteration tip.** Piping `mise run check` into `tail` from Git Bash hangs because the Gradle daemon inherits the pipe; recorded in `CLAUDE.md` Gotchas with the other traps above.
