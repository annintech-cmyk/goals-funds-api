#!/usr/bin/env bash
# Runs Maven from wherever it is installed: "mvn" on PATH, else the copy bundled with IntelliJ.
#   ./scripts/mvn.sh -q verify
set -euo pipefail
if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi
for m in "/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn" \
         "/Applications/IntelliJ IDEA CE.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn" \
         "$HOME/Applications/IntelliJ IDEA.app/Contents/plugins/maven-plugin/lib/maven3/bin/mvn"; do
  if [ -x "$m" ]; then exec "$m" "$@"; fi
done
echo "Maven not found. Install it (brew install maven) or IntelliJ IDEA." >&2
exit 127
