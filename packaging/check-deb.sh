#!/usr/bin/env bash
# Prüft, ob das .deb alle Bibliotheken als Abhängigkeit nennt, die Repeato braucht
# (docs/plan.md §46). jpackage übergeht Bibliotheken, die auf dem Build-System fehlen.
# Aufruf: packaging/check-deb.sh target/installer/repeato_<version>_amd64.deb
set -euo pipefail

deb="$1"
[ -f "$deb" ] || { echo "Paket nicht gefunden: $deb" >&2; exit 1; }

# Ermittelt per objdump aus der gebündelten Runtime und libJNativeHook.so. Manche Pakete
# heißen seit Ubuntu 24.04 mit Endung t64, beide Namen gelten.
required="libasound2 libx11-6 libx11-xcb1 libxext6 libxi6 libxinerama1 libxkbcommon-x11-0
libxrender1 libxt6 libxtst6"

# Ein Paketname je Zeile, ohne Versionsangaben
depends=$(dpkg-deb -f "$deb" Depends | tr ',|' '\n\n' | sed -E 's/\(.*//; s/[[:space:]]//g')

missing=""
for package in $required; do
  grep -qxE "${package}(t64)?" <<<"$depends" || missing+=" $package"
done
if [ -n "$missing" ]; then
  echo "In den Abhängigkeiten von $deb fehlen:$missing" >&2
  exit 1
fi
echo "Paketabhängigkeiten vollständig"
