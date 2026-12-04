#!/usr/bin/env bash
# Stop hook: before Claude finishes a turn, run "mvn verify" (all tests + coverage gate),
# but only if Java/pom/resources changed since the last green run. On failure, exit 2 so
# Claude keeps working and fixes it. Builds in its own folder (see build.dir in pom.xml).
# stop_hook_active avoids an endless loop.
input=$(cat)
case "$input" in *'"stop_hook_active":true'*|*'"stop_hook_active": true'*) exit 0 ;; esac
cd "${CLAUDE_PROJECT_DIR:-$(dirname "$0")/../..}" || exit 0
marker=target/.last-green-verify
if [ -f "$marker" ] && [ -z "$(find src pom.xml -newer "$marker" -type f 2>/dev/null | head -1)" ]; then
  exit 0   # nothing changed since the last passing run
fi
[ -d src ] || exit 0
if out=$(./scripts/mvn.sh -B -q verify -Dbuild.dir=target/claude-verify 2>&1); then
  mkdir -p target && touch "$marker"
  exit 0
fi
echo "mvn verify failed. Fix it before finishing:" >&2
printf '%s\n' "$out" | grep -E "Tests run:.*(Failures: [1-9]|Errors: [1-9])|FAIL|ERROR\]|Rule violated|expected" | head -25 >&2
exit 2
