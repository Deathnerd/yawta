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
- Pinned JDK (Temurin 25 LTS) in `mise.toml`, and `ANDROID_HOME` and `ANDROID_USER_HOME` pointing at gitignored directories inside the repository
- `mise run sdk` (`scripts/android-sdk.sh`): installs the Android command-line tools and the Android CLI after checking their pinned SHA-256, then the pinned platform, build tools, and platform tools; installing anything needs `--accept-licenses`, and a second run changes nothing

### Changed

- Design spec locked by the planning session: open decisions settled (application id `com.infiniteroomlabs.yawta`, launcher label `yawta`, backup on, reminders off until asked, no update bot, agent-run merges and releases), the two largest draft phases split, a ledger of external facts with their verification status added (section 17), and the share-intent filter widened to the MIME types file managers actually send
- Repository moved to `InfiniteRoomLabs/yawta`; the README clone URL and the plan schema `$id` follow
- `CLAUDE.md` now describes the running treadmill (shipping rules, attended steps, private-data rule, new gotchas including the Windows line-ending trap in the arch step) instead of the template's first-run steps
- Cut the repository from `InfiniteRoomLabs/template-repo`: project name, description, and clone URL filled in; the LikeC4 model reduced to the `user` actor and the `yawta` system; the template's own changelog history and its "Using this template" README section removed. The toolchain and gate-step placeholders stay until Phase 1 makes them true
