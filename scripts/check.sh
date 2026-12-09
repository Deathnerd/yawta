#!/usr/bin/env -S usage bash
#USAGE arg "[step]" help="A single gate step (fmt, lint, banned, test, cover, build, arch), or 'all' (default: all)"

set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
step="${usage_step:-all}"

# The gate (spec section 10). Every step is also runnable alone:
# `mise run check -- <step>`. Gradle runs only through the committed wrapper.

gradle() {
  (cd "$repo_root" && ./gradlew --console=plain "$@")
}

run_fmt() {
  echo "== fmt =="
  gradle ktlintCheck
}

run_lint() {
  echo "== lint =="
  # --continue: report detekt and both Lint variants even when one fails.
  gradle --continue detekt :app:lintDebug :app:lintRelease
}

# Files the grep rules look at: tracked and new (not ignored) sources and
# resources, never the docs that describe the rules.
banned_files() {
  (cd "$repo_root" && git ls-files --cached --others --exclude-standard -- \
    '*.kt' '*.kts' '*.java' '*.xml' '*.pro' '*.keep' '*.yml' '*.toml' |
    grep -v '^docs/' | grep -v '^\.github/' | sort -u)
}

run_banned() {
  echo "== banned =="
  local failed=0 files
  files=$(banned_files)

  # 1. Silenced tests and suppressions need an issue link on the same line.
  local hits
  hits=$(cd "$repo_root" && printf '%s\n' "$files" | while IFS= read -r f; do
    [ -f "$f" ] || continue
    grep -nHE '@Ignore|@Disabled|assumeTrue|assumeFalse|@Suppress|noinspection|tools:ignore' "$f" |
      grep -vE 'https?://[^[:space:]]+/issues/[0-9]+' || true
  done)
  if [ -n "$hits" ]; then
    echo "banned: silenced test or suppression without an issue link on the same line:"
    echo "$hits"
    failed=1
  fi

  # 2. Every test method name starts with a taxonomy tag (TESTING.md).
  hits=$(cd "$repo_root" && printf '%s\n' "$files" | grep -E '^app/src/(test|androidTest)/.*\.kt$' |
    while IFS= read -r f; do
      [ -f "$f" ] || continue
      awk -v file="$f" '
        /^[[:space:]]*@Test([[:space:](]|$)/ { pending = 1 }
        pending && /fun[[:space:]]/ {
          name = $0
          sub(/.*fun[[:space:]]+/, "", name)
          sub(/^`/, "", name)
          sub(/[`(].*/, "", name)
          if (name !~ /^(happy|sad|raging|edge|corner)_/) print file ":" FNR ": " name
          pending = 0
        }
      ' "$f"
    done)
  if [ -n "$hits" ]; then
    echo "banned: test method names must start with happy_, sad_, raging_, edge_, or corner_:"
    echo "$hits"
    failed=1
  fi

  # 3. No lint or detekt baseline, as a file or as build configuration.
  hits=$(cd "$repo_root" && {
    git ls-files --cached --others --exclude-standard | grep -iE '(^|/)[^/]*baseline[^/]*\.xml$' || true
    printf '%s\n' "$files" | grep -E '\.kts$' | while IFS= read -r f; do
      [ -f "$f" ] && grep -nHE 'baseline[[:space:]]*(=|\()' "$f" || true
    done
  })
  if [ -n "$hits" ]; then
    echo "banned: baseline files or baseline configuration:"
    echo "$hits"
    failed=1
  fi

  [ "$failed" -eq 0 ] || exit 1
  echo "banned: clean"
}

run_test() {
  echo "== test =="
  gradle :app:testDebugUnitTest
}

run_cover() {
  echo "== cover =="
  # --continue: check both floors and write the reports even when one fails.
  gradle --continue :app:koverVerifyDebug :app:koverVerifyDomain \
    :app:koverLogDebug :app:koverLogDomain \
    :app:koverXmlReportDebug :app:koverHtmlReportDebug :app:koverHtmlReportDomain
}

run_build() {
  echo "== build =="
  gradle :app:assembleDebug :app:assembleRelease :app:checkManifestPermissions
}

run_arch() {
  echo "== arch =="
  if ! ls "$repo_root"/docs/architecture/*.c4 >/dev/null 2>&1; then
    echo "arch: no .c4 sources in docs/architecture -- skipping"
    return 0
  fi
  local likec4="pnpm dlx --config.enable-global-virtual-store=false -y likec4@${LIKEC4_VERSION:-1.59.2}"
  (cd "$repo_root" && $likec4 validate)
  (cd "$repo_root" && $likec4 format --check)
  # --check regenerates in place and fails if anything changed; a current
  # model leaves the tree untouched, so the dirty-tree check stays meaningful.
  "$repo_root/scripts/arch-gen.sh" --check
  # Custom model rules (every service has a technology, no #deprecated element
  # has inbound relationships, ...) are a Vitest + LikeC4 API recipe in the
  # docs ("Enforce and validate your model"); add a run_arch_rules step here
  # when this project has a Node test runner.
}

steps=(fmt lint banned test cover build arch)

run_step() {
  case "$1" in
  fmt) run_fmt ;;
  lint) run_lint ;;
  banned) run_banned ;;
  test) run_test ;;
  cover) run_cover ;;
  build) run_build ;;
  arch) run_arch ;;
  *)
    echo "check.sh: unknown step: $1" >&2
    exit 2
    ;;
  esac
}

if [ "$step" = "all" ]; then
  for s in "${steps[@]}"; do run_step "$s"; done
else
  run_step "$step"
fi

# A green gate describes the working tree, so it must equal HEAD.
dirty=$(cd "$repo_root" && git status --porcelain)
if [ -n "$dirty" ]; then
  echo
  echo "!! gate ran on a DIRTY tree -- this result describes disk, not HEAD:"
  echo "$dirty"
  echo
  echo "check.sh: $step FAILED (dirty tree)"
  exit 1
fi

echo "check.sh: $step OK"
