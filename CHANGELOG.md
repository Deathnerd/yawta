# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added

- Draft yawta design spec (`docs/superpowers/specs/2026-12-04-yawta-design.md`): behaviour, plan file format, Android integration, test strategy, CI/CD, phase roadmap, and open decisions; input for `/new-goal-loop`, nothing locked
- Draft spec and plan format: tracked values per item (`track`: weight, speed, incline, heart rate, or any field the plan defines) with carry-forward from the last session, and a Log screen (F-20, F-21, V-09)
- Reference files in `docs/reference/`: plan file JSON Schema, a synthetic sample plan, and the web reference page rendered from it

- `GOAL.md` (the phase treadmill, Phase 1 live, approved 12-phase roadmap), the five review-gate work orders in `docs/phases/_templates/`, and the phase ledger in `docs/progress.md`
- `mise run redact` task for the public-repo hygiene check, so it runs the same way on Windows and Linux
- `.gitattributes`: every text file is LF in the index and the working tree on every OS (CRLF only for `.bat` and `.cmd`), and images, fonts, archives, and jars are binary; the index was renormalized and `scripts/arch-gen.sh` strips the carriage returns LikeC4 writes on Windows, so a gate run on Windows no longer dirties `docs/architecture/` (spec R-13)
- Pinned JDK (Temurin 25 LTS) in `mise.toml`, and `ANDROID_HOME` and `ANDROID_USER_HOME` pointing at gitignored directories inside the repository (`ANDROID_SDK_ROOT` is unset, so a CI runner's preinstalled SDK cannot take over)
- `mise run sdk` (`scripts/android-sdk.sh`): installs the Android command-line tools and the Android CLI after checking their pinned SHA-256, then the pinned platform, build tools, and platform tools; installing anything needs `--accept-licenses`, and a second run changes nothing
- Gradle build: the committed wrapper (Gradle 9.9.3, distribution checked by SHA-256), the version catalog `gradle/libs.versions.toml`, configuration cache on, Gradle deprecations and build-script warnings fail the build, and repositories limited to Google's Maven and Maven Central (plus the Gradle plugin portal for plugins)
- Module `app` (`com.infiniteroomlabs.yawta`, launcher label `yawta`, minSdk 26, compile and target API 37): `MainActivity` shows the app name with Jetpack Compose, `YawtaApplication` owns the `AppContainer`, an adaptive launcher icon with a monochrome layer, version inputs (`yawta.versionName`, `yawta.versionCode`, `yawta.commit`), signing inputs from the `YAWTA_*` environment variables (the release APK is unsigned without them), and a minified release build; the merged manifest requests no platform permission, keeps androidx.core's own signature permission, and exports only the launcher activity (androidx.profileinstaller's exported receiver is removed from it)
- Tests: the rule that `domain` uses neither `android.*` nor `androidx.*`, read from the compiled classes and from the sources (an inlined Android constant leaves no trace in a class file), with a control that both scans report the Android types `ui` uses; and a Robolectric test that the app shows the literal launcher label `yawta`; Robolectric runs offline against a framework jar Gradle resolves from the version catalog
- Kover coverage floors (the whole app without composables and generated code at 85 percent of lines; `domain` at 95 percent of lines and 90 percent of branches) and a check of every variant's merged manifest against spec section 7: permission requests outside its table, permission declarations other than androidx.core's signature permission, and exported components other than the launcher activity
- ktlint 1.8.0 and detekt 1.23.8 as Gradle tasks (`ktlintCheck`, `ktlintFormat`, `detekt`), configured by `.editorconfig` and `config/detekt/detekt.yml`
- `yawta.ui` in the architecture model, used by `user`
- The gate in `scripts/check.sh`, in order: `fmt` (ktlint), `lint` (detekt over all of `app/src`, then Android Lint for debug and release, printing every Lint report when it fails), `banned` (silenced tests and suppressions in any annotation form or `assume*` call without a link to an issue of this repository on the same line, test names without a taxonomy tag in any test source set, lint or detekt baselines, a `lint.xml`, and ktlint rules disabled in an `.editorconfig`), `test`, `cover` (the only step that applies Kover, and the only one that tolerates deprecations: exactly Kover's two known ones), `build` (debug and minified release APKs, then the merged-manifest check), and `arch` (fails when there is no model); each also runs alone as `mise run check -- <step>`, every other Gradle call passes `--warning-mode=fail` on its command line, and a failed Gradle step drops the configuration cache so a rerun configures again
- `mise run gradle -- <tasks>`: the committed wrapper with the pinned toolchain, for any Gradle task outside the gate (such as `ktlintFormat`)

### Changed

- `mise run check` fails on a dirty tree instead of printing a banner and passing
- CI job `check`: checks out without persisting the token, installs the pinned Android SDK (`mise run sdk -- --accept-licenses`, cached), sets up Gradle with caching and wrapper validation, cancels superseded pull request runs, times out after 45 minutes, and uploads the test, coverage, lint, and detekt reports and the debug APK even when the gate fails; every action stays pinned to a full commit SHA
- `.gitignore` and `.claudeignore` cover signing key files (`*.jks`, `*.keystore`, `*.p12`); `.claudeignore` also covers `.env*`, `fnox.toml`, and `mise.local.toml`
- `CLAUDE.md` and `README.md` describe the toolchain (their `<toolchain>` placeholders are gone) and the first-run `mise run sdk -- --accept-licenses`; `CLAUDE.md` gains the gotchas Phase 1 and its review gate hit
- Design spec sections 7, 9, 10, and 17 record what Phase 1 found: Gradle 9.9.3, because 9.7.1 is inside ten published Gradle security advisories fixed by 9.9.2, with Kover 0.9.11 applied only in the `cover` step because it calls APIs Gradle 9.8 and 9.9 deprecate; detekt as its CLI because its Gradle plugin does too, and the fact that it passes Kotlin syntax newer than 2.0 silently; Android Lint's "newer version available" checks informational; the pinned Android CLI in place of the deprecated `sdkmanager`, with the residual trust in it; androidx.core's signature permission kept and allowed in the section 7 table; androidx.profileinstaller's exported receiver removed; the two halves of the domain import rule; the `banned` forms; and Android 17 (API 37) as the latest stable platform (X-13)
- Design spec locked by the planning session: open decisions settled (application id `com.infiniteroomlabs.yawta`, launcher label `yawta`, backup on, reminders off until asked, no update bot, agent-run merges and releases), the two largest draft phases split, a ledger of external facts with their verification status added (section 17), and the share-intent filter widened to the MIME types file managers actually send
- Repository moved to `InfiniteRoomLabs/yawta`; the README clone URL and the plan schema `$id` follow
- `CLAUDE.md` now describes the running treadmill (shipping rules, attended steps, private-data rule, new gotchas including the Windows line-ending trap in the arch step) instead of the template's first-run steps
- Cut the repository from `InfiniteRoomLabs/template-repo`: project name, description, and clone URL filled in; the LikeC4 model reduced to the `user` actor and the `yawta` system; the template's own changelog history and its "Using this template" README section removed. The toolchain and gate-step placeholders stay until Phase 1 makes them true
