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

# Path of the edited file from the hook's JSON input; empty if there is none.
edited_file() {
  [ -t 0 ] && return
  sed -nE 's/.*"file_path"[[:space:]]*:[[:space:]]*"([^"]*)".*/\1/p' | head -n 1
}

if [ -f "$PROJECT_DIR/pom.xml" ]; then
  # Docs, scripts etc. cannot break the Java build. Unknown path: check to be safe.
  file=$(edited_file)
  case "$file" in
    "" | *.java | */pom.xml) ;;
    *) exit 0 ;;
  esac
  set +u
  source "$HOME/.sdkman/bin/sdkman-init.sh" >/dev/null 2>&1
  set -u
  # Maven's change detection misses a newly added file ("Nothing to compile"),
  # so drop its state to force a full compile. PMD runs in `mvn verify` and CI
  # only: too slow per edit (docs/plan.md §45).
  rm -rf "$PROJECT_DIR/target/maven-status/maven-compiler-plugin/compile"
  run mvn -q compile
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
