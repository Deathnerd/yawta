# Phase 1 (skeleton-and-gate) -- code-review lane

Verdict: **REQUEST CHANGES** (2 blocking, both small; 9 advisory).

Subject: `phase-1/skeleton-and-gate` at `3097f33`, `git diff main...phase-1/skeleton-and-gate`, 38 files. Read-only review: no gate, Gradle, test, or build was run by this lane. Paths are relative to the repository root.

## What was checked, and how

Verified from primary sources or by direct inspection (not taken from the implementer report):

- Gradle 9.7.1 distribution SHA-256 in `gradle/wrapper/gradle-wrapper.properties:3` equals the value published at services.gradle.org; the committed `gradle-wrapper.jar` hashes to the published 9.7.1 wrapper-jar checksum.
- Both Android CLI pins in `scripts/android-sdk.sh:43-44` equal the `.sha256` files Google publishes next to the binaries. The command-line tools archive pins (`:38-39`) were not re-hashed by this lane (a 150 MB download each); the green local run and the green CI run each passed that check on their own OS.
- All five action SHAs in `.github/workflows/ci.yml` resolve to the tags named in their comments (`gh api repos/<owner>/<repo>/commits/<tag>`). `cache-provider` and `validate-wrappers` are real inputs of `setup-gradle` at the pinned SHA.
- CI: run 48403993702 on the branch head `3097f33` is `success`; 48401530654 (the run the report cites) is `success`; 48400103983 is the failure the report describes.
- Deviation 1 (Gradle 9.7.1): Kover issue 836 ("Gradle 9.8: Configuration.setVisible(boolean) deprecation warning from Kover 0.9.11") is open with a merged fix PR; issue 842 ("Task.getAnt() deprecation warning on Gradle 9.9 from koverVerify") is closed; the latest Kover release is still 0.9.11; 9.7.1 is the newest 9.7 release and the current Gradle is 9.9.3. True, and a Gradle pin is the narrowest lever because `warning.mode=fail` has no per-plugin exemption. Recorded in spec section 10, the version catalog, and `CLAUDE.md`.
- Deviation 2 (detekt as CLI): the 1.23.8 plugin source does call `ReportingExtension.file("detekt")`; 1.23.8 is the newest stable on Maven Central; it is built with Kotlin 2.0.21. True. One claim attached to it is not (finding 2).
- Deviation 6 (`tools:node="remove"`): disassembled the Compose UI artifact on the build's classpath. The only `registerReceiver` call in any AAR dependency besides androidx.core itself is `AndroidComposeView.initializeMediaQueryListeners`, and it passes the constant 2 (`RECEIVER_EXPORTED`). Both merged manifests request zero permissions and the merger log shows the two androidx.core entries rejected. True and narrow today (finding 5 is about tomorrow).
- `.gitattributes`: `git ls-files --eol` shows `i/lf` for every text file, `w/crlf` only for `gradlew.bat`, `-text` for the wrapper jar; `gradlew` and `scripts/*.sh` are mode 100755.
- `scripts/check.sh`: seven steps in the spec order; `set -euo pipefail`; every Gradle call is a subshell whose failure reaches `errexit`; the dirty-tree check is one shared code path after `all` and after a single step and ends in `exit 1`. No step swallows an exit status.
- `scripts/android-sdk.sh`: the license flag is checked before any download; a mismatch dies inside `fetch_verified` before `unzip` or `mv`; a second run decides from local files only. Confirmed in bash that `errexit` still applies to the function on the right of `installed || install`.
- `app/build.gradle.kts`: Kotlin `allWarningsAsErrors`, Lint `warningsAsErrors` + `abortOnError` with no baseline and no `lint.xml`, detekt `maxIssues: 0`, `org.gradle.warning.mode=fail`, build-script warnings as errors; Kover bounds are 85 line (debug) and 95 line / 90 branch (`domain`), exclusion list is three entries; `CheckManifestPermissions` is registered per variant through `onVariants`, takes the merged manifest as `@InputFile` (a missing file fails the task), and rejects an empty name; version and signing inputs match spec section 10.
- LikeC4: `yawta.ui` and `user -> yawta.ui` match the code (`ui` package with the one activity); nothing else is modelled; the generated `yawta.mmd` matches the model.
- No tracked file on the branch contains the local account name. The only non-ASCII text added is inside the stock `gradlew`.

## Findings

### 1. BLOCKING -- the `banned` step does not see file-level, use-site, or qualified suppressions

`scripts/check.sh:44`. The pattern needs `@` immediately before `Suppress` / `Ignore` / `Disabled`. Run against sample lines, the committed regex lets all of these through with no issue link:

- `@file:Suppress("MagicNumber")` -- the broadest form there is; it silences detekt, the Kotlin compiler, and ktlint (`ktlint:standard:...`) for a whole file
- `@kotlin.Suppress("X")`, `@get:Suppress("X")`, `@[Suppress("X")]`
- `@org.junit.Ignore`, `@android.annotation.SuppressLint("NewApi")`

Spec section 10 says the step fails on `@Suppress` and `@Ignore` without an issue link; the planted proof in the implementer report used only the bare `@Suppress("MagicNumber")` form. This is the step every later phase leans on, and the gap is exactly where an agent under pressure would go.

Fix (tested on the same sample lines; it flags every form above, still flags the bare forms, and does not flag `import org.junit.Test`, `@Test`, or an identifier such as `ignoreCase`):

```sh
grep -nHE '@([[:alnum:]_]+:)?\[?([[:alnum:]_.]+\.)?(Ignore|Disabled|Suppress)|assume[A-Z][[:alnum:]]*[[:space:]]*\(|noinspection|tools:ignore' "$f"
```

Then re-plant `@file:Suppress(...)` once to show red.

### 2. BLOCKING -- "newer Kotlin syntax fails detekt, and that is the signal" is not what detekt 1.23.8 does

`CLAUDE.md:101`, `docs/superpowers/specs/2026-12-04-yawta-design.md:257`, `docs/phases/1/reports/implementer.md:44`. All three state that syntax newer than Kotlin 2.0 "fails to parse" and name that as the trigger for moving to detekt 2. The 1.23.8 sources say otherwise: `detekt-parser/.../KtCompiler.kt` builds the PSI file with `KtPsiFactory.createPhysicalFile` and returns it, and there is no `PsiErrorElement` or syntax-error handling anywhere in the main sources of `detekt-parser`, `detekt-core`, `detekt-cli`, `detekt-api`, or `detekt-psi-utils` at that tag. The Kotlin parser recovers from what it cannot read and detekt analyses whatever tree comes back. So the documented tripwire does not exist: a file that uses a `when` guard, multi-dollar interpolation, or a context parameter (all valid for the pinned Kotlin 2.5.0 compiler) may be partly unanalysed with a green `lint` step. I did not run detekt, so which of "silent", "bogus findings", or "a rule crashes" happens is unobserved; none of them is the reliable failure the docs promise. Phase 4 writes the first real Kotlin, so this bites next.

Fix, in the fix commit: have the QA lane plant one post-2.0 construct (for example `when (x) { is String if x.isNotEmpty() -> 1; else -> 0 }`) and run `mise run check -- lint`; reword the three places to the observed behaviour. If it passes silently, either add "confirm detekt reports a planted finding inside a file that uses the newest syntax in the phase" to the Phase 4 premise check, or take the spec's own fallback (the detekt 2 pre-release) then.

### 3. ADVISORY -- `DomainImportRuleTest` cannot fail for the wrong reason, only pass

`app/src/test/kotlin/com/infiniteroomlabs/yawta/domain/DomainImportRuleTest.kt:20-29, 39-45`. Locating the classes through `AppContainer`'s code source is sound (it follows the real output directory, directory or jar, on either variant; the only gate run is debug). But `domain` has no classes yet, so today the test asserts an empty list equals an empty list, and it will keep doing so if the lookup ever stops finding classes (the package moves, `domain` becomes its own module, a bad edit to the filter). The one-time planted violation is the only proof it bites. The ignored name is justified and exact (one full descriptor string, class-file-only annotation).

Fix: commit the proof. Generalise the helper to take a package path and add a positive control that needs no planted code, for example `sad_the_scan_reports_a_class_that_uses_android`: scan `com/infiniteroomlabs/yawta/ui`, assert the list is non-empty and that at least one entry names an Android type. From Phase 4 on, also assert the `domain` list is non-empty. Two smaller holes worth a line in the spec callout: a Java source under `domain` compiles to a different directory and is not scanned, and an Android compile-time constant (`AlarmManager.RTC_WAKEUP`) is inlined and leaves no trace in the class file; a second pass over `import android` lines in `app/src/main/kotlin/**/domain/**` would close both.

### 4. ADVISORY -- `NewerVersionAvailable` is off by default; naming it turns it on

`app/build.gradle.kts:118`. `AndroidGradlePluginVersion` and `GradleDependency` are default-on warnings, so demoting them is the narrow exception the spec callout describes, and the K-22 reasoning holds. `NewerVersionAvailable` is a default-off check; giving it a severity enables it. The local lint cache is consistent with that: `app/build/intermediates/lint-cache/lintAnalyzeDebug/maven-versions/` holds `maven-metadata.xml` fetched from Maven Central for ktlint, detekt, JUnit, and Robolectric and from the plugin portal for the two plugins, so the `lint` step makes a network lookup per dependency on each uncached run. It cannot fail the gate, but it is the opposite of an exception being narrowed. Fix: remove it from the set and correct spec line 258 and `CLAUDE.md` to "two checks"; confirm that the `maven-versions/repo1.maven.org` cache stops appearing.

### 5. ADVISORY -- removing the androidx.core receiver permission trades a build-time fact for a run-time crash nothing can catch

`app/src/main/AndroidManifest.xml:14-19`. The stated reason is true today (see above). The exposure is later: a dependency bump or a new library that calls `ContextCompat.registerReceiver(..., RECEIVER_NOT_EXPORTED)` throws at run time on API 26 to 32 only, and no gate step runs there (Robolectric has only the API 37 framework jar; the comment in the manifest is the whole defence). The permission is signature-level, declared by the app itself, and grants nothing a user would see. Options, for the lead or owner to pick: (a) keep it and add exactly `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` to the allow-list in `CheckManifestPermissions` and to the section 7 table, which is what the library intends; or (b) keep the removal and add a test beside the domain rule that scans the runtime classpath for `registerReceiver` callers so a new one turns the gate red. Recorded with a callout in section 7, as required.

### 6. ADVISORY -- other blind spots in `banned`

`scripts/check.sh`:

- `:45` an "issue link" is any `http(s)://<anything>/issues/<n>`; `// http://x/issues/1` passes. Pin it to this repository: `https://github\.com/InfiniteRoomLabs/yawta/issues/[0-9]+([^[:alnum:]]|$)` (tested). Existence of the issue stays a review matter.
- `:77-80` only baselines are caught. K-09 and the phase goal also rule out suppress files: a `lint.xml` with `severity="ignore"` contains none of the banned tokens, and neither does `ktlint_standard_<rule> = disabled` in `.editorconfig` (outside the glob). Add `(^|/)lint\.xml$` to the file rule and a `= *disabled` rule for `.editorconfig`.
- `:58` the test-name rule only sees `@Test` at the start of a line. `@org.junit.Test` on its own line is invisible (checked with the committed awk program: the untagged method under it is not reported).
- `:54` only `app/src/test` and `app/src/androidTest` are read; `testDebug`, `androidTestDebug`, or a shared test source set would be skipped. `^app/src/[^/]*[tT]est[^/]*/` covers them.
- `:44` `assumeTrue|assumeFalse` misses `assumeThat`, `assumeNotNull`, `assumeNoException` (the fix in finding 1 covers them). For Phase 2, add `@SdkSuppress` and `@RequiresDevice`, which skip instrumented tests.

### 7. ADVISORY -- detekt and ktlint read hardcoded or over-wide paths

Root `build.gradle.kts:61-62`: detekt's input is `app/src/main/kotlin,app/src/test/kotlin`. Phase 2 adds `app/src/androidTest`, which would be unlinted with a green step. Use `app/src`. `build.gradle.kts:35`: the ktlint patterns exclude `build` and `.gradle` only; ktlint does not read `.gitignore`, so a worktree under `.worktrees/` (the convention in `CLAUDE.md`) is formatted-checked as part of the main tree. Add `!.worktrees/**`.

### 8. ADVISORY -- `MainActivityTest` reads its expectation from the resource it tests

`app/src/test/kotlin/com/infiniteroomlabs/yawta/ui/MainActivityTest.kt:22-24`. The expected text comes from `R.string.app_name`, so changing the label to anything still passes. K-14 locks the label to the literal `yawta`; assert `onNodeWithText("yawta")` (a test may hold the spec's literal). The `container` assertion is fine: the cast and the `lateinit` read both fail if the manifest wiring breaks.

### 9. ADVISORY -- small items

- `scripts/check.sh:112-115`: the `arch` step still returns 0 with "skipping" when no `.c4` file exists. That was right for the template; now that the model is a deliverable, deleting it should be red. Make it `exit 1`.
- `scripts/android-sdk.sh:107-109`: `errexit` is off inside `$(fetch_verified ...)`, so a failed `curl` falls through and is reported as "checksum mismatch ... got ''". It fails closed, with the wrong message. Use `curl ... || die "download failed: $url"`.
- `scripts/check.sh:13`: a `gradle.properties` in the Gradle user home outranks the project's. Passing `--warning-mode=fail` on the command line makes the rule independent of the machine.
- `app/build.gradle.kts:89-95`: `keepDebugSymbols` for one prebuilt library exists to avoid a strip warning. Reasonable and commented, but it is an exception that is in neither the section 10 callout nor the report's list of 18.
- `CHANGELOG.md:34` says spec sections 7 and 10 changed; sections 9 and 17 (X-13) did too. `docs/progress.md:10` still says `<toolchain>` "is filled by Phase 1"; fix both at ship.

## Hot spots with no finding

- Hot spot 3 (`android-sdk.sh`): checksum before unpack, idempotent, fails closed on an unknown OS or CPU, a missing variable, or a missing flag; the Windows and Linux branches differ only in paths and file names.
- Hot spot 7 (CI against spec 12.1): triggers, permissions, one job named `check`, per-ref concurrency that cancels only pull request runs, `timeout-minutes`, wrapper validation, uploads under `!cancelled()`, no secrets, no `pull_request_target`. The emulator steps are Phase 2.
- Hot spot 8 (LikeC4) and the `CLAUDE.md` / `README.md` toolchain wording (Appendix A text, verbatim plus the `mise run gradle` note): accurate apart from finding 2.
- Kotlin and Android canon: one activity, `AppContainer` owned by the `Application` with a private setter, strings as resources, KDoc on every public member (and enforced by detekt). There is no state, time, or coroutine code yet to review.
