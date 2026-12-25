# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Geltungsbereich

Für Repeato gilt der volle Slice-Zyklus unten. Für Einzelskripte und
Wegwerf-Prototypen gilt die Kurzform: Plan → Implementierung → manueller Test
→ Commit. Im Zweifel einmal nachfragen, welche Form gilt.

## Workflow

Zyklus pro Slice:

Plan → Freigabe → Implementierung → Testen (automatisiert und manuell)
→ `/clear` → Refactoring → Commit & Push → CI läuft → grün?
→ `/clear` → nächster Slice

- Bei neuen Features: erst Plan-Mode nutzen, Recherche + Plan
  in `docs/plan.md` festhalten, bevor Code geschrieben wird
- Nach jeder Planungsrunde: warte auf meine Freigabe,
  bevor du implementierst
- Fortschritt wird in `PROGRESS.md` getrackt – aktualisiere
  sie nach jedem abgeschlossenen Slice
- Vertikale Slices: ein Feature komplett (Frontend+Backend)
  fertigstellen, testen, refactoren, bevor das nächste beginnt
- Nach jedem Edit einer Java-Datei: Ein Hook prüft automatisch, ob der Code kompiliert –
  Fehler müssen behoben sein, bevor der nächste Schritt beginnt. Er läuft nur bei Claudes
  Edit- und Write-Werkzeugen, nicht bei Änderungen per Shell oder von Hand
- Linter ist PMD (`config/pmd.xml`: toter Code, leere `catch`-Blöcke, `System.out`,
  `printStackTrace`). Er läuft in `mvn verify` und in der CI, deshalb vor jedem Commit
  `mvn verify` ausführen
- Tests: TDD – erst Test schreiben, failing bestätigen,
  dann implementieren
- Testphase pro Slice: nach der TDD-Implementierung die
  Testsuite mit Branch-Coverage-Messung laufen lassen und
  offene Zweige im automatisiert testbaren Kern mit gezielten
  Testfällen schließen – Adapter, die nur manuell abnehmbar
  sind (UI, Hardware-/OS-nahe Schnittstellen), bleiben außen vor
- Nach der automatisierten Testphase folgt mein manueller Test
- Schlägt ein Test dauerhaft fehl oder ist eine Lücke nicht sinnvoll
  schließbar: stoppen und mich fragen, nicht eigenmächtig umgehen

## Regeln

- Nie mehr als einen Slice gleichzeitig planen oder bauen
- Architektur- und Pattern-Entscheidungen werden explizit getroffen und in
  `docs/plan.md` begründet, nie implizit nebenbei
- Patterns nur einsetzen, wenn ein konkretes Problem sie rechtfertigt.
  Im Zweifel die einfachere Lösung
- Fehlerbehandlung und Logging folgen dem Konzept in `docs/VISION.md`.
  Keine abweichenden Stile pro Slice
- Neue Abhängigkeiten nur mit Begründung und Rückfrage bei mir
- CI läuft über GitHub Actions (`.github/workflows/`). Vor dem Push sicherstellen,
  dass die Pipeline grün wird. Schlägt CI fehl, gilt der Slice nicht als abgeschlossen

## Git

- Pro Slice ein Branch: `slice/<nummer>-<kurzname>`
- Branch zu Beginn des Slices anlegen, nicht erst beim Commit
- Commits nach Conventional Commits (`feat:`, `fix:`, `refactor:`, `test:`, `chore:`)
- Merge nach `master` nur per PR mit grüner CI
- Ein Slice = ein PR = eine revertierbare Einheit

## Secrets

- Keine Secrets in Code, Commits oder Logs – niemals
- Struktur ohne Werte gehört in `.env.example`, echte Werte nur in `.env` (gitignored)
- CI-Secrets über GitHub Secrets, nicht im Repo
- Wenn du ein Secret brauchst: mich fragen, nicht danach suchen

## Definition of Done

Ein Slice gilt erst als abgeschlossen, wenn alle Punkte erfüllt sind:

- [ ] Tests grün, Branch-Coverage im testbaren Kern geschlossen
- [ ] `mvn verify` ohne Fehler (Kompilieren, Tests, Linter PMD)
- [ ] Keine Secrets im Diff, Logging folgt dem Konzept
- [ ] Manuelle Abnahme durch mich erfolgt
- [ ] Refactoring-Durchlauf gemacht
- [ ] Commit & Push erfolgt, CI grün
- [ ] `docs/PROGRESS.md` aktualisiert
- [ ] Bewusst zurückgestellte Punkte in `docs/PROGRESS.md` als Known Issue vermerkt

Melde einen Slice nicht als fertig, solange ein Punkt offen ist.
Nenne stattdessen, was fehlt.

## Wichtige Dateien

Es gibt genau **drei** dieser Dateien, und sie werden nicht pro Feature neu angelegt:

- **`docs/plan.md`** – der Schlachtplan des Projekts: Spezifikation, getroffene
  Entscheidungen samt Begründung, bewusste Auslassungen, Umsetzungsreihenfolge.
  Wächst mit dem Projekt. Neue Features werden **hier ergänzt**, statt in einer
  eigenen Datei geplant zu werden.
- **`PROGRESS.md`** – Fortschritts-Tracking über alle Features: Slice-Status,
  manuelle Abnahme, offene Entscheidungen, Abweichungen vom Plan, Known Issues.
- **`docs/VISION.md`** – projektweite Konventionen für alle Slices: Fehler & Logging,
  Secrets. Bei Session-Start lesen.

Kurz: `docs/plan.md` sagt **was und warum**, `PROGRESS.md` sagt **wie weit**,
`docs/VISION.md` sagt **nach welchen Regeln**.

## Stand des Projekts

Umsetzung läuft in vertikalen Slices nach `docs/plan.md` Abschnitt 22. Aktueller Stand
steht in `docs/PROGRESS.md`.

**`docs/plan.md` ist die maßgebliche Spezifikation.** Vor jeder Umsetzungsarbeit lesen.
Das Dokument enthält bewusst getroffene Entscheidungen mit Begründung, einen Abschnitt
„bewusst nicht im MVP" und eine empfohlene Umsetzungsreihenfolge (Abschnitt 22). Was dort
als bewusste Auslassung markiert ist, ist entschieden — nicht vergessen. Weicht eine
Umsetzung davon ab, gehört die Abweichung mit dem Nutzer besprochen und in `plan.md`
nachgezogen, statt sie im Code zu verstecken.

Kommunikation mit dem Nutzer und Dokumentation auf **Deutsch**.

## Entwicklungsumgebung — kritische Einschränkung

Es wird auf **zwei Maschinen** gearbeitet. Welche gerade läuft, zeigt `/etc/os-release`
(bzw. ob `http_proxy` gesetzt ist):

| | Rechner A | Rechner B (VirtualBox-VM) |
|---|---|---|
| System | Ubuntu 24.04, GNOME auf Wayland | Ubuntu 26.04, GNOME 50 auf Wayland |
| Xorg-Sitzung für manuelle Tests | `ubuntu-xorg.desktop` (GNOME unter Xorg) | nur **XFCE** (`xfce.desktop`, nachinstalliert) — GNOME 50 kann kein Xorg mehr |
| Proxy | `proxy.itm.bfw:3128` (`http(s)_proxy` gesetzt); für Maven `<proxies>`-Eintrag in `~/.m2/settings.xml` | keiner |
| Java/Maven | Temurin JDK 21 + Maven via SDKMAN (Slice S0) | Temurin 21.0.13 + Maven 3.10.3 via SDKMAN (eingerichtet 2026-12-19) |

Für beide gilt:

- **Globale Input-Hooks (JNativeHook), `java.awt.Robot` und `Robot.createScreenCapture`
  lassen sich unter Wayland nicht verifizieren.** Dort sind globale Eingaben abgeriegelt;
  über XWayland erreicht man weder systemweite Aufzeichnung noch native Wayland-Anwendungen,
  und Screenshots liefern oft schwarze Bilder.
- **Niemals behaupten, Aufnahme oder Wiedergabe funktioniere, weil der Code kompiliert.**
  Alles jenseits der Unit-Tests muss der Nutzer manuell abnehmen — die Abnahmeliste steht
  in `plan.md`, Abschnitt 18.
- Der Nutzer meldet sich für manuelle Tests in der **Xorg-Sitzung** des jeweiligen Rechners
  an (siehe Tabelle), oder testet auf Windows. Vor Aussagen über die aktuelle Sitzung
  `XDG_SESSION_TYPE` prüfen.
- **Linux ist die Hauptplattform, Windows wird ebenfalls unterstützt** (`plan.md` §2).
- **Die Barrierefreiheits-Schnittstelle AT-SPI ist dagegen auch unter Wayland testbar** — sie
  läuft über einen eigenen D-Bus, unabhängig von X11/Wayland (`plan.md` §35).

**Java und Maven kommen auf beiden Rechnern aus SDKMAN** (`~/.sdkman/`). In
nicht-interaktiven Shells (z. B. Claude Codes Bash-Tool) wird `~/.bashrc` nicht gesourced,
PATH enthält `java`/`mvn` also nicht automatisch. Vor jedem `mvn`/`java`-Aufruf:

```bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
```

## Befehle

```bash
mvn test                                  # alle Tests
mvn test -Dtest=CompactorTest             # eine Testklasse
mvn test -Dtest=CompactorTest#erkenntHotkey  # eine einzelne Testmethode
mvn package                               # ausführbares JAR bauen
mvn verify                                # Tests, JAR und Linter (PMD) – vor jedem Commit
java -jar target/repeato-*.jar       # starten (braucht grafische Sitzung)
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

Makros liegen als editierbares JSON unter `~/.repeato/macros/`, Unterordner sind
Kategorien. **Das Dateisystem ist die einzige Wahrheit** — keine Datenbank, keine
Index-Datei, kein `name`-Feld im JSON (der Dateiname ist die Identität). Die Editierbarkeit
der Datei von Hand ist eine Kernanforderung, der mehrere Designentscheidungen untergeordnet
sind; sie darf nicht für Bequemlichkeit geopfert werden.
