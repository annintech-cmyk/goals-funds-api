#!/usr/bin/env bash
# PostToolUse hook (Edit|Write): after Claude edits a .java file, compile main + test code.
# On a compile error, exit 2 so the error goes straight back to Claude to fix.
input=$(cat)
file=$(printf '%s' "$input" | sed -n 's/.*"file_path"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -1)
case "$file" in
  *.java) ;;
  *) exit 0 ;;
esac
cd "${CLAUDE_PROJECT_DIR:-$(dirname "$0")/../..}" || exit 0
out=$(./scripts/mvn.sh -q -o test-compile -Dbuild.dir=target/claude-compile 2>&1) || out=$(./scripts/mvn.sh -q test-compile -Dbuild.dir=target/claude-compile 2>&1) || {
  echo "Compile failed after editing $file:" >&2
  printf '%s\n' "$out" | grep -E "ERROR|error:" | head -20 >&2
  exit 2
}
exit 0
