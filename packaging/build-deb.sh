#!/usr/bin/env bash
# Baut target/installer/repeato_<version>_amd64.deb mit gebündelter Java-Runtime
# (docs/plan.md §34). Braucht JDK 21 (jpackage), Maven, dpkg-deb und fakeroot.
# Aufruf aus beliebigem Verzeichnis: packaging/build-deb.sh
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

if ! command -v jpackage >/dev/null && [ -f "$HOME/.sdkman/bin/sdkman-init.sh" ]; then
  set +u
  # shellcheck disable=SC1091
  source "$HOME/.sdkman/bin/sdkman-init.sh"
  set -u
fi

for tool in mvn jpackage dpkg-deb fakeroot; do
  command -v "$tool" >/dev/null || { echo "Fehlt: $tool" >&2; exit 1; }
done

version=$(mvn -q help:evaluate -Dexpression=project.version -DforceStdout)
jar="repeato-${version}.jar"

mvn -q -DskipTests package

# Nur das Fat-JAR ins Paket, nicht original-*.jar und andere Build-Reste.
rm -rf target/jpackage-input
mkdir -p target/jpackage-input target/installer
cp "target/${jar}" target/jpackage-input/

# Schlanke Runtime: nur die Module aus runtime-modules.txt statt des ganzen JDK.
# Bricht ab, wenn der Code inzwischen ein Modul braucht, das dort fehlt.
packaging/check-modules.sh "target/${jar}"
modules=$(grep -v -E '^\s*(#|$)' packaging/runtime-modules.txt | paste -sd, -)
# --jlink-options ersetzt die jpackage-Vorgaben, deshalb die ersten vier wiederholt;
# --include-locales beschränkt jdk.localedata auf Deutsch und Englisch.
jlink_options="--strip-native-commands --strip-debug --no-man-pages --no-header-files --include-locales=de,en"

# JNativeHook packt libJNativeHook.so erst zur Laufzeit aus, jpackage sieht deren
# Abhängigkeiten also nicht. Hier stehen die laut ldd fehlenden; libX11/libXtst
# ermittelt jpackage schon selbst aus der gebündelten Runtime.
deps="libx11-xcb1, libxt6t64 | libxt6, libxinerama1, libxkbcommon-x11-0"

jpackage --type deb \
  --input target/jpackage-input --main-jar "$jar" --main-class org.repeato.Main \
  --add-modules "$modules" --jlink-options "$jlink_options" \
  --name Repeato --linux-package-name repeato --app-version "$version" \
  --vendor "Repeato" --description "Makro-Recorder und -Player" \
  --icon packaging/repeato.png --resource-dir packaging/linux \
  --linux-shortcut --linux-menu-group Utility --linux-app-category utils \
  --linux-package-deps "$deps" \
  --license-file LICENSE --dest target/installer

packaging/check-deb.sh "target/installer/repeato_${version}_amd64.deb"

echo "Fertig: target/installer/repeato_${version}_amd64.deb"
