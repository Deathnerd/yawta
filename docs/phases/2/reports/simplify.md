# Phase 2 (e2e-and-ci) -- simplification lane report

Branch `phase-2/e2e-and-ci` at `bf83f62`, diff `main...phase-2/e2e-and-ci` (16 files), pull request 3. Propose only: no tracked file was changed, nothing was committed, and no Gradle, mise, emulator, test, or build command was run. Evidence is from reading the files and `git diff`. Claims I could not check without running something are marked "not verified".

## Verdict

There is little to cut. The `e2e` step is about 40 lines and each branch of it is a stated deliverable; the workflow gained two steps and neither repeats the gate; the one instrumented test makes three checks and each catches something the others do not (item 8). The two Phase 1 recommendations this lane made (one `cd` to the repository root, the `banned_report` helper) are in place and the new code uses both. What is left is one wrong pointer in a comment (item 1), one pair of gotchas that describe the same symptom (item 2), and three optional tidy-ups in comments and docs (items 3 to 5). Everything else I considered is under DO-NOT-APPLY with the reason.

## APPLY-RECOMMENDED

1. **`app/src/androidTest/kotlin/com/infiniteroomlabs/yawta/ui/ColdStartTest.kt:62` -- the comment points at the wrong spec section.**

   Before:
   ```kotlin
   * in front, and the Gradle managed device keeps it in the snapshot it
   * boots from (spec section 12.1). The dialog covers every window, so the
   ```
   After:
   ```kotlin
   * in front, and the Gradle managed device keeps it in the snapshot it
   * boots from (spec section 10). The dialog covers every window, so the
   ```
   The dialog is described in the section 10 callout of 2026-12-10 (the bullet that starts "The System UI dialog"); section 12.1 only says, with a pointer back to section 10, that the runner's snapshot did not have it. Behavior-preserving because it is a comment. Risk: **none**. QA: `mise run check -- fmt` (seconds) is enough.

2. **`CLAUDE.md:107` and `CLAUDE.md:120` -- one gotcha for the `sun.misc.Unsafe` warnings instead of two.** Both entries describe the same symptom with the same conclusion, thirteen entries apart, in a file that is loaded into every session.

   Before (line 107, and line 120 added by this phase):
   ```
   - On JDK 25, ktlint and detekt print `sun.misc.Unsafe` "terminally deprecated" warnings from the Kotlin compiler they embed. They come from the tools' internals, fail nothing, and are left visible rather than silenced.
   ...
   - The managed device test task prints JDK 25 `sun.misc.Unsafe` warnings from the protobuf library the Android test runner (UTP) uses. Like the ktlint and detekt ones, they come from a tool's internals, fail nothing, and stay visible.
   ```
   After (line 107 replaced, line 120 deleted):
   ```
   - On JDK 25, ktlint and detekt print `sun.misc.Unsafe` "terminally deprecated" warnings from the Kotlin compiler they embed, and the managed device test task prints them from the protobuf library the Android test runner (UTP) uses. They come from the tools' internals, fail nothing, and are left visible rather than silenced.
   ```
   Behavior-preserving because it is documentation and no fact is dropped; the GOAL deliverable "Gotchas gains every trap hit" still holds. Risk: **none**. QA: nothing to run (no gate step reads `CLAUDE.md`).

## OPTIONAL

3. **`ColdStartTest.kt:34` -- delete the KDoc line that restates the test's name.**

   Before:
   ```kotlin
   /** The launcher entry carries the label, and a cold start through it shows the label on screen. */
   @Test
   fun happy_a_cold_start_shows_the_launcher_label() =
   ```
   After: the same without the KDoc line. The exemplar (`app/src/test/kotlin/com/infiniteroomlabs/yawta/ui/MainActivityTest.kt:20-21`) has none, and `config/detekt/detekt.yml:13-15` says the three KDoc rules keep detekt's default excludes, which cover `androidTest`. The class KDoc (lines 19-27) and the one on the `compose` rule (line 30, which says why the rule is the empty one) carry information and stay. Behavior-preserving because it is a comment. Risk: **none**, provided the detekt exclude really covers `androidTest` (read from the configuration comment and the Phase 1 report, not run). QA: `mise run check -- fmt` and `mise run check -- lint`, about 12 seconds together by the implementer's step times.

4. **`CLAUDE.md:70` -- delete the `mise run check -- e2e` line from the Commands block.**

   Before:
   ```
   mise run check                        # the gate: fmt lint banned test cover build e2e arch; fails on a dirty tree
   mise run check -- e2e                 # instrumented tests: on a device adb lists, else on the managed device api37
   mise run gradle -- cleanManagedDevices  # delete the managed device; the next e2e run makes it and its boot snapshot again
   mise run check -- <step>              # one gate step
   ```
   After: the same without the second line. It is the `<step>` line two below it with one value filled in, and its comment repeats `CLAUDE.md:10` and the gotcha at `CLAUDE.md:114`. The GOAL deliverable for the Commands block (name the eight steps) is met by the first line. The `cleanManagedDevices` line stays: it is a command nobody would guess. Risk: **none**. QA: nothing to run.

5. **Spec section 12.1 (`docs/superpowers/specs/2026-12-04-yawta-design.md:364` and `:371`) -- fold the `aosp_atd` correction into the sentence it corrects.** Both callouts were written on this branch (commits `1a8fce4` and `75a1b3f`), so today a reader meets "There is no `aosp_atd` image for API 37" and "it is the smallest", and learns seven lines later that the first is wrong; the second can no longer be claimed either without comparing sizes (not verified). The Phase 1 callouts set the precedent of correcting in place ("corrected by the Phase 1 review gate").

   In line 364, replace:
   ```
   There is no `aosp_atd` image for API 37. The gate uses the `default` image: it is the smallest and carries no Google services, which this app never uses.
   ```
   with:
   ```
   An `aosp_atd` image exists too, in its own index (`sys-img/aosp_atd/sys-img2-3.xml`): `system-images;android-37.0;aosp_atd;x86_64`, revision 1, stable channel (corrected during the Phase 2 implementation; the premise check had read only the `default` index). The gate uses the `default` image: it carries no Google services, which this app never uses, and it keeps SystemUI and Launcher3QuickStep, which the managed devices page lists among what ATD images remove and which E2E-05 and E2E-06 need for the notification shade.
   ```
   and delete the bullet at line 371 ("Correction to the callout above: ..."). No fact is lost; `CHANGELOG.md:37` and item 1 of the implementer's discrepancy list still read correctly. Risk: **none** for the gate; it is a wording decision for the lead, because it edits a dated callout. QA: nothing to run.

## DO-NOT-APPLY (considered and rejected)

6. **A shared helper for the two "matching lines without an issue link" loops in `run_banned`** (`scripts/check.sh:80-84` and `:128-132`). The loops differ only in the file filter, the pattern, and `-i`. A helper `without_link <grep options and pattern>` that reads file names from stdin turns each into one line. Rejected on the count: it removes eight lines and adds nine (seven of code, two of comment), so it is a wash today. Worth doing when a third rule needs "a link on the same line"; the shape is then `printf '%s\n' "$files" | without_link -E '<pattern>'`, with `issue_link` visible through bash's dynamic scoping exactly as `failed` already is in `banned_report`.

7. **Drop the `ANDROID_HOME` guard in `run_e2e`** (`scripts/check.sh:203-206`) because `scripts/android-sdk.sh:75` makes the same check a few lines later. It would need the SDK script to run before `sdk_dir`, and the message would change from "run the gate as 'mise run check'" to "run this as 'mise run sdk'", which is the wrong advice for someone running the gate. Observable output on a failure path: not a simplification.

8. **Remove one of the three checks in `ColdStartTest`** (`ColdStartTest.kt:41-43`, `:53`, `:54-55`). Each looks redundant and is not:
   - The package-manager assertion (`loadLabel`, lines 41-43) is the only check of the launcher label itself (spec K-14). The screen happens to show the same string today, so the implementer's label plant would still go red without it, but that stops being true when the Phase 4 screen replaces the app-name text.
   - `waitForAppToBeVisible` (line 53) is what ties the next line to this app: `onElement { textAsString() == LABEL }` searches every window, and on a connected phone a home-screen icon labelled `yawta` would satisfy it with the app not in front.
   - The UiAutomator read and the Compose read (lines 54-55) look at two different trees, and "Compose UI test plus UiAutomator" is the deliverable's wording and the pattern the nine end-to-end cases will copy.

9. **Inline `sdk_dir` or drop `cygpath`** (`scripts/check.sh:184-188`). Inlining a one-use function saves two lines and loses the place its comment hangs on. Calling `"$ANDROID_HOME/platform-tools/adb"` with the Windows path directly may well work in Git Bash (not verified), but `scripts/android-sdk.sh:82` converts the same variable the same way, and matching the exemplar is worth more than three lines.

10. **Drop the check-only call `bash scripts/android-sdk.sh` from `run_e2e`** (`scripts/check.sh:211`) because CI runs `mise run sdk` two steps earlier. In CI it is a repeat that costs well under a second and needs no network; locally it is the only thing that turns "the emulator package is missing" into the command that installs it, instead of a Gradle error.

11. **Drop the `emulator -accel-check` branch** (`scripts/check.sh:219-225`) and let the managed device task fail by itself. The deliverable is a failure "with a message that says what is missing" (K-18), and the implementer's first CI run shows this branch producing it.

12. **Replace `--rerun` on the two test tasks** (`scripts/check.sh:216`, `:226`) with `outputs.upToDateWhen { false }` in the build script. More lines, in a file whose hash is the managed device cache key, and it would also change runs made by hand through `mise run gradle`.

13. **Derive `run_step`'s dispatch, the `#USAGE` help, and the `mise.toml` description from the `steps` array** (`scripts/check.sh:2`, `:247-264`, `mise.toml:35`). Phase 1 item 7 rejected this while `e2e` was still to come; adding it touched one line in each place, and the roadmap adds no further step.

14. **Say the eight steps and what `e2e` needs in one document and link to it from the others** (`CLAUDE.md:10`, `AGENTS.md:24`, `README.md:24-25`, `TESTING.md:3`). The three sentences are near copies, but the GOAL deliverable names each of these files, they have different readers (agents of two harnesses, outside contributors), and each is one or two sentences.

15. **Trim the Phase 2 gotchas that repeat a comment at the code site** (`CLAUDE.md:116` and `ColdStartTest.kt:47-50` on `startApp`; `CLAUDE.md:119` and `app/build.gradle.kts:135-139` on `testedAbi`; `CLAUDE.md:115` and `ColdStartTest.kt:58-65` on the System UI dialog). Applied the test Phase 1 item 19 suggested ("would a future agent see a symptom or take a wrong action without this line"): all three pass. The next end-to-end test will reach for `startApp`, will see the `testedAbi` warning, and will meet the dialog, and the code comment is in a file that agent has no reason to open first. Item 2 above is the one pair that fails the test.

16. **Remove managed device settings that may equal a default**: `require64Bit = true` (`app/build.gradle.kts:131`) probably changes nothing for API 37, where the plugin picks `x86_64` on an x86 host anyway (from memory of the plugin; not verified). Rejected: the spec section 10 callout lists the six settings as built, an explicit line survives a default changing, and any edit to this file empties the managed device cache.

17. **Drop `androidTestImplementation(platform(libs.androidx.compose.bom))` or the explicit `androidx.test:runner`** (`app/build.gradle.kts:189-190`). The platform line mirrors `testImplementation` at line 181 and the pattern in the Compose documentation; whether `androidTest` would inherit the constraint from `implementation` is not verified. The runner comes in transitively through Compose's test library, but the build names its class (`testInstrumentationRunner`, line 66), so its version should be pinned in the catalog, not chosen by another library.

18. **Merge the two Android caches in `.github/workflows/ci.yml:56-71` into one step.** They have different keys on purpose: with one key, every build-script edit would re-upload the SDK (about 1.5 GB compressed) along with the device.

19. **Replace the three-line KVM step** (`.github/workflows/ci.yml:76-80`) with an action. It would add a third-party action to pin and audit in exchange for three lines that the GitHub changelog entry publishes verbatim.

20. **Drop the command-line tools download from `scripts/android-sdk.sh`** (Phase 1 item 9, which said Phase 2 was the place to decide). Still nothing in the repository starts anything under `cmdline-tools/`: the `e2e` step calls `platform-tools/adb` and `emulator/emulator`, and packages are installed by the pinned Android CLI. Whether the Android Gradle plugin's managed device setup looks for the package is not verified, the spec section 10 still names it, and removing it changes what the SDK script verifies. Unchanged: do not apply without a decision in the spec.

## Left alone because it is already minimal

- `scripts/android-sdk.sh`: the phase added two array entries and comments. The install, verify, and no-op logic handled the new packages without a code change, which is the best outcome for a script like this. The header's item 4 and the comment over `sdk_packages` each say something the other does not (why there is no digest; why this emulator and this image).
- `scripts/check.sh`, `run_e2e`: one early return for the connected branch, one failure branch, one managed device branch. It reuses `gradle()`, so the warning mode and the configuration cache guard come for free. Two micro-variants (`grep -m 1` for `grep | head -n 1` at line 225; letting `echo` join `$devices` at line 215) save nothing worth a re-test.
- `scripts/check.sh`, `banned` rule 1: `SdkSuppress` has to be its own alternative. The existing `Suppress` alternative does not match it, because the name must start right after the `@`, target, or qualifier.
- `.github/workflows/ci.yml`: one pin line, one cache, one KVM step, two upload paths. No step repeats what the gate does, and the comments say why (no restore key, read-only test runs, where the timeout comes from).
- `gradle/libs.versions.toml`, `mise.toml`, `TESTING.md`, `AGENTS.md`, `README.md`: each change is the minimum the deliverable asks for.
- `ColdStartTest`'s helper `letTheSystemGoOn`: one use today. `CLAUDE.md:115` says every later end-to-end test needs it, so the second test (Phase 4, E2E-01) should move it to a shared file then; moving it now would be an abstraction with one caller.
- Comments across the scope: apart from items 1 and 3, they carry a reason, a spec id, or what was observed. Keep them.

## Outside this lane (for the lead and the code-review lane)

- `docs/progress.md:7`, `:11`, and `:24` still say seven steps, that `<gate-steps>` is the only placeholder left, and that Phase 2 is not started. That is the lead's Ship step, listed here only so it is not missed: line 11 becomes false at the merge.
- `.github/workflows/ci.yml:71`: the managed device cache key hashes all of `app/build.gradle.kts` and `gradle/libs.versions.toml`. Nearly every later phase edits one of them, so the first run of most pull requests will miss the cache, spend about 70 seconds in `api37Setup`, and store another entry of about 1 GB. That is correct and simple, and the implementer's second CI run already shows it; narrowing the key would need the device definition in a file of its own or a step that computes the key, which is more machinery, not less. Worth knowing when the repository's cache quota fills.
- The gate-step table in spec section 10 (`docs/superpowers/specs/2026-12-04-yawta-design.md:288`) lists the `banned` forms as they were planned; the Phase 1 and Phase 2 forms are only in the callouts above it. Consistent with how Phase 1 left it; a reader of the table alone gets an incomplete list.
