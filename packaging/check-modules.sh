#!/usr/bin/env bash
# Prüft, ob packaging/runtime-modules.txt alle Module enthält, die jdeps für das
# gegebene JAR statisch ermittelt (docs/plan.md §34). Exit 1 mit Liste der fehlenden.
# Aufruf: packaging/check-modules.sh target/repeato-<version>.jar
set -euo pipefail

jar="$1"
list="$(dirname "${BASH_SOURCE[0]}")/runtime-modules.txt"

required=$(jdeps --print-module-deps --ignore-missing-deps --multi-release 21 "$jar" | tr ',' '\n')
listed=$(grep -v -E '^\s*(#|$)' "$list")

missing=$(comm -23 <(sort -u <<<"$required") <(sort -u <<<"$listed"))
if [ -n "$missing" ]; then
  echo "In packaging/runtime-modules.txt fehlen Module, die $jar braucht:" >&2
  echo "$missing" >&2
  exit 1
fi
echo "Modulliste vollständig ($(tr '\n' ' ' <<<"$required"))"
