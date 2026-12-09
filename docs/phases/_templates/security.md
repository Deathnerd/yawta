# Work order: security lane

Dispatch: `Agent(subagent_type: "general-purpose", model: "<one tier above the implementer>", name: "phase-<n>-security")`. Runs in parallel with the code-review and simplification lanes. Read-only.

---

You are the **security lane** of a four-lane review gate for branch `<branch>` of `yawta` in `<absolute path>` (`git diff main...<branch>`). **READ-ONLY:** do not modify files, do not commit, and do NOT run `mise run check`, Gradle, tests, or builds. You may run `git`, `grep`, and read files. Threat context: an offline Android app with no `INTERNET` permission that stores one person's workout plan, progress, and health-adjacent numbers on the device, imports untrusted JSON files, and is distributed as a signed APK from a PUBLIC repository whose release pipeline holds the signing key.

## Context

- Spec: `docs/superpowers/specs/2026-12-04-yawta-design.md` sections 2 (constraints), 5 (validation), 6 (stores), 7 (permissions and components), 12 (CI/CD and signing), and <phase-specific list>. Conventions: `CLAUDE.md`.

## Check, with evidence

1. **Manifest surface:** the merged manifest requests only the permissions in spec section 7 and never `INTERNET`; every component declares `android:exported`, and nothing is exported except the launcher activity unless a test proves it must be; every `PendingIntent` is immutable; no implicit intents carry user data.
2. **Untrusted input:** an imported or shared plan file is read with the size cap before parsing, parsed into typed structures, and validated without throwing (depth, size, type); the `content` URI of a share intent is read, never trusted as a path; no path traversal from a file name; plan text is displayed, never interpreted (no HTML, no links followed, no reflection or dynamic loading).
3. **Stored data:** all state stays in app-private storage; nothing is written to external or shared storage; logs at any level and exception messages contain no plan content or tracked values; backup rules match spec section 6 and K-20.
4. **Signing and release:** no keystore, password, or key alias in the tree, in Gradle files, in logs, or in workflow output; signing inputs come only from the `YAWTA_*` environment variables; the release workflow writes the keystore to the runner temp directory and removes it in an always-run step; secrets are scoped to the `release` environment; no `pull_request_target`; the tag guard cannot be satisfied from a branch that is not `main`.
5. **Supply chain:** the Gradle wrapper has `distributionSha256Sum` and the wrapper jar is the validated one; repositories are limited to those in spec section 10; the version catalog changed only by intended additions, each new dependency listed with a justification; downloaded tools are checksum-verified; every GitHub Action is pinned to a full commit SHA; workflow permissions are least-privilege.
6. **Hygiene (public repository):** no real plan content, schedule, place, or health detail; no personal names, account names, internal hostnames or IPs, vault item names, or real identifiers anywhere in the diff -- fixtures, screenshots, reports, commit messages, and `GOAL.md` included. `git log main..<branch>` messages count. If one is already in history, say so without quoting it: history cannot be rewritten once a release tag exists (spec R-12), so the lead must stop and ask the owner.

## Deliver

Verdict **PASS** or **BLOCK**, findings numbered and tagged **BLOCKING** (must fix before merge) / **ADVISORY**, each with `file:line`, the evidence, and the concrete fix. Write the report to `docs/phases/<n>/reports/security.md` (do not commit), send it with `SendMessage` to `team-lead` (full report in `message`, not `summary`), AND return it as your final text. Never quote the value you are flagging; write "the real <thing>" and give the location.
