# yawta

Native Android companion for a weekly workout plan: today's session, set tracking, timers, and session reminders.

MIT licensed. Built by [Infinite Room Labs](https://github.com/InfiniteRoomLabs).

## Install / run

```sh
git clone https://github.com/InfiniteRoomLabs/yawta.git
cd yawta
mise install
mise run sdk -- --accept-licenses   # the pinned Android SDK; the flag accepts the Android SDK license terms
mise run check
```

## Architecture

The architecture is modelled as code with [LikeC4](https://likec4.dev) in `docs/architecture/`. The landscape view is rendered in [docs/architecture/README.md](docs/architecture/README.md); `mise run arch:dev` opens the interactive version.

## Contributing

- Toolchain via [mise](https://mise.jdx.dev/): `mise install`. Kotlin and Jetpack Compose on a mise-pinned JDK; Gradle through the committed wrapper, invoked only from mise tasks and `scripts/check.sh` (`mise run gradle -- <tasks>` for anything outside the gate); Android SDK through `mise run sdk`.
- The gate: `mise run check`. See `TESTING.md` for the testing rules.
- Commits: [Conventional Commits](https://www.conventionalcommits.org/), imperative mood, scoped.
- If you use Claude Code, install the [agent-ops marketplace](https://github.com/InfiniteRoomLabs/agent-ops) -- it provides the changelog guard that keeps `CHANGELOG.md` honest and the `/new-goal-loop` skill this repo is built with.
- `scripts/redaction-check.sh` (a pre-commit hygiene check) is optional for outside contributors; it no-ops when `REDACTION_TERMS_RESOLVER` is not set.
