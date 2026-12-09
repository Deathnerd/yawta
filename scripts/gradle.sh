#!/usr/bin/env -S usage bash
# Runs the committed Gradle wrapper with the pinned JDK, ANDROID_HOME, and
# ANDROID_USER_HOME from mise.toml: `mise run gradle -- <tasks and flags>`.
# The gate (`mise run check`) never needs this; it is for everything else,
# such as `mise run gradle -- ktlintFormat`.
#USAGE arg "<args>..." help="Gradle tasks and flags, passed to the wrapper unchanged"

set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$repo_root"
exec ./gradlew "$@"
