# Phase 1 (skeleton-and-gate) -- simplification lane report

Branch `phase-1/skeleton-and-gate` at `8f21540`, diff `main...phase-1/skeleton-and-gate` (38 files). Propose only: no tracked file was changed, nothing was committed, and no Gradle, mise, test, or build command was run. Evidence is from reading the files, `git`, and one read-only look at `default-detekt-config.yml` inside the cached `detekt-core-1.23.8.jar`. Claims I could not check without running the build are marked "not verified".

## Verdict

There is little to cut. The build and gate are close to the minimum the spec and the pinned toolchain allow, and almost every comment carries a reason or a source. Two changes are worth making before ten phases copy the pattern (items 1 and 2); two more are optional tidy-ups (items 3 and 4). Everything else I looked at is listed under DO-NOT-APPLY with the reason, so the lead does not re-derive it.

## APPLY-RECOMMENDED

1. **`scripts/check.sh:6-7, 13, 30, 42, 54, 76, 117-118, 153` -- change to the repository root once instead of in eight subshells.** This phase added five `(cd "$repo_root" && ...)` wrappers to the three the template had; in `run_banned` they sit inside `$(...)` around a pipe into a `while` loop, which is the hardest part of the script to read, and the Phase 2 `e2e` step and any later `banned` rule will copy whichever form is here.

   Before:
   ```bash
   repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
   step="${usage_step:-all}"
   ...
   gradle() {
     (cd "$repo_root" && ./gradlew --console=plain "$@")
   }
   ...
   hits=$(cd "$repo_root" && printf '%s\n' "$files" | while IFS= read -r f; do
   ...
   dirty=$(cd "$repo_root" && git status --porcelain)
   ```
   After:
   ```bash
   repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
   cd "$repo_root"
   step="${usage_step:-all}"
   ...
   gradle() {
     ./gradlew --console=plain "$@"
   }
   ...
   hits=$(printf '%s\n' "$files" | while IFS= read -r f; do
   ...
   dirty=$(git status --porcelain)
   ```
   Behavior-preserving because: every wrapped command already ran from the repository root; `cd X && a | b` groups as `cd X && (a | b)`, so dropping the prefix leaves each pipeline and its `pipefail` status as it is; nothing in the script reads the caller's directory (the only argument is a step name); `scripts/gradle.sh:11` and `scripts/arch-gen.sh:13` already do exactly this. `"$repo_root/scripts/arch-gen.sh"` and `ls "$repo_root"/docs/architecture/*.c4` can stay as written. Risk: **low**. A slip fails loudly (syntax error, or `./gradlew` not found), never as a silent green, and the QA lane's gate run covers it.

2. **`scripts/android-sdk.sh:35` and `:41` -- delete the two comments that repeat the pinned values on the lines below them.**

   Before:
   ```bash
   # Command-line tools 24.0 (build 17093898).
   cmdline_tools_version=24.0
   cmdline_tools_build=17093898
   ...
   # Android CLI 1.1.17123800.
   android_cli_version=1.1.17123800
   ```
   After: the same lines without the two comments.

   Behavior-preserving because they are comments. They restate the code, and they are a third place to edit on every pin bump that no check reads, so they will go stale. The header's "Bumping a pin" block (lines 24-30) and the package comment at lines 46-48 carry real information and stay. Risk: **none**.

## OPTIONAL

3. **`scripts/check.sh:47-51, 69-73, 82-86` -- one helper for the three identical "print the hits and mark the step failed" blocks in `run_banned`.**

   Before (three times, with different headlines):
   ```bash
   if [ -n "$hits" ]; then
     echo "banned: silenced test or suppression without an issue link on the same line:"
     echo "$hits"
     failed=1
   fi
   ```
   After:
   ```bash
   # banned_report <headline> <hits>: prints the hits and marks the step failed.
   banned_report() {
     [ -n "$2" ] || return 0
     echo "banned: $1:"
     echo "$2"
     failed=1
   }
   ...
   banned_report "silenced test or suppression without an issue link on the same line" "$hits"
   ```
   Behavior-preserving because the output is byte-identical and `failed` is a `local` of `run_banned`, which bash scopes dynamically, so the helper's assignment sets the caller's variable. Saves six lines now; each later `banned` rule adds one line instead of five. Risk: **low**. Worth it only if more `banned` rules are expected (the spec's "time enters only through injected providers" is a likely one).

4. **`app/src/test/kotlin/com/infiniteroomlabs/yawta/domain/DomainImportRuleTest.kt:25, 102-103, 108` -- inline the one-use wrapper `namesAndroidType`.**

   Before:
   ```kotlin
   .filter { namesAndroidType(it) && it !in COMPILER_INSERTED }
   ...
   /** True for an internal class name or a descriptor that names an Android type. */
   private fun namesAndroidType(entry: String): Boolean = ANDROID_TYPE.containsMatchIn(entry)
   ...
   val ANDROID_TYPE = Regex("""(^|[L\[(;])androidx?/""")
   ```
   After:
   ```kotlin
   .filter { ANDROID_TYPE.containsMatchIn(it) && it !in COMPILER_INSERTED }
   ...
   // Matches an internal class name or a descriptor that names an Android type.
   val ANDROID_TYPE = Regex("""(^|[L\[(;])androidx?/""")
   ```
   Behavior-preserving because it is the same expression with the comment moved to the regex it describes. Saves three lines. Risk: **none** beyond ktlint formatting, which the `fmt` step checks.

## DO-NOT-APPLY (considered and rejected)

5. **Inline `[tasks.gradle]` as `run = "./gradlew"` and delete `scripts/gradle.sh`** (`mise.toml:38-40`, `scripts/gradle.sh`). It is the one mise task whose script only forwards. Rejected: GOAL deliverable and spec R-14 set "one task per script"; an inline `run` string goes through mise's Windows shell, where `./gradlew` is not known to start (not verified, and not verifiable without running); the script's `#USAGE` line is the task's help text. Twelve lines is the cost of staying uniform.

6. **Make `check.sh` call `scripts/gradle.sh` instead of its own `gradle()`** (`scripts/check.sh:12-14`). Rejected: scripts cannot start each other directly on Windows (the `usage` shebang, `CLAUDE.md` Gotchas), and the duplication is one line that differs by `--console=plain`.

7. **Derive `run_step`'s dispatch from the `steps` array** (`scripts/check.sh:128-144`). It would remove one of the edit sites for a new step. Rejected: it is the template's shape, only `e2e` is still to be added, and a correct version (a loop with an `if`, so `set -e` still applies to the step) saves three lines.

8. **Stop `lintVitalRelease` running inside `assembleRelease`** (`app/build.gradle.kts:113`, `checkReleaseBuilds`). This is the one place the gate does the same kind of work twice: the `lint` step runs the full `lintRelease`, then the `build` step runs the vital subset again (visible in the implementer's gate tail). Rejected under the hard constraint: `mise run check -- build` alone would catch less. Recorded so nobody re-derives it; the cost is one extra release Lint analysis per gate run.

9. **Drop the command-line tools download from `scripts/android-sdk.sh`** (lines 35-39, 113-118, 139-147, 160, 176). Nothing in the script or the Phase 1 gate launches anything from `cmdline-tools/`; packages are installed by calling the pinned Android CLI directly (line 180). Rejected: spec section 10 and the GOAL deliverable name it, and removing it changes what the SDK script verifies. Phase 2 (emulator, system image) is the place to decide whether anything uses it.

10. **Collapse the per-OS branch in `scripts/android-sdk.sh:73-89`** into derived names plus indirect expansion for the checksums. Rejected: saves about eight lines and makes a pin bump harder to grep; the explicit pairs are the point.

11. **Replace the file loops in `run_banned` with `git grep --untracked`** (`scripts/check.sh:29-33, 42-46, 78-80`). Rejected: a different regex engine and file-selection path for a gate rule, equivalent only on inspection, for about eight lines.

12. **Shorten `DomainImportRuleTest`'s constant-pool reader** (lines 58-100). Considered: a regex over the raw bytes (loses the entry-start anchor, so it matches more than today), a source scan (weaker; the spec section 9 callout records that the rule reads compiled classes), `java.lang.classfile` (not on the Android unit-test compile classpath; not verified), and ASM (a new dependency). All change what the rule catches or break a constraint. The 40 lines stay.

13. **Shorten the Robolectric offline wiring** (`app/build.gradle.kts:141-181`). A plain `systemProperty` with an absolute path would make the path a task input and break cache relocation; moving the input declaration onto the argument provider with `@InputDirectory` saves four lines and needs a gate run to prove cache behavior. The current form is the cache-correct one and scales to more than one framework jar.

14. **Shorten the manifest check** (`app/build.gradle.kts:233-323`). Considered: a regex instead of the DOM parser (less robust, and it is a security check); dropping the `INTERNET` branch because `INTERNET` is also outside the allow-list (it only changes the message, and the dedicated message cites spec C-2); dropping the aggregate task and naming the two variant tasks in `check.sh` (a new build type would then go unchecked); moving the class to `buildSrc` (more build structure, not less). The report file is what gives the task an output and up-to-date checks. It is about as long as the job needs.

15. **Remove settings that equal a default**: `build.maxIssues: 0` and `config.validation: true` in `config/detekt/detekt.yml:5-9` (both are the 1.23.8 defaults; verified in the jar), `abortOnError = true` and `checkReleaseBuilds = true` in `app/build.gradle.kts:112-113` (defaults as I remember them; not verified). Rejected: the spec names `maxIssues: 0` and `abortOnError` literally, and an explicit line survives a default changing upstream. `warningsAsErrors: true` is not a default and is load-bearing.

16. **Drop `jvmTarget = JvmTarget.JVM_17`** (`app/build.gradle.kts:125`) on the theory that built-in Kotlin follows `compileOptions.targetCompatibility`. Not verified, saves two lines, and the explicit pair is harmless. `jvmToolchain(17)` is not an option: it would need a second JDK.

17. **Merge the four `upload-artifact` steps** (`.github/workflows/ci.yml:55-90`). Rejected: it changes artifact names, and a separately downloadable debug APK is useful. No CI step repeats what the gate does.

18. **Drop `koverXmlReportDebug` from the `cover` step** (`scripts/check.sh:102`). Nothing in the repository reads the XML report. Rejected: it changes the uploaded coverage artifact, and the spec says "verify and report".

19. **Prune `CLAUDE.md` Gotchas that repeat a comment at the code site** (the LikeC4 CRLF, `ANDROID_SDK_ROOT`, and Robolectric offline entries describe traps the code already closes and explains in place). Rejected for this phase: the GOAL deliverable is "Gotchas gains every trap hit". Thirteen entries per phase will not scale in a file loaded into every session; a later docs pass could apply the test "would a future agent see a symptom or take a wrong action without this line".

20. **`YawtaApplication.container` as `by lazy`** (`YawtaApplication.kt:8-14`) to drop `lateinit` and its uncovered line. Rejected: it changes when the container is built, and receivers in later phases may rely on it existing after `onCreate`.

21. **A helper for `ktlintCheck` and `ktlintFormat`** (`build.gradle.kts:37-51`). Two tasks share two lines; a helper would be longer than the duplication.

22. **Template-inherited duplication, not from this phase**: the `pnpm dlx ... likec4@...` command is written five times (`mise.toml:52, 56, 64`, `scripts/check.sh:116`, `scripts/arch-gen.sh:17`) and the LikeC4 version a second and third time as the `:-1.59.2` fallback in the two scripts. Fix it in `InfiniteRoomLabs/template-repo`, not here.

## Left alone because it is already minimal

- `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `.editorconfig`, `.gitignore`: nothing is set twice. `org.gradle.kotlin.dsl.allWarningsAsErrors` (build scripts) and `kotlin { allWarningsAsErrors }` (app sources) cover different code. The compile SDK and Build Tools versions appear in both `scripts/android-sdk.sh` and `app/build.gradle.kts` by necessity, and each side's comment points at the other.
- `.gitattributes`: the binary rules for fonts and images match no file yet, but spec R-13 asks for them.
- `mise.toml`: the phase's additions are three `[env]` values and two tasks, each with a reason.
- `build.gradle.kts` `toolClasspath`: the four attributes are what select ktlint's self-contained jar; not reducible without a plugin.
- The version and signing input validation at the top of `app/build.gradle.kts`: it guards a value that is pasted into generated Java source and keeps secrets all-or-none.
- `AppContainer` (empty), the manifest's explicit `allowBackup` and `supportsRtl`, `MainActivity`, `MainActivityTest`: each is a named deliverable or what Lint asks for.
- Comments across the scope: apart from item 2, they carry a reason, a spec id, or an upstream issue. Keep them.

## Outside this lane (for the lead and the code-review lane)

- `scripts/check.sh:54` and `:78`: `printf ... | grep -E ... | while ...` inside `hits=$(...)` under `set -euo pipefail`. If the `grep` selects nothing (no test `.kt` file, or no `.kts` file), the pipeline status is 1, the assignment fails, and the step exits 1 with no message after "== banned ==". Latent today (both sets are non-empty); `|| true` on those `grep`s would close it.
- `build.gradle.kts:62`: detekt's `--input` names `app/src/main/kotlin` and `app/src/test/kotlin` only. Phase 2's `androidTest` sources are not analysed until it is added. Related decision: `config/detekt/detekt.yml:16, 19, 22` set `excludes: ['**/test/**']` on the three KDoc rules, which replaces detekt's default list (eight globs, `**/androidTest/**` among them; read from the 1.23.8 jar). On today's inputs the two lists select the same files, so deleting the three lines would be a no-op now, but in Phase 2 the explicit list requires KDoc on public `androidTest` classes and the default would not. I did not propose it because it decides what the `lint` step catches; pick one on purpose.
- `DomainImportRuleTest.kt:39-55`: the directory branch and the jar branch cannot both run, so one is unexercised. `app/build` holds the main classes in both forms and I could not tell which the unit-test classpath uses without running Gradle.
