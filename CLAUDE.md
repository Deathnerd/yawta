# yawta -- Project Instructions for Claude

Native Android companion for a weekly workout plan: today's session, set tracking, timers, and session reminders.

Cut from `InfiniteRoomLabs/template-repo`. This file is the living rulebook: when you find a gotcha, write it into **Gotchas** below in the same commit -- just enough that future you knows it is not a bug.

## How this repo runs

- This repo runs on the `/goal` treadmill (agent-ops `agency` plugin, enabled by `.claude/settings.json`). The planning session ran on 2026-12-09. Every phase is `/goal complete everything in @GOAL.md` in a fresh context: it ships one phase and retargets the file.
- `<toolchain>` (here and in `README.md`) is filled by Phase 1 and `<gate-steps>` (in `TESTING.md`) by Phase 2, once they are true. They are the only template placeholders left.

## Read-first

- **`docs/progress.md`** -- living status. Always read before starting work; update at every phase boundary.
- **`GOAL.md`** -- the current autonomous phase goal + the approved roadmap. The roadmap is a ceiling: discovered work goes under "Proposed (needs user approval)".
- **The design spec** (`docs/superpowers/specs/2026-12-04-yawta-design.md`) -- section 3 is locked (do not re-litigate); sections 4 to 12 are the build oracle; section 17 says which platform facts are CONFIRMED, INFERRED, or TODO. Read only the sections the current phase needs.
- **`docs/reference/`** -- the plan file schema, the synthetic sample plan, and the web page the app replaces. The spec wins where they differ.
- **`docs/architecture/`** -- the LikeC4 model. Read it (via the MCP tools) before designing anything structural.

## Toolchain

- **Everything through `mise`:** `mise install`, then `mise run check` is the gate. Pin real versions in `mise.toml [tools]`; never bare tool invocations (version drift). `<toolchain>`.
- **Python:** `uv run` only. **JS:** `pnpm` only (`pnpm dlx`, never `npx`).
- **Secrets:** a **gitignored** `fnox.toml` maps env vars to Bitwarden items; run anything that needs them as `fnox exec -- <cmd>`. No `.env`/`.envrc`, never export a secret in a shell, never echo a value (test resolution by length: `fnox exec -- sh -c 'echo ${#MY_SECRET}'`). Add `fnox.toml` only when there is a real secret.

## Working conventions

- **Phases, not tasks.** One GOAL block = one phase = one branch `phase-<n>/<slug>` = one gate = one `--no-ff` merge. Parallel batches (if any) run as worktrees under `.worktrees/` (gitignored); everything else is in-place branches.
- **Four-lane review gate before every merge:** code review, simplification, security (parallel, read-only), then QA (the only lane that runs `mise run check`). Work orders in `docs/phases/_templates/`; reports to `docs/phases/<n>/reports/<lane>.md` and via `SendMessage` to `team-lead`. Triage, ONE fix commit, re-gate, merge.
- **Model rules (non-negotiable):** pass `model:` explicitly on every dispatch; reviewers one tier above the implementer (sonnet -> opus, opus -> fable); haiku only for read-only sweeps that cannot hit a permission prompt. Check an agent's `tools:` before writing its prompt; `general-purpose` has everything.
- **Clean up agents** with `TaskStop` once they are no longer needed: review lanes after triage, implementers after their merge, QA after its verdict is acted on.
- **Shipping:** Phases 1 and 2 merge into `main` locally with `--no-ff` and push. From Phase 3 on `main` only takes pull requests: the lead pushes the phase branch, opens the pull request, waits for the `check` run, merges with `gh pr merge --merge`, and pushes the release tag (spec K-17, K-21). The changelog, `docs/progress.md`, and the `GOAL.md` retarget are committed on the phase branch before the merge.
- **Attended steps park, they do not poll:** the signing key (owner only, spec 12.5), the manual tests on the phone, and the final audit. Write the exact action under `## Blocked on user` in `GOAL.md`, commit, say so once, stop.
- **Inferred vs confirmed:** facts about the platform are CONFIRMED / INFERRED / TODO (spec section 17). When reality disagrees with the spec, reality wins -- add a `> **STATE AS OF YYYY-MM-DD**` callout in the affected spec section in the same commit.
- **Private data never enters this repo:** the owner's real plan, schedule, places, and health numbers are imported on the device only. Agents never need them and must not ask. Fixtures, screenshots, and test names use the sample plan.
- **Green rule:** see `TESTING.md`. No skipped/focused/silenced tests without an issue link; warnings are errors; the coverage floor is enforced by the gate, not by promises.
- **Commits:** conventional, imperative, scoped (`feat(<scope>): ...`, `fix: ...`, `docs: ...`, `chore(ci): ...`). **Stage and commit in separate tool calls** (version guard); never `-a`/`-am`, never `--no-verify`. On `main`, `CHANGELOG.md` must be staged with the commit (changelog guard -- a Claude hook, not a git hook). Keep a Changelog, `[Unreleased]` on top. Co-author trailer per harness rules.
- **Public-repo hygiene on every commit:** no vault item names, internal IPs/domains, real tenant/account IDs, tokens, or personal correspondents. Fixtures synthetic. Run `mise run redact` before committing; only "redaction-check: clean" is a pass. Once a release tag exists, history cannot be rewritten (spec R-12), so a leak must be stopped before the commit, not scrubbed after. Never write a secret-shaped value into a goal, report, or commit message -- say "the real <thing>".
- **Docs are ASCII-only and never hard-wrapped.** No smart quotes, em dashes, or arrows: use `--` and `->`. Diagrams are Mermaid.
- **Remotes:** this repo may dual-push (GitHub + an internal mirror). `git remote -v` before pushing a WIP branch; internal hostnames never appear in tracked files.

## Architecture (LikeC4)

The architecture is modelled as code in `docs/architecture/*.c4` and is part of the deliverable, not a side artifact. The LikeC4 **workspace** is the repo root; the **project** is scoped by `docs/architecture/likec4.config.json`.

- Read the model before designing. The `likec4` MCP server is wired in `.mcp.json`: use `read-project-summary`, `search-element`, `read-element`, `find-relationships` instead of grepping `.c4` files (they resolve FQNs and derived relationships; grep does not). `preview-view` renders a draft view without writing files.
- A structural change to the code -- a new service, a new datastore, a relationship that did not exist -- updates `docs/architecture/*.c4` **in the same commit**. A phase that adds a component without its element is not done. The design spec lists, by FQN, what a phase adds, changes, or removes.
- `mise run check` runs `likec4 validate`, `likec4 format --check`, and a staleness check on the committed Mermaid in `docs/architecture/generated/` (and the landscape view spliced into `docs/architecture/README.md`). Regenerate with `mise run arch:gen` and commit the result.
- The gate proves the model is well-formed and the diagrams are current. It does **not** prove the model is true -- that is the code-review lane's job.

## Key locations

| Concern | Path |
|---|---|
| Gate, scripts, CI | `mise.toml`, `scripts/`, `.github/workflows/ci.yml` |
| Process | `GOAL.md`, `docs/progress.md`, `docs/phases/` (work orders in `_templates/`, reports in `<n>/reports/`) |
| Design spec | `docs/superpowers/specs/2026-12-04-yawta-design.md` |
| Plan format, sample plan, behaviour reference | `docs/reference/` |
| Architecture model / project config / generated diagrams | `docs/architecture/*.c4`, `docs/architecture/likec4.config.json`, `docs/architecture/generated/` |
| Testing rules | `TESTING.md` |
| Harness bootstrap (marketplaces, plugins, MCP allowlist) | `.claude/settings.json`, `.mcp.json` |
| Codex brief | `AGENTS.md` |

## Commands you'll want

```bash
mise install                          # pinned toolchain
mise run check                        # the gate (all steps + dirty-tree banner); `mise run check -- <step>` for one
mise run arch:dev                     # live diagram browser at http://localhost:5173
mise run arch:validate                # LikeC4 syntax + layout-drift check
mise run arch:fmt                     # format .c4 sources in place
mise run arch:gen                     # regenerate committed Mermaid diagrams + README splice
mise run redact                       # staged index; `mise run redact -- --range main..phase-1/foo` for a branch
fnox exec -- <cmd>                    # run with secrets injected
usage lint scripts/check.sh           # validate a #USAGE spec
```

## Gotchas

- `#USAGE` directives take **no space** after `#`. `usage` 6.0.0 silently ignores `# USAGE`, and the script then runs with every `usage_*` variable unset.
- The changelog guard and version guard are Claude hooks from agent-ops, not git hooks. If a commit is blocked, read the message and fix the staging -- do not bypass.
- `.claude/` is committed through a `.gitignore` allowlist (`settings.json` and `.gitignore` only). `git add .claude/anything-else` is silently ignored.
- `mise run check` on a dirty tree prints a banner and still exits 0: green describes disk, not HEAD. Verify `git status --porcelain` is empty before reporting a gate result.
- LikeC4 is pinned in `mise.toml [env] LIKEC4_VERSION`, not `[tools]` (it is not in the mise registry; every call is `pnpm dlx`). Bump only to a release at least 7 days old -- the pnpm release-age gate refuses younger ones and the failure reads as a resolution error, not a LikeC4 error.
- `.mcp.json` uses `${CLAUDE_PROJECT_DIR}`, not `${workspaceFolder}`: Claude Code does not expand the VS Code variable and passes it through literally.
- The first `mise run check` on a clean machine downloads ~120 MB of LikeC4; it is cached after that. There is no SVG export -- diagrams are committed as Mermaid so GitHub renders them; PNG needs Playwright and is not in the gate.
- The VS Code LikeC4 extension registers its own `likec4` MCP server, so you may see two. Both work; pick one.
- On Windows, scripts under `scripts/` cannot be started directly: the `usage` shebang is not on the Git Bash path, and `mise exec -- scripts/x.sh` fails with "not a valid Win32 application". Run them as `mise run <task>`; a script without a mise task is a missing task.
- `mise run redact` exits 0 and prints "term list not configured" when `REDACTION_TERMS_RESOLVER` is unset. That is not a pass. Operators set it in a gitignored `mise.local.toml` `[env]` block, pointing at the agent-ops `scripts/resolve-redaction-terms.py`.
- The arch staleness check compares the working tree with the index, not with HEAD. After `mise run arch:gen`, `git add` the regenerated files before running the gate.
- The development machine has `core.autocrlf=true`; `.gitattributes` (`* text=auto eol=lf`) overrides it, so every text file is LF in the working tree too. A clone made before `.gitattributes` existed still holds CRLF files: refresh them once with `git ls-files -z | xargs -0 rm -f && git checkout -- .` on a clean tree. A file that `git status` lists as modified while `git diff` is empty has CRLF on disk; that is a line-ending problem, not a content change.
- LikeC4 writes CRLF on Windows. `scripts/arch-gen.sh` strips the carriage returns before splicing the README; without that, every Windows gate run dirtied `docs/architecture/`.
- The `likec4` MCP server can time out on start. The fallback is reading `docs/architecture/*.c4` directly and `mise run arch:validate`.

## If you break something

- Gate red: read the first failing step's output; `mise run check -- <step>` isolates it.
- Hook blocked a commit: it is doing its job; check what you staged.
- Fresh session disoriented: `docs/progress.md` has the ledger and the how-to-resume checklist.
- CI green locally, red on GitHub: check that the `mise.toml` pins match and nothing depends on a local `mise.local.toml`.
