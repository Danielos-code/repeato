# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Workflow
- Bei neuen Features: erst Plan-Mode nutzen, Recherche + Plan
  in `docs/plan.md` festhalten, bevor Code geschrieben wird
- Nach jeder Planungsrunde: warte auf meine Freigabe,
  bevor du implementierst
- Fortschritt wird in `PROGRESS.md` getrackt – aktualisiere
  sie nach jedem abgeschlossenen Slice
- Vertikale Slices: ein Feature komplett (Frontend+Backend)
  fertigstellen, testen, refactoren, bevor das nächste beginnt
- Nach jedem Edit: Linter läuft automatisch per Hook –
  Fehler müssen behoben sein, bevor der nächste Schritt beginnt
- Tests: TDD – erst Test schreiben, failing bestätigen,
  dann implementieren

## Wichtige Dateien

Es gibt genau **zwei** dieser Dateien, und sie werden nicht pro Feature neu angelegt:

- **`docs/plan.md`** – der Schlachtplan des Projekts: Spezifikation, getroffene
  Entscheidungen samt Begründung, bewusste Auslassungen, Umsetzungsreihenfolge.
  Wächst mit dem Projekt. Neue Features werden **hier ergänzt**, statt in einer
  eigenen Datei geplant zu werden.
- **`PROGRESS.md`** – Fortschritts-Tracking über alle Features: Slice-Status,
  manuelle Abnahme, offene Entscheidungen, Abweichungen vom Plan.

Kurz: `docs/plan.md` sagt **was und warum**, `PROGRESS.md` sagt **wie weit**.

## Stand des Projekts

Greenfield. Es existiert **noch kein Code** — nur `docs/plan.md`.

**`docs/plan.md` ist die maßgebliche Spezifikation.** Vor jeder Umsetzungsarbeit lesen.
Das Dokument enthält bewusst getroffene Entscheidungen mit Begründung, einen Abschnitt
„bewusst nicht im MVP" und eine empfohlene Umsetzungsreihenfolge (Abschnitt 22). Was dort
als bewusste Auslassung markiert ist, ist entschieden — nicht vergessen. Weicht eine
Umsetzung davon ab, gehört die Abweichung mit dem Nutzer besprochen und in `plan.md`
nachgezogen, statt sie im Code zu verstecken.

Kommunikation mit dem Nutzer und Dokumentation auf **Deutsch**.

## Entwicklungsumgebung — kritische Einschränkung

Die Maschine läuft **Ubuntu 24.04 mit GNOME auf Wayland**. Daraus folgt:

- **Globale Input-Hooks (JNativeHook), `java.awt.Robot` und `Robot.createScreenCapture`
  lassen sich hier nicht verifizieren.** Unter Wayland sind globale Eingaben abgeriegelt;
  über XWayland erreicht man weder systemweite Aufzeichnung noch native Wayland-Anwendungen,
  und Screenshots liefern oft schwarze Bilder.
- **Niemals behaupten, Aufnahme oder Wiedergabe funktioniere, weil der Code kompiliert.**
  Alles jenseits der Unit-Tests muss der Nutzer manuell abnehmen — die Abnahmeliste steht
  in `plan.md`, Abschnitt 18.
- Der Nutzer kann sich für manuelle Tests in einer **Xorg-Sitzung** anmelden
  (`ubuntu-xorg.desktop` ist vorhanden), oder auf Windows testen. Windows ist die primäre
  Zielplattform.

**JDK, Maven und Gradle sind nicht installiert.** Vor dem ersten Build muss Temurin JDK 21
und Maven eingerichtet werden (Schritt 1 der Umsetzungsreihenfolge).

## Befehle

Noch kein Maven-Projekt vorhanden. Nach dessen Anlage gelten:

```bash
mvn test                                  # alle Tests
mvn test -Dtest=CompactorTest             # eine Testklasse
mvn test -Dtest=CompactorTest#erkenntHotkey  # eine einzelne Testmethode
mvn package                               # ausführbares JAR bauen
java -jar target/transcriptor-*.jar       # starten (braucht grafische Sitzung)
```

`mvn test` läuft auf dieser Maschine vollständig — die Teststrategie ist explizit darauf
ausgelegt, ohne Bildschirm auszukommen.

## Architektur-Invarianten

Vier Regeln aus `plan.md` Abschnitt 4, die bei jeder Änderung gelten. Sie sind der Grund,
warum das Projekt überhaupt testbar und erweiterbar bleibt:

1. **Der Kern kennt kein Swing.** Recorder, Compactor, Store, Player und Scheduler werden
   über eine schlichte Java-API gesteuert. Kein `javax.swing`-Import außerhalb der
   UI-Schicht.
2. **Ein- und Ausgabe hinter `InputSource` / `InputSink`.** JNativeHook und `Robot` sind
   je *eine* Implementierung. Direkte `Robot`-Aufrufe im Kern sind ein Fehler.
3. **Aktionstypen sind eine offene Registry**, kein festes Enum — Jackson löst über das
   `type`-Feld polymorph auf. Neue Typen kommen additiv dazu, ohne das Dateiformat zu
   brechen.
4. **Adapter enthalten keine Logik, nur Übersetzung.** Jede Entscheidung gehört in den
   Kern, weil nur der Kern automatisiert testbar ist.

Praktische Folge für Tests: Der Player wird gegen eine protokollierende `InputSink`-Attrappe
getestet, und **Wartezeiten laufen über eine einspeisbare Zeitquelle** — sonst dauert die
Testsuite so lange wie die Makros.

## Korrektheitsfallen, die nicht wegfallen dürfen

Diese vier Punkte sehen wie Details aus, sind aber die Stellen, an denen ein Macro-Recorder
real kaputtgeht. Sie stehen ausführlich in `plan.md`:

- **Modifier-Cleanup bei jedem Abbruch.** Der Player führt Buch über gedrückte Tasten und
  Maustasten und lässt sie los — bei Stop, Not-Aus, Exception, Ende der Wiederholungen und
  über einen Shutdown-Hook. Ohne das bleibt `Strg` systemweit hängen und der Rechner ist
  unbenutzbar.
- **Echo-Unterdrückung.** Der Aufnahme-Hook sieht die Ereignisse, die der Player selbst
  sendet. Ohne Filterung löst das Makro seinen eigenen Not-Aus aus oder schneidet sich selbst mit.
- **Selbstfilterung der Steuertasten.** Der Stopp-Hotkey darf nicht als letzte Aktion in der
  Aufnahme landen — inklusive des zugehörigen `KEY_UP`.
- **`TYPE_TEXT` vs. `KEY_PRESS`.** Keycodes sind layoutabhängig (`@` ist auf DE-Layout
  `AltGr+Q`). Text gehört als Text gespeichert, physische Tasten als Tasten. Beide Typen
  werden gebraucht.

## Datenablage

Makros liegen als editierbares JSON unter `~/.transcriptor/macros/`, Unterordner sind
Kategorien. **Das Dateisystem ist die einzige Wahrheit** — keine Datenbank, keine
Index-Datei, kein `name`-Feld im JSON (der Dateiname ist die Identität). Die Editierbarkeit
der Datei von Hand ist eine Kernanforderung, der mehrere Designentscheidungen untergeordnet
sind; sie darf nicht für Bequemlichkeit geopfert werden.
