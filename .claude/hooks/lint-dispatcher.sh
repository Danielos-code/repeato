#!/usr/bin/env bash
# PostToolUse dispatcher: detects the project's language via marker files and
# runs a fast correctness check. Exit 2 on failure so Claude Code feeds the
# output back to the model; exit 0 on success or when no known marker is found.
set -uo pipefail

PROJECT_DIR="${CLAUDE_PROJECT_DIR:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)}"
cd "$PROJECT_DIR" || exit 0

run() {
  local output status
  output=$("$@" 2>&1)
  status=$?
  if [ "$status" -ne 0 ]; then
    echo "$output" >&2
    exit 2
  fi
  exit 0
}

if [ -f "$PROJECT_DIR/pom.xml" ]; then
  set +u
  source "$HOME/.sdkman/bin/sdkman-init.sh" >/dev/null 2>&1
  set -u
  if grep -qi "checkstyle" "$PROJECT_DIR/pom.xml"; then
    run mvn -q checkstyle:check
  else
    run mvn -q compile
  fi
elif [ -f "$PROJECT_DIR/package.json" ]; then
  run npm run lint --silent
elif [ -f "$PROJECT_DIR/pyproject.toml" ] || [ -f "$PROJECT_DIR/requirements.txt" ]; then
  run ruff check .
elif [ -f "$PROJECT_DIR/go.mod" ]; then
  run go vet ./...
elif [ -f "$PROJECT_DIR/Cargo.toml" ]; then
  run cargo check --quiet
else
  exit 0
fi
