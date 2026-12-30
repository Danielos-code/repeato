#!/usr/bin/env bash
# Prüft, ob ein Release-Tag zur Projektversion passt (v<version>), docs/plan.md §46.
# Aufruf: packaging/check-tag.sh <tag> <version>
set -euo pipefail

tag="$1"
version="$2"

if [ "$tag" != "v$version" ]; then
  echo "Tag $tag passt nicht zur Version $version aus der pom.xml (erwartet: v$version)" >&2
  exit 1
fi
echo "Tag $tag passt zur Version $version"
