#!/usr/bin/env bash
# Tests für check-tag.sh und check-deb.sh (docs/plan.md §46). Baut dafür leere Pakete,
# braucht also nur dpkg-deb. Läuft auch in der CI. Aufruf: packaging/test-checks.sh
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
failures=0

# expect <ok|fehler> <Beschreibung> <erwarteter Text in der Ausgabe> <Befehl...>
expect() {
  local want="$1" name="$2" text="$3" got=ok output
  shift 3
  output=$("$@" 2>&1) || got=fehler
  if [ "$got" = "$want" ] && [[ "$output" == *"$text"* ]]; then
    echo "ok      $name"
  else
    echo "FEHLER  $name (erwartet: $want mit \"$text\", war: $got): $output"
    failures=$((failures + 1))
  fi
}

# make_deb <Name> <Depends> – legt ein leeres Paket an und gibt dessen Pfad aus
make_deb() {
  mkdir -p "$tmp/$1/DEBIAN"
  printf 'Package: repeato\nVersion: 1.0\nArchitecture: amd64\nMaintainer: Test <test@example.invalid>\nDescription: Test\nDepends: %s\n' \
    "$2" > "$tmp/$1/DEBIAN/control"
  dpkg-deb --root-owner-group --build "$tmp/$1" "$tmp/$1.deb" >/dev/null
  echo "$tmp/$1.deb"
}

expect ok "Tag passt zur Version" "0.4.0" "$here/check-tag.sh" v0.4.0 0.4.0
expect fehler "Tag mit anderer Version" "v9.9.9" "$here/check-tag.sh" v9.9.9 0.4.0
expect fehler "Tag ohne v" "0.4.0" "$here/check-tag.sh" 0.4.0 0.4.0
expect fehler "Tag mit Zusatz" "v0.4.0-rc1" "$here/check-tag.sh" v0.4.0-rc1 0.4.0

common="libc6, libx11-6, libxext6, libxi6, libxrender1, libx11-xcb1, libxinerama1, libxkbcommon-x11-0"
expect ok "Paket vollständig (Ubuntu 24.04+)" "vollständig" "$here/check-deb.sh" \
  "$(make_deb neu "$common, libasound2t64, libxtst6 (>= 2:1.2), libxt6t64 | libxt6")"
expect ok "Paket vollständig (Namen ohne t64)" "vollständig" "$here/check-deb.sh" \
  "$(make_deb alt "$common, libasound2, libxtst6, libxt6")"
expect fehler "libxtst6 fehlt" "libxtst6" "$here/check-deb.sh" \
  "$(make_deb ohne-xtst "$common, libasound2t64, libxt6t64 | libxt6")"
expect fehler "libx11-6 fehlt trotz libx11-xcb1" "libx11-6" "$here/check-deb.sh" \
  "$(make_deb ohne-x11 "${common/libx11-6, /}, libasound2t64, libxtst6, libxt6")"
expect fehler "Paketdatei fehlt" "nicht gefunden" "$here/check-deb.sh" "$tmp/gibt-es-nicht.deb"

[ "$failures" -eq 0 ] || { echo "$failures Test(s) fehlgeschlagen" >&2; exit 1; }
