# Work order: code-review lane

Dispatch: `Agent(subagent_type: "general-purpose", model: "<one tier above the implementer>", name: "phase-<n>-review")`. Runs in parallel with the simplification and security lanes. Read-only.

---

You are the **code-review lane** of a four-lane review gate for branch `<branch>` of `yawta` (a native Android app in Kotlin and Jetpack Compose) in `<absolute path>` (`git diff main...<branch>`, commits `<shas>`). **READ-ONLY:** do not modify files, do not commit, and do NOT run `mise run check`, Gradle, tests, or builds -- the QA lane owns the gate and concurrent runs collide on build and coverage outputs. You may run `git`, `grep`, and read files freely.

## Context

- Spec: `docs/superpowers/specs/2026-12-04-yawta-design.md` sections <list>. Section 3 is locked. Conventions: `CLAUDE.md`, `TESTING.md`. Exemplar conventions: `<prior phase paths>`.
- Ground truth for this phase: <developer.android.com pages, library docs, `docs/reference/` files> -- compare the implementation against the documented behavior, not just the spec.

## Review for

- Correctness against the spec and the platform: <phase-specific hot spots -- boundaries, date and time zone handling, state transitions, process death, error paths, ordering guarantees>.
- Kotlin and Android canon: immutable state exposed as `StateFlow`, events as function calls; time only through the injected clock, zone, and monotonic source (K-05); constructor injection through `AppContainer` (K-07); no leaked coroutine scopes, receivers, or contexts; immutable `PendingIntent`s with fixed request codes; no hidden global state.
- Package rules: `domain` imports neither `android.*` nor `androidx.*`; dependencies only point the way the table in spec section 9 allows.
- The architecture model is true: every component, datastore, and relationship this phase added in code is in `docs/architecture/model.c4`, and nothing is modelled that the code does not have. The gate only proves the model is well-formed.
- KDoc present and accurate on every public member. UI strings are resources.
- Test smells: vacuous asserts, fixtures mirroring the implementation instead of the spec, missing sad/edge paths, a missing taxonomy tag, nondeterministic time or random, real sleeps, tests that would still pass if the behavior regressed.
- Convention drift from the exemplar (naming, layout, changelog entry).

Confidence-filter: report only issues you are confident matter, each with `file:line`, why, and the concrete fix.

## Deliver

Verdict **APPROVE** or **REQUEST CHANGES**, findings numbered and tagged **BLOCKING** / **ADVISORY**. Write the report to `docs/phases/<n>/reports/code-review.md` (do not commit it; the lead will), send it with `SendMessage` to `team-lead` (full report in `message`, not `summary`), AND return it as your final text. Do not quote a personal name, account name, or secret-shaped value in the report; write "the real <thing>".
