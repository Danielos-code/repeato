# PROGRESS.md — Fortschritts-Tracking

Lebende Datei. Wird **nach jedem abgeschlossenen Slice** aktualisiert.
Spezifikation ist `docs/plan.md`; diese Datei sagt nur, **wie weit** es ist.

**Status:** ⬜ offen · 🟡 in Arbeit · ✅ fertig · ⏸️ zurückgestellt · ❌ verworfen

Ein Slice gilt erst als ✅, wenn er implementiert, getestet, refactored und
lint-frei ist — und bei allem jenseits der Unit-Tests zusätzlich **vom Nutzer
manuell abgenommen** (siehe Abschnitt „Manuelle Abnahme").

---

## Aktueller Stand

| | |
|---|---|
| **Aktiver Slice** | S32 · CD, Teil Linux: Release-Entwurf mit `.deb` per Tag — abgenommen 2026-12-30, refactored; PR und CI offen |
| **Zuletzt abgeschlossen** | S31 · Echter Linter (PMD) statt reiner Kompilierprüfung (abgenommen 2026-12-25, PR #11, CI grün); davor S30 · Fehler & Logging nachziehen, Teil UI (abgenommen 2026-12-25, PR #10, CI grün); davor S29 · Fehler & Logging nachziehen, Teil Kern (abgenommen 2026-12-22, PR #9, CI grün); davor S28 · Bugfix Rechtsklick wird als Rechtsklick aufgenommen (abgenommen 2026-12-22, PR #8); davor S27 · Bugfix Aufnahme behält Pausen am Anfang und Ende (abgenommen 2026-12-22); davor S26 · Bugfix geplanter Lauf nur, wenn Repeato frei ist (abgenommen 2026-12-21); davor S22 · `CLICK_ELEMENT` Aufnahme (abgenommen 2026-12-21); davor S25 · Bugfix Wiedergabe des falschen Makros (abgenommen 2026-12-21); davor S24 · Bugfix unvollständige Dateien (abgenommen 2026-12-21); davor S23 · Bugfix Dateirechte und Zeitplaner (abgenommen 2026-12-21); davor S21 · `CLICK_ELEMENT` Wiedergabe (abgenommen 2026-12-18); davor S20 · AT-SPI-Spike und S19 · Bugfix Umbenennen (2026-12-18); davor S14, S18 und Zusammenführung mit dem GitHub-Stand (abgenommen 2026-12-18) |
| **Nächster Schritt** | S32: PR, CI, Merge, dann Tag `v0.4.0` auf `master`; KI-21 später |
| **Blockiert durch** | nichts |
| **CI** | `.github/workflows/test.yml` läuft seit 2026-09-13 bei jedem PR und jedem Push auf `master` (`docs/plan.md` §25), seit S31 mit `mvn verify` — deckt nur die automatisiert testbare Kern-Logik ab, ersetzt nicht die manuelle Abnahme unten |

**Gesamt:** 10 von 10 MVP-Slices abgeschlossen. S10 und S11 (beide Nachtrag-Slices, nach
`docs/plan.md` §23/§24) sowie die gesamte S-UI-Reihe (S-UI0–S-UI8, UI-Redesign nach §26) sind
implementiert **und vom Nutzer manuell abgenommen (2026-09-17)**. Auch der
Mehrmonitor-Nachtest (Abnahmeliste Punkt 24) ist seit 2026-12-14 abgenommen — die manuelle
Abnahmeliste ist damit vollständig.

---

## Slices

Vertikal geschnitten gemäß Workflow. Die Reihenfolge folgt `docs/plan.md`
Abschnitt 22, ist aber zu Slices gebündelt: S0/S1 sind gemeinsames Fundament
und nicht sinnvoll vertikal teilbar, ab S2 ist jeder Slice für sich benutzbar.

| # | Slice | Status | Ergebnis, an dem man ihn misst |
|---|---|---|---|
| S0 | Toolchain & Projektgerüst | ✅ | `mvn test` läuft grün durch |
| S1 | Datenmodell, JSON, Koordinaten | ✅ | Makrodatei lässt sich schreiben und fehlerfrei zurücklesen |
| S2 | Wiedergabe end-to-end | ✅ | Handgeschriebenes JSON steuert die echte Maus |
| S3 | Aufnahme end-to-end | ✅ | Aufnehmen → speichern → abspielen ergibt dasselbe Ergebnis |
| S4 | Ablage & Oberfläche | ✅ | Makros im Baum verwalten und per Knopf starten |
| S5 | Steuerung & Not-Aus | ✅ | `Pause` stoppt jederzeit, ohne hängende Tasten |
| S6 | Schritt-Editor | ✅ | Aufnahme in der UI nachbearbeiten und speichern |
| S7 | Klick-Screenshots | ✅ | Schrittliste zeigt, worauf geklickt wurde |
| S8 | Zeitplan & Autostart | ✅ | Makro startet zur geplanten Zeit mit Vorwarnung |
| S9 | Einstellungen, Logging, Abnahme | ✅ | Manuelle Abnahmeliste vollständig durch |
| S10 | Menü, Ansichtsmodus, Speicherort | ✅ | Menüreihenfolge, Speicherort-Dialog manuell abgenommen (Kompakt-Modus-Teil durch S-UI6 ersetzt) |
| S11 | Native Windows-Paketierung (jpackage) | ✅ | Installer installiert und startet Repeato ohne separat installiertes Java |
| S-UI0 | UI-Redesign: Doku (`docs/plan.md` §26) | ✅ | §26 + §23-Korrektur stehen, Slices unten angelegt |
| S-UI1 | Design-Fundament + Werkzeugleiste (Mockup 1a Teil 1) | ✅ | `RepeatoTheme`/`ToggleSwitch`/`SegmentedControl`/`Badge` stehen, Werkzeugleiste im neuen Look — implementiert, gebaut, per Screenshot gegen Mockup geprüft, vom Nutzer manuell abgenommen (2026-09-17) |
| S-UI2 | Hauptfenster fertigstellen (Mockup 1a Teil 2) | ✅ | Baum (Kategorien + Schritt-Zähler), Schrittliste (alternierend + Monospace), Kopfzeile, Statuszeile im neuen Look — implementiert, gebaut, per Screenshot geprüft, vom Nutzer manuell abgenommen (2026-09-17) |
| S-UI3 | Aufnahme-Leiste + Countdown-Overlay (Mockup 1c, 1d) | ✅ | Schwebende Leiste, Countdown-Karte und neues Vorwarnfenster ersetzen den Status-Label-Countdown — implementiert, gebaut, per Screenshot gegen die Mockups geprüft, vom Nutzer manuell abgenommen (2026-09-17) |
| S-UI4 | Schritt-Editor (Mockup 1h) | ✅ | `ActionEditDialog` im neuen Look, plus Duplizieren/Verschieben/Löschen direkt im Dialog — implementiert, gebaut, `mvn test` grün (258 Tests), vom Nutzer manuell abgenommen (2026-09-17) |
| S-UI5 | Einstellungen (Mockup 1f) | ✅ | `SettingsDialog` als `JDialog` mit Seiten-Navigation — implementiert, gebaut, per Screenshot gegen Mockup 1f geprüft (Hell-Theme), vom Nutzer manuell abgenommen (2026-09-17) |
| S-UI6 | Kompakt-Modus + Tray (Mockup 1g) | ✅ | Kompakt-Karte als eigenes schwebendes Fenster (beide Themes) statt geschrumpftem Hauptfenster; Tray-„Öffnen" respektiert Kompakt-Modus — implementiert, `mvn test` grün (261 Tests), vom Nutzer manuell abgenommen (2026-09-17) |
| S-UI7 | Zeitplan-Übersicht (Mockup 1e) | ✅ | `ScheduleOverviewDialog` über alle Makros, `active`/`lastRunAt` runden — implementiert, `mvn test` grün (277 Tests), vom Nutzer manuell abgenommen (2026-09-17) |
| S-UI8 | Feinschliff UI-Redesign | ✅ | Gemeinsames Abstands-/Typografie-Raster, zwei Dunkel-Theme-Bugfixes, Radius-Korrektur, Zustandsfarben-Konsolidierung, `ScheduleDialog`/`ScheduleEntryEditDialog` neu gebaut — implementiert, `mvn test` grün (280 Tests), vom Nutzer manuell abgenommen (2026-09-17) |
| S12 | Makro-Aufruf `RUN_MACRO` (`docs/plan.md` §27) | ✅ | Ein Makro ruft ein anderes als Baustein auf; kaputte Verweise und Zyklen verhindern den Start — Play spielt den Bearbeitungsstand; vom Nutzer manuell abgenommen (2026-12-15) |
| S13 | Stopp-Klick aus der Aufnahme verwerfen (`docs/plan.md` §28) | ✅ | Bugfix aus der S12-Abnahme: per Klick gestoppte Aufnahmen endeten mit hängendem `MOUSE_DOWN`; abgebrochenes Verwerfen hinterließ Klicks mitten im Makro — vom Nutzer manuell abgenommen (2026-12-15) |
| S14 | Makros und Kategorien löschen (`docs/plan.md` §29) | ✅ | Rechtsklick → „Löschen…“ an Makro und Kategorie, in den Papierkorb, Zeitpläne werden mitgelöscht, Aufrufer gewarnt — implementiert, `mvn test` grün (370 Tests), vom Nutzer manuell abgenommen (2026-12-18) |
| S15 | Hilfe-Tooltips (`docs/plan.md` §30) | ✅ | Erklärende Tooltips an Schaltflächen, Menüs und Einstellungen; Aufnahme/Wiedergabe/Stopp nennen ihr Tastenkürzel — `mvn test` grün (378 Tests), vom Nutzer manuell abgenommen (2026-12-15) |
| — | App-Logo (`docs/plan.md` §31) | ✅ | Eigenes Icon für Fenster, Tray und Installer (GitHub-Stand, 2026-10-26) |
| S16 | Makro löschen, erste Fassung (`docs/plan.md` §32) | ✅ | Auf GitHub als „S12“ — durch S14 ersetzt; übrig bleiben Entf-Taste und das Nachziehen der Zeitpläne beim Umbenennen/Verschieben |
| S17 | Makro-Beschreibung bearbeiten (`docs/plan.md` §33) | ✅ | Auf GitHub als „S13“ — „Name und Beschreibung…“ im Kontextmenü, Beschreibungsfeld beim Speichern einer Aufnahme |
| S18 | Native Linux-Paketierung `.deb` (`docs/plan.md` §34) | ✅ | `.deb` mit gebündelter Runtime, Menüeintrag, Wayland-Hinweis; Autostart-Fix für installierte Apps (auch Windows) — implementiert, `.deb` gebaut und statisch geprüft, `mvn test` grün (413 Tests), vom Nutzer manuell abgenommen (2026-12-18) |
| — | Zusammenführung mit dem GitHub-Stand | ✅ | `lokal-dez` + `origin/master` zusammengeführt, `mvn test` grün (391 Tests) — vom Nutzer manuell abgenommen (2026-12-18) |
| S19 | Bugfix: offenes, geändertes Makro umbenennen/verschieben (`docs/plan.md` §33, „Offener Fund“) | ✅ | Ungespeicherte Änderungen bleiben nach Umbenennen/Verschieben erhalten, keine „Verwerfen?“-Rückfrage, „Speichern“ schreibt an den neuen Pfad — implementiert, `mvn test` grün (416 Tests), vom Nutzer manuell abgenommen (2026-12-18) |
| S20 | AT-SPI-Spike: Elemente in Firefox aus Java finden und auslösen (`docs/plan.md` §35) | ✅ | Durchstich gelungen unter Xorg **und Wayland**: aus Java Textfeld und Button einer Webseite in Firefox per Selektor gefunden, gefüllt, ausgelöst, Ergebnis gelesen; GTK4 ebenso. Spike-Code gelöscht (2026-12-18) |
| S21 | `CLICK_ELEMENT`: Wiedergabe mit Koordinaten-Rückfall (`docs/plan.md` §36) | ✅ | Ein von Hand geschriebener Selektor löst in Firefox Button und Link per AT-SPI aus, unter Wayland und Xorg; fehlt das Element, wird auf die Koordinaten geklickt — `mvn test` grün (484 Tests), vom Nutzer manuell abgenommen inkl. `.deb` (2026-12-18) |
| S22 | `CLICK_ELEMENT`: Aufnahme speichert den Selektor (`docs/plan.md` §36) | ✅ | Aufgenommener Klick in Firefox wird zu `CLICK_ELEMENT` und läuft nach Fensterverschiebung weiter |
| S23 | Bugfix: Dateirechte (KI-1) und Zeitplaner (KI-2) (`docs/plan.md` §37) | ✅ | `~/.repeato` ist nach dem Start nur für den Besitzer zugänglich; ein defekter Zeitplan-Eintrag stoppt die übrigen nicht — implementiert, `mvn test` grün (497 Tests), vom Nutzer manuell abgenommen (2026-12-21) |
| S24 | Bugfix: unvollständige, von Hand bearbeitete Dateien (KI-11, KI-12) (`docs/plan.md` §38) | ✅ | Repeato startet auch mit leeren oder unvollständigen Makro- und Zeitplan-Dateien; die Zeitplan-Dialoge zeigen „unvollständig“ — implementiert, `mvn test` grün (514 Tests), vom Nutzer manuell abgenommen (2026-12-21) |
| S25 | Bugfix: „Wiedergabe“ spielt immer das angezeigte Makro (KI-14) (`docs/plan.md` §39) | ✅ | Nach einem Ladefehler ist kein Makro mehr geladen; es startet das Makro, das die Countdown-Karte nennt — implementiert, vom Nutzer manuell abgenommen (2026-12-21) |
| S26 | Bugfix: geplanter Lauf nur, wenn Repeato frei ist (KI-15) (`docs/plan.md` §40) | ✅ | Ein fälliger Lauf wird während Aufnahme, Wiedergabe oder Countdown übersprungen und gemeldet; im Vorwarnfenster startet nichts anderes |
| S27 | Bugfix: Aufnahme behält Pausen am Anfang und Ende (KI-19) (`docs/plan.md` §41) | ✅ | Pause vor dem ersten Schritt wird `delay`, Pause vor dem Stopp ein `WAIT` am Ende; beim Stopp per Klick fällt nur die Anfahrt nach dem letzten Stillstand weg |
| S28 | Bugfix: Rechtsklick wird als Rechtsklick aufgenommen (KI-20) (`docs/plan.md` §42) | ✅ | `NativeMouseEvent.BUTTON2` ist rechts, `BUTTON3` Mitte; gespeicherte Makros werden nicht umgeschrieben |
| S29 | Fehler & Logging nachziehen, Teil Kern (KI-6 bis KI-9) (`docs/plan.md` §43) | ✅ | Player-Fehler mit Stacktrace im Log, `MacroLinkException` mit `cause`, verschluckte Fehler begründet, globaler `UncaughtExceptionHandler` |
| S30 | Fehler & Logging nachziehen, Teil UI (KI-3 bis KI-5) (`docs/plan.md` §44) | ✅ | Jeder in der UI gefangene Fehler wird geloggt und per Dialog oder Statuszeile gemeldet; Startfehler erscheinen in der Statuszeile |
| S31 | Echter Linter statt reiner Kompilierprüfung (`docs/plan.md` §45) | ✅ | PMD mit kleinem Regelsatz lässt `mvn verify` und die CI bei Funden scheitern; der Hook erkennt Kompilierfehler auch in neuen Dateien |
| S32 | CD, Teil Linux: Release-Entwurf mit `.deb` per Tag (`docs/plan.md` §46) | 🟡 | Ein Tag `v<version>` erzeugt auf GitHub einen Release-Entwurf mit installierbarem `.deb`; ein falscher Tag bricht ab |

Plan-Details: `~/.claude/plans/cryptic-juggling-lampson.md` sowie `docs/plan.md` §26.

---

## S0 · Toolchain & Projektgerüst ✅

- [x] Temurin JDK 21 installiert (21.0.12-tem via SDKMAN, kein sudo nötig)
- [x] Maven installiert (3.9.16 via SDKMAN)
- [x] Maven-Projekt angelegt, Java 21 als Target (`pom.xml`, `maven.compiler.release=21`)
- [x] Abhängigkeiten eingebunden (Jackson, JNativeHook, FlatLaf, SLF4J/Logback, JUnit 5)
- [x] Versionen der Abhängigkeiten gegen aktuelle Releases geprüft → `docs/plan.md` §20.4
- [x] Paketname festgelegt → offene Frage `docs/plan.md` §20.1: `org.repeato`
- [x] Leerer Testlauf grün (`mvn test` → BUILD SUCCESS)

**Hinweis Entwicklungsmaschine:** SDKMAN installiert JDK/Maven nach `~/.sdkman/`, ohne
Login-Shell-Sourcing ist das PATH nicht automatisch gesetzt — vor `mvn`/`java`-Aufrufen in
nicht-interaktiven Shells `source ~/.sdkman/bin/sdkman-init.sh` nötig. Zusätzlich läuft die
Maschine hinter einem HTTP-Proxy (`proxy.itm.bfw:3128`), der für Maven separat in
`~/.m2/settings.xml` eingetragen wurde (curl/apt lesen die Umgebungsvariablen automatisch,
Maven nicht).

## S1 · Datenmodell, JSON, Koordinaten ✅

Läuft vollständig auf der Wayland-Maschine. Keine manuelle Abnahme nötig.

**Aktionstypen** (`docs/plan.md` §5)
- [x] `MOVE` · `CLICK` · `DRAG` · `SCROLL`
- [x] `MOUSE_DOWN` / `MOUSE_UP`
- [x] `KEY_PRESS` · `KEY_DOWN` / `KEY_UP` · `HOTKEY`
- [x] `TYPE_TEXT` · `WAIT`
- [x] Gemeinsame Felder: `delay`, `coordinateMode`-Override, `thumb` (auf `Action`-Basisklasse)

**Serialisierung**
- [x] Kopfdaten (`formatVersion`, `coordinateMode`, `recordedScreens`, …) → `org.repeato.model.Macro`
- [x] Polymorphe Auflösung über `type` (offene Registry via `@JsonSubTypes`, kein Enum → Invariante 3)
- [x] Rundlauf-Test über alle Aktionstypen (`ActionJsonRoundTripTest`)
- [x] Unbekannt hohe `formatVersion` wird mit klarer Meldung abgelehnt, nicht geraten (`MacroCodec` prüft vor der eigentlichen Deserialisierung)

**Koordinaten** (`docs/plan.md` §6)
- [x] `ABSOLUTE`
- [x] `SCREEN_RELATIVE` inkl. Monitorzuordnung über Index
- [x] Fallback auf Primärmonitor bei abweichender Monitoranzahl + Signal (`ScreenResolution.fallbackToPrimary`) — die **sichtbare** Warnung (Log/Statuszeile) folgt erst mit Player (S2) bzw. UI (S4/S9), da es vorher keinen Aufrufer dafür gibt
- [x] Tests für Hin- und Rückrechnung in allen Modi (`CoordinateConverterTest`)

**Fundstelle beim Umsetzen:** Jackson normalisiert `OffsetDateTime` beim Lesen und Schreiben
standardmäßig auf UTC (`ADJUST_DATES_TO_CONTEXT_TIME_ZONE` / `WRITE_DATES_WITH_CONTEXT_TIME_ZONE`),
was den aufgezeichneten Offset in `createdAt` verfälscht hätte. Beide Features sind im
`MacroCodec` deaktiviert; der Rundlauf-Test hat das aufgedeckt.

## S2 · Wiedergabe end-to-end ✅

**Player-Kern** — gegen `InputSink`-Attrappe testbar, `org.repeato.player`
- [x] `InputSink`-Schnittstelle (Invariante 2)
- [x] Einspeisbare Zeitquelle statt direktem `Thread.sleep`
- [x] Abarbeitung aller Aktionstypen
- [x] Sprung auf den Startpunkt vor der ersten Aktion
- [x] Pfadinterpolation über `duration`
- [x] `TYPE_TEXT` zeichenweise, Rückfall auf Zwischenablage bei nicht abbildbaren Zeichen
- [x] **Modifier-Cleanup** bei Stop, Exception, Ende und Shutdown-Hook
- [x] Dry-Run-Modus

Geschwindigkeitsfaktor, Wiederholungen, Pause/Fortsetzen, Delay-Kappung und Countdown
gehören laut Slice-Zuschnitt zu S5 und sind hier bewusst nicht enthalten.

**Robot-Backend** — `org.repeato.backend.robot.RobotInputSink`
- [x] `InputSink`-Implementierung auf `java.awt.Robot`

✅ **Vom Nutzer auf Xorg manuell abgenommen (2026-09-03).** Bekannte Lücke bleibt bestehen:
`Robot` kennt kein horizontales Mausrad; `RobotInputSink.scroll(..., horizontal=true)` wirft
bewusst `UnsupportedOperationException` statt etwas Falsches zu simulieren.

## S3 · Aufnahme end-to-end ✅

**Recorder-Kern** — `org.repeato.recorder`
- [x] `InputSource`-Schnittstelle, `RawEvent`-Modell (sealed interface + Records, nie serialisiert)
- [x] Rohaufzeichnung ohne Verdichtung im Callback (`docs/plan.md` §8) — `Recorder`
- [x] Abtastung Mausbewegung: 15 ms **oder** 5 px, gegen einspeisbare `Clock` getestet

**Compactor** — die aufwendigste reine Logik, höchster Testwert; `Compactor.compact(events,
mode, screens, typeTextCompaction)`, 22 Testfälle
- [x] Hotkey-Faltung (`KEY_DOWN`/`KEY_UP`-Folge → `HOTKEY`), inkl. mehrerer Hotkeys unter
  einem gehaltenen Modifier und korrekter Chronologie bei dazwischenliegenden Ereignissen
  (z. B. Strg gedrückt halten + klicken → kein Hotkey, richtige Reihenfolge/Delays)
- [x] Drag-Faltung (`MOUSE_DOWN` → `MOVE*` → `MOUSE_UP`), Rückfall auf `CLICK` bei
  vernachlässigbarer Bewegung (`MIN_DRAG_DISTANCE_PX`)
- [x] Doppelklick → `CLICK count:2` (`DOUBLE_CLICK_TIME_MS`/`_DISTANCE_PX`)
- [x] `TYPE_TEXT`: ab 3 Zeichen, Abbruch bei >1000 ms Pause, Abbruch bei Backspace (fällt
  automatisch raus, kein Sonderfall nötig)
- [x] Steuertasten (`Enter`, `Tab`, `Esc`, Pfeile, F-Tasten) bleiben eigenständig
- [x] Abschalter `typeTextCompaction`
- [x] Pfadvereinfachung (Douglas-Peucker, `PathSimplifier`), bei `DRAG` deutlich
  zurückhaltender als bei `MOVE` (`DRAG_SIMPLIFY_EPSILON_PX` 0,5 vs. `MOVE_...` 3,0)

Neue Schwellwerte und Begründungen stehen in `docs/plan.md` §8 ("Ergänzung S3-Umsetzung").

**JNativeHook-Backend** — `org.repeato.backend.jnativehook`
- [x] `InputSource`-Implementierung (`JNativeHookInputSource`), reine Übersetzung (Invariante 4)
- [x] Mapping-Tabellen (`JNativeHookKeyMapping`, `JNativeHookMouseMapping`) — referenzieren
  nur `NativeKeyEvent`/`NativeMouseEvent`-Konstanten, keine native Lib nötig, deshalb **ohne
  Bildschirm automatisiert testbar** (Präzisierung in `docs/plan.md` §18)
- [x] Kleines Refactoring: `AwtScreens.current()` als gemeinsamer Helfer für `RobotInputSink`
  und `JNativeHookInputSource` (Duplikation vermieden)

✅ **Vom Nutzer auf Xorg manuell abgenommen (2026-09-03)** (`JNativeHookInputSource` selbst,
Recorder end-to-end).

## S4 · Ablage & Oberfläche ✅

**Store** — gegen ein temporäres Verzeichnis testbar, `org.repeato.store`
- [x] `Store`: Laden/Speichern gegen `~/.repeato/macros/` (`StoreTest`)
- [x] `~/.repeato/` beim ersten Anlegen mit restriktiven Dateirechten — Linux/macOS (POSIX
  `chmod 700`) auf dieser Maschine automatisiert getestet; Windows-ACL-Zweig
  (`DirectoryPermissions`) implementiert, aber ohne Windows-Maschine nicht verifizierbar
- [x] Ordnerstruktur als Kategorien, kein Index (`docs/plan.md` §12) — `Store.listTree()`,
  filtert `.thumbs`-Ordner und Nicht-Makro-Dateien
- [x] Umbenennen und Verschieben — `Store.rename()`/`Store.move()`, getestet
- [x] Erkennung externer Änderungen über Änderungszeitpunkt beim Speichern —
  `ExternalChangeException`, getestet

**UI** — Swing + FlatLaf, `org.repeato.ui` (+ Einstiegspunkt `org.repeato.Main`). Reine
Datenadapter (`MacroTreeModel`, `ActionTableModel`) sind automatisiert getestet; der Rest ist
Swing-Verdrahtung und damit nur manuell abnehmbar (`CLAUDE.md`) — auf dieser Maschine läuft
aktuell aber eine Xorg-Sitzung, deshalb per Screenshot (`java.awt.Robot.createScreenCapture`)
selbst gegengeprüft: App startet, Baum zeigt Kategorien/Makros korrekt, Auswahl lädt
Kopfdaten + Schrittliste richtig befüllt.
- [x] Swing + FlatLaf, hell/dunkel — `MainFrame`/`Main` starten mit `FlatLightLaf`; Umschalten
  auf `FlatDarkLaf` über Menü „Ansicht"
- [x] Ordnerbaum links, Schrittliste rechts, Werkzeugleiste, Statuszeile
- [x] Tray-Icon mit Zustandsfarbe, Fenster schließen ≠ App beenden — `TrayIconController`
- [x] Aufnahme/Wiedergabe über die Werkzeugleiste (nutzt die bestehenden S2/S3-Kerne gegen
  Robot/JNativeHook)
- [x] Umbenennen/Verschieben über Kontextmenü im Baum

✅ **Vom Nutzer manuell abgenommen (2026-09-03)**: Aufnahme über den Aufnahme-Knopf inkl.
Speichern-Dialog, Wiedergabe über den Wiedergabe-Knopf, Tray-Icon-Verhalten, Dunkles-Thema-
Umschalten, Umbenennen/Verschieben per Rechtsklick im Baum.

## S5 · Steuerung & Not-Aus ✅

Implementiert, lint-frei, `mvn test` grün, vom Nutzer manuell in einer Xorg-Sitzung
abgenommen (2026-09-04) — siehe „Manuelle Abnahme" unten, Punkte 8, 11–15.

- [x] Globale Hotkeys `Strg+Alt+R` / `Strg+Alt+P` / `Pause` — `org.repeato.control.HotkeyDispatcher`,
  fest verdrahtet in `Main`; Konfigurierbarkeit über `settings.json` bleibt S9
- [x] **Echo-Unterdrückung** zwischen Player und Hook — `EchoSuppressor` +
  `EchoSuppressingInputSink` (Dekorator um `RobotInputSink`, `Player` selbst unverändert)
- [x] **Selbstfilterung** der eigenen Steuertasten inkl. `KEY_UP` — `ControlCenter` entfernt
  rückwirkend die bereits durchgereichten Chord-Tasten aus dem `Recorder`
  (`Recorder.removeKeyDownEvents`) und unterdrückt die folgenden Loslass-Ereignisse; bewusst
  kein proaktives Buffering (Begründung in `HotkeyDispatcher`-Klassendoc — hätte die
  Aufnahme-Reihenfolge bei „Taste halten und klicken" verfälscht)
- [x] Aufnahme und Wiedergabe gegenseitig gesperrt — `MainFrame`: `recording`/`playing`-Flags,
  beide Richtungen sowohl über Knöpfe als auch über Hotkeys geprüft
- [x] Not-Aus: `volatile` Flag + `interrupt()` aus laufendem `sleep`, wirkt jetzt zusätzlich
  aus einer laufenden Pause (`Player.pauseLock.notifyAll()`)
- [x] Geschwindigkeitsfaktor inkl. Untergrenze 5 ms — `Player.scaledWait`
- [x] Wiederholungen fest/endlos, Pause dazwischen (Standard 500 ms) — äußere Schleife in `Player.play`
- [x] Pausieren und Fortsetzen — `Player.requestPause/requestResume`, Wirkung zwischen Aktionen
- [x] Delay-Kappung — `PlaybackOptions.delayCapMs`, vor der Geschwindigkeitsskalierung angewendet
- [x] Countdown 3-2-1 vor Aufnahme und manueller Wiedergabe — `ui.CountdownRunner`, über
  Stop-Knopf abbrechbar

**Architektur-Notiz:** der globale JNativeHook wird jetzt einmalig für die App-Lebensdauer
registriert (`MainFrame.installGlobalHook()`, aufgerufen aus `Main`), nicht mehr pro
Aufnahme — sonst könnten die Hotkeys außerhalb einer Aufnahme nicht reagieren. Der einzige
je übergebene Listener ist `org.repeato.control.ControlCenter`, der an Echo-Unterdrückung,
Hotkey-Erkennung und einen optional laufenden `Recorder` auffächert. Neues Paket
`org.repeato.control` (`EchoSuppressor`, `EchoSuppressingInputSink`, `HotkeyDispatcher`,
`ControlCenter`), vollständig ohne Bildschirm testbar.

## S6 · Schritt-Editor ✅

Implementiert, lint-frei, `mvn test` grün (TDD für die Modell-Mutationen). Vom Nutzer
manuell abgenommen (2026-09-04).

- [x] Schrittliste mit allen Feldern — bestehende `ActionTableModel`-Spalten (`#`, Typ,
  Delay, Details), jetzt mutable statt read-only
- [x] Schritt löschen — `ActionTableModel.delete`, „Löschen"-Knopf in neuer
  Editor-Werkzeugleiste unter der Schrittliste
- [x] Wartezeit, Text und Koordinaten bearbeiten — neuer `ActionEditDialog`:
  Delay immer editierbar, `TYPE_TEXT` zusätzlich mit Textfeld, `CLICK`/`MOUSE_DOWN`/
  `MOUSE_UP` (gemeinsame Basis `PointerAction`) zusätzlich mit X/Y. Aufruf über
  „Bearbeiten…"-Knopf oder Doppelklick auf eine Zeile.
- [x] Verschieben per Hoch/Runter — `ActionTableModel.moveUp`/`moveDown`, „▲"/„▼"-Knöpfe,
  an den Rändern deaktiviert
- [x] Explizites Speichern, Sternchen bei ungespeicherten Änderungen — „Speichern"-Knopf
  baut eine Kopie des `Macro` mit `ActionTableModel.snapshot()` und nutzt die bereits aus
  S4 vorhandene `saveCurrent(Macro)`; `MainFrame.updateTitle()` hängt „ *" an den
  Fenstertitel, solange `dirty == true`
- [x] Warnung bei extern geänderter Datei — bereits vorhandene `ExternalChangeException`-
  Behandlung in `saveCurrent`, jetzt erstmals verdrahtet
- [x] Zusätzlich (nicht explizit in §14, aber zum Schutz vor Datenverlust nötig): Wechsel im
  Makrobaum bei ungespeicherten Änderungen fragt nach, ob verworfen werden soll

**Scope-Entscheidung (mit Nutzer geklärt, 2026-09-04):** Koordinaten-Bearbeitung gilt nur
für Punkt-Aktionen mit einfachem `x`/`y` (`CLICK`, `MOUSE_DOWN`, `MOUSE_UP`). `DRAG`/`MOVE`
tragen einen verdichteten `path[]` aus der Douglas-Peucker-Vereinfachung — den nur über
UI-Endpunkte zu ändern würde einen inkonsistenten Pfad erzeugen. Dort bleibt nur `delay`
editierbar; der Pfad ist bei Bedarf von Hand im JSON änderbar.

Nicht enthalten (bewusst, `docs/plan.md` §19): Drag-and-drop, Mehrfachauswahl,
Undo/Redo, Suchen/Ersetzen.

## S7 · Klick-Screenshots ✅

Implementiert, `mvn test` grün (159 Tests), lint-frei. ✅ **Vom Nutzer auf Windows/Xorg manuell
abgenommen (2026-09-08)** (Abnahmeliste unten, Punkte 16 und 18).

- [x] Ausschnitt (120×80) **vor** dem Klick aufnehmen — neue Schnittstelle
  `org.repeato.recorder.ScreenCapture` (Architekturregel 2, analog `InputSource`/`InputSink`),
  Implementierung `backend.robot.RobotScreenCapture` auf `Robot.createScreenCapture`. Erfassung
  synchron in `Recorder.onMouseDown`, vor dem Einreihen des Ereignisses — einzig möglicher
  Zeitpunkt, um die Klick-Reaktion nicht schon im Bild zu haben. `Recorder.thumbnails()` läuft
  parallel zu `events()`. `Compactor` bekommt einen zweiten Overload
  `compact(events, thumbnails, mode, screens, typeTextCompaction)` (der bestehende
  4-Parameter-Overload bleibt unverändert, alle 22 S3-Testfälle unangetastet) und ordnet das
  Bild über eine `IdentityHashMap<MouseDownEvent, BufferedImage>` (Objektidentität, keine
  Kollisionsgefahr bei wertgleichen Down-Events) der entstehenden `ClickAction`/`DragAction`/
  `MouseDownAction` zu. Bei Doppelklick-Merge bewusst das Bild des **ersten** Klicks.
- [x] Ablage im Nebenordner `<makro>.thumbs/`, Referenz über `thumb` — `Store.createNew`
  schreibt jede `Action.capturedThumbnail` (neues, nie serialisiertes `@JsonIgnore`-Feld auf
  `Action`) als `%04d.png` (1-basierter Index in der Aktionsliste, passend zum Beispiel in
  `plan.md` §11) und setzt `thumb`; der Ordner wird nur bei mindestens einem Screenshot
  angelegt. `Store.rename`/`Store.move` verschieben einen vorhandenen `.thumbs`-Ordner jetzt
  mit (vorheriger TODO-Kommentar im Code aufgelöst) — kein Fehler, wenn keiner existiert.
- [x] Vorschau in der Schrittliste — `ActionTableModel` bekommt eine fünfte Spalte
  (`getColumnClass` liefert `Icon.class`, JTables Standardrenderer für Icons reicht, keine
  eigene `TableCellRenderer`-Klasse nötig), lädt/skaliert (60×40) und cached pro Dateiname
  über `thumbnailIcon(row)`; `MainFrame` setzt beim Laden `setThumbsDir(store.thumbsDir(...))`.
- [x] Makro läuft weiter, wenn der Ordner fehlt — `thumbnailIcon` fängt `IOException`/fehlende
  Datei ab und liefert `null` (leere Zelle), kein Absturz; Playback selbst liest `thumb`
  ohnehin nie (nur Anzeige).
- [x] In den Einstellungen abschaltbar — Toolbar-Checkbox „Screenshots" (Standard an), gleiches
  Muster wie `Dry-Run`/`Endlos`; echte Persistenz in `settings.json` folgt erst mit S9.

**Neue Tests:** `RecorderTest` (2), `CompactorTest` (5), `StoreTest` (5), `ActionTableModelTest`
(5) — alle gegen Attrappen/Testbilder, ohne Bildschirm. `RobotScreenCapture` selbst ist wie
`RobotInputSink` **nur manuell verifizierbar** (`docs/plan.md` §18).

## S8 · Zeitplan & Autostart ✅

Implementiert, `mvn test` grün (189 Tests), `mvn package` baut. ✅ **Vom Nutzer auf
Windows/Xorg manuell abgenommen (2026-09-08)** (Abnahmeliste unten, Punkte 17 und 19).

- [x] `~/.repeato/schedule.json`, getrennt von den Makrodateien — neues Paket
  `org.repeato.schedule` (Kern, kein Swing): `ScheduleEntry` als **geschlossene** (`sealed`,
  anders als `Action`s offene Registry) Hierarchie `OnceSchedule`/`DailySchedule`/
  `WeeklySchedule`, `ScheduleCodec` (Jackson-Setup 1:1 aus `MacroCodec` übernommen),
  `ScheduleStore` liest/schreibt immer die ganze Liste, wie `Store` es für Makros tut.
- [x] Einmalig / täglich / wöchentlich (keine Cron-Syntax) — siehe oben.
- [x] Berechnung des nächsten Ausführungszeitpunkts, gegen einspeisbare Uhr getestet —
  `ScheduleCalculator` (reine Funktion) plus ein drittes, eigenes Zeit-Interface
  `ScheduleClock` (`ZonedDateTime now()`), bewusst getrennt von `player.TimeSource`
  (sleep-basiert) und `recorder.Clock` (`long millis()`).
- [x] Verpasste Läufe protokollieren und **überspringen**, nicht nachholen — `Scheduler.tick()`
  vergleicht bei jedem Aufruf den zuletzt gespeicherten Prüfzeitpunkt (`lastCheckedAt`, eigene
  Datei `schedule-state.json`, getrennt von `schedule.json` um Read-Modify-Write-Kollisionen
  zwischen UI- und Scheduler-Thread zu vermeiden) gegen `clock.now()`: normale Tick-Abstände
  lösen `onDue` aus, große Lücken (App war zu, Rechner hat geschlafen) lösen `onMissed` aus,
  ohne den Lauf nachzuholen. Ein `ScheduledExecutorService` in `Main` tickt alle 20s.
- [x] Verwaiste Einträge beim Start sichtbar markieren — reine Anzeige-Prüfung (kein
  Scheduler-Ereignis) in `ScheduleTableModel`; zusätzlich löst ein fälliger, aber verwaister
  Eintrag im `Scheduler` `onOrphaned` statt `onDue` aus (Makro könnte während der Laufzeit
  gelöscht worden sein).
- [x] **Vorwarnfenster** 10 s, immer im Vordergrund, abbrechbar auch per `Pause` —
  `ScheduledStartWindow` (eigenes `JDialog`, `alwaysOnTop`), bewusst **kein** erzwungenes
  Teilen von Code mit `CountdownRunner` (andere Anforderungen: eigenes Fenster statt
  Label-Update). Hängt sich in `MainFrame.notAus()` ein — derselbe `STOP`-Hotkey (`Pause`),
  keine neue Hotkey-Infrastruktur. `MainFrame.startPlaybackNow()` wurde in `playMacro(Macro,
  PlaybackOptions)` extrahiert, damit ein geplanter Lauf ohne Baumauswahl starten kann;
  Scheduler-Läufe nutzen feste Standard-`PlaybackOptions` (kein Dry-Run, Speed 1×, ein
  Durchlauf), keine Wiedergabeparameter pro Zeitplan-Eintrag.
- [x] Autostart Windows (Autostart-Ordner) und Linux (`~/.config/autostart/`) — neues Paket
  `org.repeato.autostart`: `LinuxAutostartInstaller` (Datei-I/O, automatisiert testbar, auch
  auf der Wayland-Maschine) und `WindowsAutostartInstaller` (`.bat` mit `javaw` statt `java`,
  kein `.lnk` nötig — Windows führt jede Datei im Autostart-Ordner aus, **nur manuell
  prüfbar**). `AutostartInstallers.forCurrentPlatform()` wählt anhand `os.name`.
- [x] Option „minimiert im Tray starten", beide Häkchen standardmäßig aus — beide als
  `JCheckBoxMenuItem` im neuen Menü "Zeitplan" in `MainFrame`.

**Vorgriff auf §15 (Einstellungen):** `settings.json` ist eigentlich vollständig S9-Scope,
aber Autostart/Tray-Minimierung sind ohne Persistenz nutzlos. Neues, bewusst schlankes Paket
`org.repeato.settings` (`Settings` mit genau den zwei Feldern `autostartEnabled`/
`startMinimizedToTray`, `SettingsStore` für `~/.repeato/settings.json`) — S9 erweitert diese
Klasse um die übrigen §15-Felder, gleicher Dateipfad, gleiches Codec-Muster. Kein Eintrag in
der Abweichungen-Tabelle, da Ergänzung statt Abweichung.

**Neue Tests:** `ScheduleCalculatorTest` (7), `SchedulerTest` (6), `ScheduleCodecTest` (2),
`ScheduleStoreTest` (4), `SettingsStoreTest` (2), `LinuxAutostartInstallerTest` (3),
`ScheduleTableModelTest` (6) — alle gegen Attrappen/Testverzeichnisse, ohne Bildschirm.
`ScheduleDialog`, `ScheduleEntryEditDialog`, `ScheduledStartWindow` und
`WindowsAutostartInstaller` sind wie `ActionEditDialog`/`RobotInputSink` **nur manuell
verifizierbar** (`docs/plan.md` §18).

## S9 · Einstellungen, Logging, Abnahme ✅

Implementiert, `mvn test` grün (200 Tests), `mvn package` baut ein ausführbares Fat-JAR.
✅ **Vom Nutzer auf Windows/Xorg manuell abgenommen (2026-09-08)** (Abnahmeliste unten,
Punkte 25–28).

- [x] `~/.repeato/settings.json` mit allen Feldern aus `docs/plan.md` §15 — `Settings` um alle
  restlichen Felder erweitert (Arbeitsverzeichnis, drei Hotkey-Bindungen, Standard-
  Koordinatenmodus, Screenshot an/aus + Ausschnittmaße, Tippintervall, Mausabtastschwellen,
  Wiederholungspause, Delay-Kappung an/aus + Maximalwert, Countdown-Dauern manuell/geplant,
  Theme). Feldinitialisierer statt `defaults()`-Fabrik, damit eine ältere Zwei-Felder-Datei
  aus S8 beim Laden automatisch sinnvolle Defaults für die neuen Felder bekommt (getestet:
  `SettingsStoreTest.alteZweiFelderDateiBekommtDefaultsFuerNeueFelder`).
- [x] Neuer Einstellungen-Dialog (`ui.SettingsDialog`, Menü „Einstellungen" → „Einstellungen…")
  nach dem `ActionEditDialog`-Muster (in-place-Mutation bei OK). Hotkeys als Textfeld,
  kommagetrennte kanonische Tastennamen (z. B. `CTRL,ALT,R`) — bewusste Entscheidung gegen
  Live-Aufnahme per Tastendruck (einfacher, mit `settings.HotkeyText` als reinem, testbarem
  Parser gegen `player.KeyCodes` validiert, statt eine zweite Namenstabelle zu pflegen).
  Theme bewusst **nicht** im Dialog — der bestehende „Dunkles Thema"-Menüpunkt bleibt der
  alleinige Schalter dafür (jetzt aus `settings.theme` initialisiert und persistierend), ein
  zweites Steuerelement für denselben Wert hätte nur auseinanderlaufen können.
- [x] Verbraucher umgestellt: `HotkeyDispatcher.rebind()` (neu, ersetzt Bindungen zur
  Laufzeit ohne Neuaufbau von `ControlCenter`/globalem Hook), `Recorder` nimmt jetzt einen
  `RecorderConfig`-Record (Abtastschwelle, Ausschnittmaße — analog `PlaybackOptions`) statt
  fester Konstanten, `Store` hat einen zweiten Konstruktor `Store(root, macrosRoot)` für ein
  vom `~/.repeato`-Root entkoppeltes Makro-Arbeitsverzeichnis (wirkt erst nach Neustart —
  `Main` lädt `Settings` deshalb jetzt vor `Store`/`HotkeyDispatcher`, umgekehrte Reihenfolge
  zu vorher), `ScheduledStartWindow.show()` nimmt die Countdown-Sekunden als Parameter statt
  fester Konstante, `MainFrame.startPlaybackNow()`/`scheduledPlaybackOptions()` lesen
  Tippintervall/Wiederholungspause/Delay-Kappung aus `settings` statt hartcodierter Literale.
- [x] Rollierendes Log unter `~/.repeato/logs/` — `src/main/resources/logback.xml`
  (`SizeAndTimeBasedRollingPolicy`, täglich, 10 MB/Datei, 14 Tage, 200 MB Gesamtobergrenze;
  Details in `docs/plan.md` §16). `Player.play()` loggt jetzt Start (Beschreibung,
  Schrittzahl), Ende (Status, Schritte, Durchläufe, Fehler) und jede Warnung (u. a. den
  Bildschirm-Fallback aus `CoordinateConverter`, der bisher nur in der Statuszeile landete)
  über SLF4J; `Scheduler` loggte verpasste/verwaiste Läufe bereits vorher und profitiert ohne
  Codeänderung vom neuen Datei-Appender. `src/test/resources/logback-test.xml` überschreibt
  das für Testläufe auf konsolen-only — sonst hätte `mvn test` in den echten
  `~/.repeato/logs/` des Entwicklers geschrieben (beim ersten Anlauf dieses Slices tatsächlich
  passiert und wieder aufgeräumt).
- [x] Einmaliger Klartext-Hinweis zu Passwörtern (`docs/plan.md` §17) — `Main` zeigt beim
  allerersten Start (vor `frame.setVisible(true)`, gated über `settings.firstRunHintShown`)
  einen kombinierten Hinweis für Passwörter im Klartext **und** Klick-Screenshots in einem
  `JOptionPane` (bewusst ein Dialog statt zwei getrennter — deckt denselben Zweck einfacher
  ab). Wortlaut 1:1 aus §17 für den Passwort-Teil.
- [x] Ausführbares JAR baut sauber — `maven-shade-plugin` (neu in `pom.xml`) bündelt alle
  Laufzeitabhängigkeiten (Jackson, JNativeHook, FlatLaf, SLF4J/Logback) in ein Fat-JAR und
  setzt `Main-Class: org.repeato.Main` im Manifest — vorher baute `mvn package` zwar ein JAR,
  aber ohne Classpath/Main-Class lief `java -jar target/repeato-*.jar` (`CLAUDE.md`) nicht.
  Geprüft: `unzip -p target/repeato-*.jar META-INF/MANIFEST.MF` zeigt die Main-Class,
  `logback.xml` liegt im JAR.
- [x] Manuelle Abnahmeliste S7/S8/S9 vollständig durch (siehe unten, Punkte 16–19, 25–28);
  Punkt 24 (Mehrmonitor-Skalierung, S6) steht weiterhin aus, betrifft aber keinen dieser Slices

**Neue Tests:** `SettingsStoreTest` (+1, inkl. Alt-Datei-Kompatibilität), `HotkeyDispatcherTest`
(+1, `rebind`), `StoreTest` (+1, getrenntes Makroverzeichnis), `RecorderTest` (+2,
`RecorderConfig`), `HotkeyTextTest` (neu, 6) — alle gegen Attrappen/Testverzeichnisse, ohne
Bildschirm. `mvn test`: 200 Tests, grün. `SettingsDialog` ist wie `ActionEditDialog`/
`ScheduleEntryEditDialog` **nur manuell verifizierbar** (`docs/plan.md` §18).

---

## S10 · Menü, Ansichtsmodus, Speicherort ✅

Nachtrag-Slice vom 09.09.2026, nach `docs/plan.md` §23. `mvn test` und `mvn package` grün.
✅ **Vom Nutzer manuell abgenommen (2026-09-17)** (Abnahmeliste oben, Punkte 29, 31 — Punkt 30
entfällt, durch S-UI6 ersetzt).

- [x] Menüreihenfolge auf Einstellungen, Zeitplan, Ansicht umgestellt
  (`MainFrame.buildMenuBar()`).
- [x] Kompakt-Modus: neuer `JCheckBoxMenuItem` „Kompakter Modus" im Ansicht-Menü, analog zum
  Theme-Umschalter. Neues Feld `settings.compactMode` (analog `theme`), Persistenz über
  `SettingsStore`. `MainFrame.applyCompactMode()` blendet Splitpane, Statuszeile und ein neu
  gruppiertes `extraControlsPanel` (Pause, Geschwindigkeit, Wiederholungen/Endlos, Dry-Run,
  Screenshots) aus und schrumpft das Fenster per `pack()`; beim Zurückschalten wird die
  vorherige Fenstergröße wiederhergestellt. Wird beim Start aus `settings.compactMode`
  sofort angewendet.
- [x] Einstellungen-Dialog: „Durchsuchen…“-Button neben dem Makro-Arbeitsverzeichnis-Feld
  (`JFileChooser`, `DIRECTORIES_ONLY`). Verhalten bewusst unverändert gegenüber S9 — wirkt
  erst nach Neustart, kein automatisches Verschieben vorhandener Makrodateien.
- [x] Manuelle Abnahme (Punkte 29, 31) — bestätigt 2026-09-17.

**Neue Tests:** `SettingsStoreTest` (+1 Feld `compactMode` in beiden Rundlauf-Tests). Die
UI-Änderungen selbst (Menüreihenfolge, Kompakt-Layout, `JFileChooser`) sind wie alle
bisherigen Swing-Slices **nur manuell verifizierbar** (`docs/plan.md` §18).

---

## S11 · Native Windows-Paketierung (jpackage) ✅

Nachtrag-Slice vom 2026-09-12, nach `docs/plan.md` §24. Nutzerwunsch: Repeato als einzelne
Datei weitergeben können (konkreter Anlass: an die Mutter des Nutzers), ohne Projektordner
oder separat installiertes Java.

- [x] Fat-JAR (`mvn -DskipTests package`) als Grundlage — unverändert, `maven-shade-plugin`
  bestand schon seit S9.
- [x] WiX Toolset v3.14 auf der Windows-Maschine installiert (`winget install --id
  WiXToolset.WiXToolset`).
- [x] Windows-Installer per direktem `jpackage --type exe`-Aufruf gebaut (Abweichung von der
  in §24 ursprünglich geplanten `jpackage-maven-plugin`/`dist-windows`-Profil-Lösung, siehe
  „Abweichungen von der Spezifikation“ unten und §24 in `plan.md`) — Ergebnis:
  `target/installer/Repeato-0.1.0.exe`, ~86 MB, gebündelte Java-Runtime, Startmenü-/
  Desktop-Verknüpfung, Deinstallation über „Apps“.
- [x] GitHub CLI (`gh`) auf der Windows-Maschine installiert und per Device-Flow
  authentifiziert (`Danielos-code`).
- [x] Tag `v0.1.0` gepusht, GitHub Release `v0.1.0` mit der Installer-exe als Anhang angelegt:
  https://github.com/Danielos-code/repeato/releases/tag/v0.1.0. `target/` bleibt über
  `.gitignore` von Commits ausgeschlossen — Build-Artefakte werden nur als Release-Anhang
  verteilt, nicht committet.
- [x] Manuelle Abnahme (Punkt 32) — bestätigt 2026-09-17, insbesondere auf einem Rechner
  **ohne** installiertes Java, da der Build-/Testrechner selbst ein systemweites JDK hat und
  ein Lauf dort die Eigenständigkeit der gebündelten Runtime nicht beweist.

**Keine neuen automatisierten Tests** — reiner Build-/Packaging-Schritt außerhalb des Kerns,
wie alle bisherigen Paketierungs-Slices nur manuell verifizierbar (`docs/plan.md` §18).

---

## S-UI3 · Aufnahme-Leiste + Countdown-Overlay ✅

Mockups 1c/1d, `docs/plan.md` §26 (Abschnitt „S-UI3"). Ausgangslage: Aufnahme- und
Countdown-Zustand standen nur in der Statuszeile des Hauptfensters und waren damit genau dann
unsichtbar, wenn sie gebraucht werden.

**Automatisiert getestet** (reine Formatierung, ohne Bildschirm prüfbar)
- [x] `DurationText.mmss` — Laufzeit der Aufnahme und Restzeit des geplanten Laufs (`DurationTextTest`)
- [x] `ScheduleText` — „täglich 07:30" / „wöchentlich Mo., Mi. · 06:00" / „einmalig 16.09.2026 06:00",
  inklusive von Hand editierter Einträge ohne Tage bzw. ohne Datum (`ScheduleTextTest`);
  `ScheduleTableModel` nutzt jetzt dieselben Bausteine statt eigener privater Kopien
- [x] `HotkeyText.display` — Anzeigeform „Strg+Alt+R" neben der bestehenden maschinenlesbaren
  `format`-Form (`HotkeyTextTest`)
- [x] Branch-Coverage der drei Klassen vollständig (jacoco)
- [x] `Store.baseName` — Dateiname ohne `.macro.json`, vorher dreimal ausgeschrieben (`StoreTest`)

**Nur manuell abnehmbar** (reines Swing, Architekturregel 1)
- [x] `RecordingBar` — schwebende, nicht fokussierbare Leiste mit Laufzeit, „Verwerfen",
  „Stoppen" und Hotkey-Hinweis
- [x] `CountdownOverlay` ersetzt `CountdownRunner` — dunkle Karte statt Text in der Statuszeile,
  Abbruch weiterhin über `countdownCancelled` (Not-Aus/Stopp-Knopf), zusätzlich `Esc`
- [x] `ScheduledStartWindow` im Kartenlayout aus Mockup 1d mit Zeitplan-Zeile,
  Fortschrittsbalken und „Jetzt starten"
- [x] Gemeinsame Bausteine `CardPanel`, `PillButton`, `DotIndicator`, `OverlayWindows`
- [x] Auf der Entwicklungsmaschine (aktuell Xorg) per Screenshot gegen die Mockups geprüft:
  Leiste, Countdown-Karte, Vorwarnfenster und Verwerfen-Rückfrage
- [x] Manuelle Abnahme durch den Nutzer (Punkte 33–37) — bestätigt 2026-09-17

**Bewusst weggelassen:** der „Pause"-Knopf der Aufnahme-Leiste (Aufnahme-Pause wäre neue
Funktionalität) und der Live-Schrittzähler (Schrittzahl entsteht erst im `Compactor`) — beides
mit Begründung in `docs/plan.md` §26.

**Refactoring-Durchgang (2026-09-14)**, nach der Implementierung, Verhalten unverändert außer
dem genannten Fehler:
- Fehler behoben: `ScheduleText.describeWhen` zeigte bei einem von Hand editierten
  `OnceSchedule` ohne `date` den Text „null" in der Zeitplan-Tabelle — jetzt leer, mit Test
- `Store.baseName` aus drei Kopien der „Endung abschneiden"-Logik herausgezogen
  (`Store.listChildren`, `Store.thumbsDir`, `MainFrame.macroDisplayName`)
- `widgets.Paints.antialiased` bündelt den sechsfach wiederholten Vorspann beim Selberzeichnen
  (`Graphics` kopieren, Kantenglättung an, `dispose` im `finally`)
- `RepeatoTheme.monospace(size)` und `RepeatoTheme.divider()` — Schrift und Trennlinie standen
  als `new Font(...)` bzw. als theme-abhängige Farbe außerhalb der Theme-Klasse
- `MainFrame.cancelCountdown()` statt derselben zwei Zeilen in `onStopClicked` und `notAus`;
  Antworten der Verwerfen-Rückfrage als Konstanten statt als wiederholte Zeichenketten
- Feste Pixelwerte und Tick-Intervalle der Overlays als benannte Konstanten; voll qualifizierte
  Klassennamen (`java.awt.…`) durch Imports ersetzt
- Unerreichbarer Zweig in `HotkeyText.parse` entfernt (Branch-Coverage dort jetzt vollständig)

---

## S-UI4 · Schritt-Editor ✅

Mockup 1h, `docs/plan.md` §26 (Abschnitt „S-UI4"). `ActionEditDialog` war bisher ein reiner
`JOptionPane`-Helfer mit GridBagLayout-Formular; jetzt ein eigenständiger, dekorierter
`JDialog` (native Titelleiste bleibt, Nutzer-Entscheidung #1 aus §26) im Mockup-Look:
Kopfzeile mit Schrittnummer + Aktionstyp, beschriftete Felder (Aktionstyp als nicht
editierbare Anzeige, X/Y/Pause bzw. Text/Pause je nach Aktionstyp), Screenshot-Vorschau bei
CLICK/DRAG (vorhandenes Thumbnail aus `ActionTableModel` wiederverwendet, sonst Platzhalter
„kein Screenshot vorhanden"), und eine neue Fußzeile mit Duplizieren/Nach oben/Nach
unten/Löschen als Text-Links neben dem bisherigen Speichern/Abbrechen.

**Zwei Abweichungen vom Mockup, aus `docs/plan.md` §26 S-UI4 begründet:**

| Mockup zeigt | Entscheidung | Grund |
|---|---|---|
| „Position neu wählen" (Klick-Position live neu erfassen) | **weggelassen** | Würde eine Bildschirm-Erfassungs-UI voraussetzen — neue Funktionalität, in der Slice-Beschreibung `docs/plan.md` §26 S-UI4 nicht aufgeführt. Koordinaten bleiben über die X/Y-Felder von Hand änderbar. |
| Aktionstyp als Dropdown mit Chevron | **nicht editierbar** (reine Anzeige) | Aktionstyp umschalten wäre eine neue Funktion; ein Dropdown-Chevron auf einem nicht klickbaren Feld wäre irreführend, deshalb schlichtes deaktiviertes Textfeld statt nachgebauter Dropdown-Optik. |

**Neu (Funktionserweiterung, mit dem Mockup begründet):** Duplizieren/Nach oben/Nach
unten/Löschen standen bisher nur als Werkzeugleisten-Knöpfe neben der Schrittliste; Mockup 1h
zeigt sie zusätzlich im Editor selbst. `ActionTableModel.duplicate(row)` fügt eine über
Jackson (`convertValue`, keine geprüfte Ausnahme, siehe Klassenkommentar) angefertigte Kopie
direkt dahinter ein — funktioniert für jeden Aktionstyp ohne Anpassung (offene Registry,
Architekturregel 3). Die drei Fußzeilen-Links wirken **sofort** auf die im Modell
gespeicherte Aktion, unabhängig von noch nicht gespeicherten Änderungen im Formular — sie
sind als Kurzbefehle gedacht, nicht als Teil des Speichern-Flusses.

**Automatisiert getestet**
- [x] `ActionTableModel.duplicate` — Kopie landet direkt hinter dem Original, hat dieselben
  Feldwerte, funktioniert auch als letzte Zeile (`ActionTableModelTest`, Branch-Coverage
  vollständig)

**Nur manuell abnehmbar** (reines Swing, Architekturregel 1)
- [x] `ActionEditDialog` neu gebaut, `mvn package` erfolgreich
- [x] Bildschirmprüfung gegen Mockup 1h — in dieser Sitzung nicht automatisierbar (mehrere
  eigene Fenster des Nutzers auf dem Desktop, Fensterfokus ließ sich per Skript nicht
  zuverlässig auf das Repeato-Fenster lenken, ohne blind in fremde Fenster zu klicken); dafür
  Punkte 38–42 durch manuelle Abnahme des Nutzers bestätigt (2026-09-17)

---

## S-UI5 · Einstellungen ✅

Mockup 1f, `docs/plan.md` §26 (Abschnitt „S-UI5"). `SettingsDialog` war bisher ein reiner
`JOptionPane`-Wrapper um ein einspaltiges `GridBagLayout`-Formular; jetzt ein eigenständiger,
weiterhin nativ dekorierter `JDialog` (Strukturmuster von `ActionEditDialog`, S-UI4) mit
Kategorie-Navigation links (Allgemein, Hotkeys, Wiedergabe, Darstellung, Erweitert) und den
Feldern der gewählten Kategorie rechts.

**Drei Abweichungen vom Mockup, mit dem Nutzer geklärt:**

| Mockup zeigt | Entscheidung | Grund |
|---|---|---|
| Theme-Schalter „Hell / Dunkel / System" | **Nur Hell/Dunkel** | „System" bräuchte OS-Theme-Erkennung — neue Funktionalität. |
| Schalter „Beim Schließen im Tray behalten" | **Weggelassen** | Verhalten ist fest verdrahtet, ein Schalter dafür wäre irreführend. |
| Koordinatenmodus-Karten „Fensterrelativ"/„Absolut" | **„Bildschirmrelativ"/„Absolut (Bildschirm)"** | `WINDOW_RELATIVE` existiert nicht (§6, bewusst „Future"). |

**Bewusste Korrektur gegenüber S9:** Theme (und neu Kompakt-Modus) stecken jetzt auch im
Dialog, synchron zum „Ansicht"-Menü — `MainFrame.openSettingsDialog()` gleicht nach dem
Schließen ab und hält beide `JCheckBoxMenuItem`s (jetzt Instanzfelder) aktuell. Details und
die Kategorie-Zuordnung der 15 Felder in `docs/plan.md` §26.

**Automatisiert getestet:** keine neuen Bausteine — reine Layout-Arbeit auf vorhandenen
Feldern/Widgets (`SegmentedControl`, `ToggleSwitch`), `mvn test` weiterhin grün (258 Tests).

**Nur manuell abnehmbar** (reines Swing, Architekturregel 1)
- [x] `SettingsDialog` neu gebaut, `mvn package` erfolgreich
- [x] Auf der Entwicklungsmaschine (Xorg) per Screenshot gegen Mockup 1f geprüft: alle fünf
  Kategorien im Hell-Theme (Kategorie-Navigation, Speicherort+Durchsuchen, Koordinatenmodus-
  Karten, Hotkey-Felder, Delay-Kappung-Abhängigkeit, Theme-Segmented-Control, alle Toggles)
- [x] Dunkel-Theme-Screenshot in dieser Sitzung nicht verwertbar — ein Wegwerf-Testharness
  scheiterte an einem X11/GTK-Rendering-Artefakt (reproduzierbar auch mit einem hartcodierten
  Testfenster ganz ohne Bezug zu `SettingsDialog`, siehe `docs/plan.md` §26 S-UI5); dafür
  Punkte 43–46 durch manuelle Abnahme des Nutzers bestätigt (2026-09-17)

---

## S-UI6 · Kompakt-Modus + Tray ✅

Mockup 1g, `docs/plan.md` §26 (Abschnitt „S-UI6"). Anders als bisher (geschrumpftes
Hauptfenster) ist der Kompakt-Modus jetzt eine eigene schwebende, undekorierte Karte
(`CompactBar`, wie `RecordingBar` aus S-UI3) — **vierte Ausnahme** zu §26 Punkt 1 „natives
Fensterrahmen bleibt", mit dem Nutzer für diese Slice geklärt. Solange Kompakt-Modus aktiv
ist, sind Menüleiste und „Einstellungen" nicht erreichbar (Vollfenster ist komplett
versteckt) — man muss erst über den Erweitern-Knopf zurück. Details/Abweichungstabelle in
`docs/plan.md` §26 S-UI6.

**Wiederverwendung statt Neubau:** Die echten `recordButton`/`playButton`/`stopButton`-
Instanzen aus `MainFrame` werden per Swing-Reparenting in die Karte gehängt und beim
Verlassen zurück in die Werkzeugleiste — keine doppelten Button-Instanzen, keine doppelte
Enable/Disable-Buchführung. Neue öffentliche Methode `MainFrame.openPrimaryWindow()` bündelt
„Kompakt-Karte oder Vollfenster zeigen" für Programmstart (`Main.java`) und Tray-„Öffnen"
(`TrayIconController.install` bekommt dafür einen `Runnable onOpen`-Parameter statt direkt
eine `Frame`-Referenz). Der bisherige `expandedSize`/`pack()`-Mechanismus entfällt ersatzlos.

**Nachtrag nach Nutzer-Rückmeldung (noch am 2026-09-15):** Ein undekoriertes Fenster hat
keine native Titelleiste zum Verschieben — ohne Gegenmaßnahme wäre die Karte an ihrer
Anfangsposition festgenagelt. `CompactBar.makeDraggable(...)` fängt Ziehen an der Kopfzeile
(Titel + leerer Kopfzeilen-Rest, nicht der Erweitern-Knopf) ab und bewegt das Fenster per
`setLocation(...)`. Per Robot-Harness mit synthetischer Maus-Drag-Sequenz verifiziert
(mehrfach wiederholt, Zielposition exakt wie erwartet).

**Automatisiert getestet**
- [x] `CompactStatusText.repeatSummary` — „N× Wiederholung(en)"/„endlos", TDD-first
  (`CompactStatusTextTest`)
- [x] `mvn test` weiterhin grün (261 Tests)

**Nur manuell abnehmbar** (reines Swing, Architekturregel 1)
- [x] `CompactBar` neu gebaut, `mvn compile`/`mvn test` erfolgreich
- [x] Auf der Entwicklungsmaschine (aktuell Xorg) per Wegwerf-Testharness (Robot-Screenshot)
  gegen Mockup 1g geprüft, Hell- und Dunkel-Theme — Kartenlayout, Kopfzeile mit
  Erweitern-Symbol, Makro-Label, Aktionsreihe und Statuszeile passen und folgen dem Theme
- [x] Fenster-Lebenszyklus (Verstecken/Zeigen des Hauptfensters, Tray-„Öffnen" im
  Kompakt-Modus, Start mit `startMinimizedToTray` + `compactMode`) braucht den vollen
  App-Start mit JNativeHook/Tray — nur in einer echten Xorg-Sitzung oder auf Windows
  abnehmbar; Punkte 47–53 durch manuelle Abnahme des Nutzers bestätigt (2026-09-17)

---

## S-UI7 · Zeitplan-Übersicht ✅

Mockup 1e, `docs/plan.md` §26 (Abschnitt „S-UI7"). Ergänzt die bestehende Pro-Makro-Verwaltung
(`ScheduleDialog`, weiterhin über das Baum-Kontextmenü) um eine globale Übersicht aller
Zeitplan-Einträge über alle Makros hinweg — bewusste Korrektur von §23, siehe §26.

**Datenmodell:** `ScheduleEntry` um `active` (Standard `true`) und `lastRunAt`
(`OffsetDateTime`, `null` = noch nie gelaufen) erweitert, Feldinitialisierer statt
Format-Versionssprung (altes `schedule.json` bekommt automatisch Defaults, wie bei `Settings`
in S9). `Scheduler.checkEntry` überspringt pausierte Einträge (`!entry.active`) komplett —
weder `onDue` noch `onMissed` noch `onOrphaned` — und setzt/persistiert `lastRunAt` beim
Auslösen (`scheduledFor`, nicht der Erkennungszeitpunkt).

**Automatisiert getestet**
- [x] `SchedulerTest` (+2): pausierte Einträge lösen nichts aus; `onDue` setzt `lastRunAt` und
  persistiert durch
- [x] `ScheduleCodecTest` (+2): Rundlauf inkl. `active`/`lastRunAt`, alte Datei ohne diese
  Felder bekommt Defaults
- [x] `ScheduleTextTest` (+5): `repeatSummary` (Wiederholung ohne Uhrzeit) und `relativeDate`
  (heute/gestern/morgen, Wochentag-Kürzel innerhalb der laufenden Woche, sonst nur Datum)
- [x] `ScheduleOverviewTableModelTest` (neu, 9): alle fünf Spalten je Aktionstyp, „Aktiv" als
  editierbare `Boolean`-Spalte, „Letzter Lauf" rundet auf Minuten (Fehler beim
  Screenshot-Abgleich gefunden und mit Testfall behoben — siehe unten)

**Nur manuell abnehmbar** (reines Swing, Architekturregel 1)
- [x] `ScheduleOverviewDialog` neu gebaut (Kopfzeile mit Anzahl + „Mit Windows starten"-
  Toggle, Tabelle mit grau ausgeblendeten pausierten Zeilen und `ToggleSwitch` in der
  „Aktiv"-Spalte, „Neuer Zeitplan"-Leiste unten), `mvn package` erfolgreich
- [x] Neuer Menüpunkt „Zeitplan-Übersicht…" im „Zeitplan"-Menü, oberhalb der bestehenden
  Autostart-/Tray-Checkboxen
- [x] `MainFrame.applyAutostart(boolean): boolean` aus `onAutostartToggled` extrahiert, vom
  Menüpunkt und vom neuen Übersicht-Toggle gemeinsam genutzt — beide bleiben synchron
- [x] Auf der Entwicklungsmaschine (Xorg) per Wegwerf-Testharness (Robot-Screenshot) gegen
  Mockup 1e geprüft, Hell- und Dunkel-Theme — dabei den Sekunden/Nanosekunden-Anzeigefehler
  bei „Letzter Lauf" gefunden und behoben (siehe Testliste oben)
- [x] Manuelle Abnahme durch den Nutzer (Punkte 55–58) — bestätigt 2026-09-17

**Zwei Abweichungen vom Mockup** (Begründung in `docs/plan.md` §26 S-UI7): der zusätzliche
„Makro planen"-Knopf oben rechts fehlt (redundant zur „Neuer Zeitplan"-Leiste unten); bei
„wöchentlich" öffnet „Hinzufügen" den bestehenden `ScheduleEntryEditDialog` statt direkt aus
der Leiste anzulegen (kein Platz für eine Wochentage-Auswahl dort).

---

## S15 · Hilfe-Tooltips ✅

`docs/plan.md` §30. Nutzerwunsch vom 2026-12-15: Beim Verweilen mit der Maus über Schaltflächen
und Einstellungen erscheint eine kurze Erklärung. Implementiert, `mvn test` grün (378 Tests,
vorher 370).

**Automatisiert getestet (TDD)**
- [x] `TooltipTextTest`: kurzer Text bleibt Klartext, leer/`null` ergibt keinen Tooltip, langer
  Text und `\n` werden zu HTML mit fester Breite, HTML-Maskierung, Tastenkürzel-Zeile mit und
  ohne belegten Hotkey
- [x] Branch-Coverage: `TooltipText` vollständig

**Nur manuell abnehmbar**
- [x] `Tooltips` (rekursives Anbringen, Timing 600 ms / 20 s), `HelpTexts` und die Verdrahtung in
  `MainFrame`, `CompactBar`, `SettingsDialog`, `ActionEditDialog`, `MacroPickerDialog` und den
  drei Zeitplan-Dialogen
- [x] Manuelle Abnahme durch den Nutzer (Punkte 80–84, 2026-12-15)

---

## S14 · Makros und Kategorien löschen ✅

`docs/plan.md` §29. Nutzerwunsch vom 2026-12-15: Löschen per Rechtsklick im Makrobaum.
Implementiert, `mvn test` grün (370 Tests, vorher 335).

**Automatisiert getestet (TDD)**
- [x] `StoreTest`: Papierkorb für Makro mit und ohne `.thumbs`-Ordner (Reihenfolge Datei →
  Ordner), Kategorie als ein Eintrag, gescheiterte Datei lässt alles unberührt, gescheiterter
  Thumbs-Ordner meldet `ThumbsLeftBehindException`; endgültiges Löschen von Makro und Kategorie
  samt Fremddateien; Wurzel, `..` und absolute Pfade abgewiesen; fehlendes Ziel
- [x] `DeletionImpactTest`: betroffene Makros, Zeitpläne (auch `\`, verwaiste unter der
  Kategorie, unbrauchbare Pfade), Aufrufer von außen/innen, Selbstaufruf, Umweg über `..`,
  unlesbare/fehlende Makros
- [x] `DeletionPromptTextTest`: Rückfragetext in allen Varianten
- [x] Branch-Coverage: `DeletionImpact` und `DeletionPromptText` vollständig; in den neuen
  `Store`-Methoden offen nur der E/A-Fehler mitten im rekursiven Löschen (plattformnah)

**Nur manuell abnehmbar**
- [x] `backend.DesktopTrash` (Papierkorb über `java.awt.Desktop`), unter Linux/GNOME **und** Windows
- [x] `MainFrame`: Kontextmenü, Rückfrage, Editor/Baum/Zeitpläne danach
- [x] Manuelle Abnahme durch den Nutzer (Punkte 73–79) — abgenommen 2026-12-18

---

## S13 · Stopp-Klick aus der Aufnahme verwerfen ✅

`docs/plan.md` §28. Bugfix, gefunden bei der Abnahme von S12 (2026-12-15): Alle per Klick
gestoppten Aufnahmen endeten mit Anfahrt zum Stopp-Knopf plus `MOUSE_DOWN` ohne Gegenstück — als
Untermakro blieb danach die linke Maustaste gedrückt. Implementiert, `mvn test` grün (335 Tests,
vorher 318).

**Automatisiert getestet (TDD, `RecorderTest`)**
- [x] `Recorder.removeTrailingClick()`: einzelnes `MOUSE_DOWN` samt Anfahrt, Down+Up mit
  nachlaufenden Bewegungen, Screenshot-Liste bleibt index-gleich; nichts entfernt bei Taste
  oder Scroll am Ende, Klick älter als 2 s (Grenze 2 s inklusive), andere Taste beim
  Loslassen, Taste zwischen Drücken und Loslassen, leerer Aufnahme, nur Bewegungen
- [x] `MOUSE_UP` ohne aufgezeichnetes `MOUSE_DOWN` wird verworfen (auch nach entferntem Klick)
- [x] `setSuspended`: zeichnet nichts auf, lässt sich aufheben; Stummschaltung während des
  Screenshots verwirft den Klick
- [x] Branch-Coverage `Recorder`: 49/50, offen nur der ältere Zweig in `removeKeyDownEvents`

**Nur manuell abnehmbar**
- [x] `MainFrame`: Stopp-Quelle (Hotkey/Not-Aus vs. eigene Oberfläche), Verwerfen-Ablauf mit
  Stummschaltung; Recorder-Zugriffe jetzt `synchronized`
- [x] Manuelle Abnahme durch den Nutzer (Punkte 69–72, 2026-12-15)

**Hinweis:** Die am 2026-12-15 aufgenommenen Testmakros (`test1512`, `test1512_2`, `rech`, `rech2`)
enthalten den Stopp-Klick noch — neu aufnehmen oder die letzten beiden Schritte löschen.

---

## S12 · Makro-Aufruf `RUN_MACRO` ✅

`docs/plan.md` §27. Erstes Feature nach dem MVP, Entscheidungen mit dem Nutzer am 2026-12-14.
Implementiert, `mvn test` grün (318 Tests, vorher 280); wartet auf manuelle Abnahme.

**Automatisiert getestet (TDD)**
- [x] `RunMacroAction` in der Registry, JSON-Rundlauf (`ActionJsonRoundTripTest`)
- [x] `Store.resolveReference`/`loadReference`: gültig, `..`,
  absolut, Laufwerksbuchstabe, UNC, `\`-Trenner, fehlende Endung, Rundlauf (`StoreTest`)
- [x] `MacroReference` (Verweis-Schreibweise `of`/`normalize`/`displayName`, `MacroReferenceTest`)
- [x] `MacroLinker` (neu): flach, verschachtelt, fehlend, unlesbar, ungültig, ohne Ziel,
  Selbstaufruf, Zyklus A→B→A, 10 Ebenen erlaubt / 11 nicht, Ziel nur einmal geladen
  (`MacroLinkerTest`)
- [x] `Player`: Untermakro in Reihenfolge, eigener Koordinatenmodus, Geschwindigkeit des
  Aufrufers, Not-Aus im Untermakro mit Modifier-Cleanup, Pause + Not-Aus zwischen
  Untermakro-Schritten, Vorprüfungsfehler ohne eine einzige Eingabe, Player ohne Ablage,
  Dry-Run-Log, Laden nur einmal über Wiederholungen hinweg, Schrittzählung (`PlayerTest`)
- [x] `ActionTableModel`: Details-Text `→ Büro/Login`, `insertAfter` (`ActionTableModelTest`)
- [x] Branch-Coverage (JaCoCo): alle neuen Zweige in `MacroLinker`, `Store`, `Player`,
  `ActionTableModel` abgedeckt; zwei nach den vorherigen Prüfungen unerreichbare Bedingungen
  in `Store.resolveReference` dabei entfernt. Verbleibende Lücken in diesen Klassen sind älter.

**Nur manuell abnehmbar**
- [x] Knopf „Makro-Aufruf einfügen…“ in der Schritt-Werkzeugleiste, neuer `MacroPickerDialog`,
  Ziel-Auswahl im `ActionEditDialog` (kaputter Verweis bleibt sichtbar), Store-Resolver im
  Player, eigener Makropfad bei Play-Knopf und Zeitplan-Lauf
- [x] `mvn package` erfolgreich
- [x] Selbst-Check per Wegwerf-Harness (Xorg, Robot-Screenshot, nicht committet):
  `MacroPickerDialog` und `ActionEditDialog` mit `RUN_MACRO`, je Hell und Dunkel
- [x] Manuelle Abnahme UI durch den Nutzer (Punkte 62, 67 — 2026-12-15)
- [x] Manuelle Abnahme Wiedergabe (Punkte 63–66, 68, 2026-12-15)

**Refactoring nach `/coderefactor`:** Verweis-Schreibweise (`\`→`/`, Endung abschneiden) aus
`Store`, `MacroLinker` und den beiden Zeitplan-Dialogen in `org.repeato.model.MacroReference`
zusammengezogen — damit hängt der Player-Kern nicht mehr vom Store ab (wie `MacroResolver`
es dokumentiert). `ActionEditDialog.fieldAboveDelay` ersetzt doppelten Layout-Code,
Laufwerksbuchstaben-Regex in `Store` als Konstante. Verhalten unverändert, `mvn test` grün.

**Fix aus der Abnahme (2026-12-15):** „Play“ spielte den zuletzt *gespeicherten* Stand, ein
eingefügter, nicht gespeicherter `RUN_MACRO`-Schritt lief nicht mit — entgegen `plan.md` §27, das
den Bearbeitungsstand beschrieb (Annahme „wie bisher“ war falsch). Mit dem Nutzer entschieden:
Play spielt den Bearbeitungsstand. `ActionTableModel.editedCopyOf` baut das Makro für Play und
Speichern gleichermaßen (3 Tests in `ActionTableModelTest`), `mvn test` grün (338 Tests).

**Bekannt, bewusst so gelassen:** Ein kaputter Verweis fällt erst nach dem Countdown auf (die
Vorprüfung sitzt im Player, nicht in der UI) — die Wiedergabe startet trotzdem nicht.

---

## S-UI8 · Feinschliff UI-Redesign ✅

`docs/plan.md` §26 (Abschnitt „S-UI8"), letzter Punkt der S-UI-Reihe: Abstände/Typografie/
Dunkel-Theme über alle Screens konsistent — plus, mit dem Nutzer für diese Slice geklärt, der
Umbau von `ScheduleDialog`/`ScheduleEntryEditDialog` auf den neuen Look (ursprünglich nicht
Teil des §26-Slice-Zuschnitts, aber der auffälligste verbliebene Bruch im Redesign). Kein
neues Feature — reine Konsistenz- und Bugfixes an bereits vorhandener Darstellung.

**Automatisiert getestet**
- [x] Keine neuen Testfälle — dieser Slice ändert ausschließlich UI-Schicht
  (`org.repeato.ui`/`.theme`/`.widgets`), keinen Kern-Code; passend zur bisherigen Teststrategie
  bleibt reine Swing-Präsentation nur manuell abnehmbar (auch `RepeatoTheme` selbst hatte schon
  vor diesem Slice keine Tests). `mvn test` bleibt grün (280 Tests, unverändert).

**Nur manuell abnehmbar** (reines Swing, Architekturregel 1)
- [x] `RepeatoTheme`: `dialogPadding()`/`footerPadding()`/`BUTTON_ROW_GAP` (gemeinsames
  Abstandsraster), `HEADING_SIZE`/`SUBHEAD_SIZE` (Typografie-Stufen), `fillSubtle()`
  (Dunkel-Theme-taugliche Füllfarbe), `PLAYING` (Zustandsfarbe) ergänzt
- [x] `SegmentedControl`/`Badge.counter()` auf `fillSubtle()`/`divider()` umgestellt — vorher
  im Dunkel-Theme praktisch unsichtbare/falsch kontrastierte Rahmen/Füllung
- [x] `SettingsDialog.ModeCard`-Radius von `RADIUS_INPUT` auf `RADIUS_BUTTON` korrigiert
  (Mockup-Einstufung „category card = 8px“)
- [x] `TrayIconController.State` nutzt jetzt `RepeatoTheme.RECORD_DOT`/`RepeatoTheme.PLAYING`
  statt dreier unabhängig erfundener Farben für denselben Zustand
- [x] `ActionEditDialog`, `SettingsDialog`, `ScheduleOverviewDialog` auf das neue
  Abstands-/Typografie-Raster gezogen; `ScheduledStartWindow`s Namens-Label auf `SUBHEAD_SIZE`
- [x] `ScheduleDialog` und `ScheduleEntryEditDialog` komplett neu gebaut (Strukturmuster
  `ActionEditDialog`: eigenständiger `JDialog`, `RepeatoTheme`-Farben/-Abstände, `Esc` schließt
  wie „Abbrechen“, `SegmentedControl` statt `JRadioButton`-Trio) — reine Chrome-Änderung,
  Rückgabewert/Erreichbarkeit/Feldverhalten unverändert
- [x] `mvn package` erfolgreich
- [x] Auf der Entwicklungsmaschine (Xorg) per Wegwerf-Testharness (`ManualUiScreenshotHarness`,
  Robot-Screenshot, nicht committet) geprüft — `SettingsDialog`, `ActionEditDialog`,
  `ScheduleDialog`, `ScheduleEntryEditDialog` je Hell **und** Dunkel; damit erstmals in dieser
  Sitzung geprüft: `ActionEditDialog` (in S-UI4 keine Bildschirmprüfung gelungen) und
  `SettingsDialog` im Dunkel-Theme (in S-UI5 nur Hell geprüft) — beide Lücken sind damit per
  Selbst-Check geschlossen. Tray-Icon-Farben direkt am gerenderten `BufferedImage` geprüft.
- [x] Manuelle Abnahme durch den Nutzer (Punkte 59–61) — bestätigt 2026-09-17

**Refactoring-Durchgang (2026-09-17)**, nach der Abnahme, Verhalten/Optik unverändert:
`linkButton(String, Color)` war in `ActionEditDialog` und `ScheduleDialog` wortidentisch
dupliziert (`/coderefactor`-Fund) — als `widgets.LinkButton` extrahiert, analog zum
bestehenden `PillButton`-Muster. Reine Codeverschiebung, kein neues Verhalten, daher keine
erneute Bildschirmprüfung nötig; `mvn test` bleibt grün.

---

## App-Logo ✅

`docs/plan.md` §31. Eigenes Logo statt Java-/`jpackage`-Standardicon und Tray-Punkt.

- [x] `ui.theme.RepeatoLogo` (Java2D, Klein-Zuschnitt unter 32 px)
- [x] Fenster-/Taskleisten-Icon über `MainFrame#setIconImages`, Dialoge erben es
- [x] Tray zeigt das Logo in Zustandsfarbe (Ruhe blau, Aufnahme rot, Wiedergabe grün)
- [x] `docs/brand/repeato-logo.svg` + PNG, README-Kopf; `packaging/repeato.ico` +
  `--icon` im Installer-Befehl
- [x] Gerenderte Größen 16–256 px und SVG-Deckungsgleichheit per Bildvergleich geprüft
- [ ] Manuelle Abnahme: Taskleiste, Alt-Tab, Tray (alle drei Zustände), Installer-Icon

---

## S16 · Makro löschen, erste Fassung ✅ (ersetzt durch S14)

*Auf dem GitHub-Stand als „S12“ committet; beim Zusammenführen am 2026-12-15 umbenannt. Die
Löschfunktion selbst wurde durch S14 ersetzt (`docs/plan.md` §32) — `Store.delete`, `AwtTrash`,
`DeleteMacroText`, `ScheduleStore.entriesForMacro`/`removeForMacro` samt Tests sind entfernt.
Erhalten sind die Entf-Taste (jetzt auf dem S14-Weg) und `ScheduleStore.retarget`.*

`docs/plan.md` §32. Rechtsklick auf ein Makro → „Löschen…" (rot, unter Trennlinie), alternativ
Entf im Baum. Papierkorb mit Fallback auf endgültiges Löschen; Zeitplan-Einträge des Makros
werden mit entfernt.

**Automatisiert getestet (TDD)**
- [x] `Store.delete`: Makro + `.thumbs` in den Papierkorb, ohne `.thumbs` nur die Datei, ohne
  Papierkorb endgültig (Ordner rekursiv), fehlende Datei → `NoSuchFileException`, abgelehnter
  Papierkorb → `IOException` und Datei bleibt (5 Tests)
- [x] `ScheduleStore.entriesForMacro`/`removeForMacro`: unabhängig vom Pfadtrenner, entfernt nur
  die betroffenen Einträge, schreibt nichts, wenn keiner betroffen ist (3 Tests)
- [x] `mvn test` grün (288 Tests)

**Nur manuell abnehmbar**
- [x] `backend.AwtTrash` (reicht an `Desktop.moveToTrash` durch)
- [x] `MainFrame`: Kontextmenüpunkt + Entf-Taste, Rückfrage (Papierkorb/endgültig,
  Zeitplan-Anzahl, ungespeicherte Änderungen), Editor leeren, `scheduler.reload()`, gesperrt
  während Aufnahme/Wiedergabe
- [x] Manuelle Abnahme durch den Nutzer (damalige Punkte 62–63, jetzt 85–86, 2026-10-26)

**Refactoring-Durchgang (2026-10-26, `/coderefactor`)**, Verhalten unverändert bis auf den
Grammatikfix: Rückfrage- und Statustext als `ui.DeleteMacroText` herausgezogen (8 Tests) — dabei
„1 Zeitplan-Einträge entfernt" in der Statuszeile behoben; `MainFrame#deleteMacro` verschlankt
(`showStateAfterDelete`); `ScheduleStore` mit gemeinsamer `pointsTo`-Bedingung; `RepeatoLogo`
mit benannten Geometrie-Konstanten (Ausgabe in allen Größen bytegleich geprüft).

**Bugfix im Zuge des Refactorings:** Umbenennen/Verschieben eines Makros ließ dessen
Zeitplan-Einträge ins Leere zeigen (Scheduler übersprang sie nur mit Log-Warnung). Neu
`ScheduleStore.retarget(alt, neu)` (3 Tests), aufgerufen aus `renameMacro`/`moveMacro`, danach
`scheduler.reload()`. `mvn test` grün (299 Tests).

---

## S17 · Makro-Beschreibung bearbeiten ✅

*Auf dem GitHub-Stand als „S13“ committet; beim Zusammenführen am 2026-12-15 umbenannt.*

`docs/plan.md` §33. Kontextmenü „Umbenennen…" → „Name und Beschreibung…" (ein Dialog für beides);
der Dialog „Aufnahme speichern" bekommt ein optionales Beschreibungsfeld.

**Automatisiert getestet (TDD)**
- [x] `MacroDescription.normalize`: trimmt, leer/`null` → `null` (3 Tests)
- [x] `Store.updateDescription(Path, …)`: setzt Beschreibung, leer entfernt das Feld aus dem JSON,
  fehlende Datei → `NoSuchFileException` (3 Tests)
- [x] `Store.updateDescription(LoadedMacro, …)` für das offene Makro: schreibt den Stand von der
  Platte statt der im Editor ungespeichert geänderten Aktionen; externe Änderung →
  `ExternalChangeException` (2 Tests)
- [x] `ui.HtmlText.escape` für den Editor-Kopf (2 Tests)
- [x] `mvn test` grün (309 Tests)

**Nur manuell abnehmbar**
- [x] `MainFrame`: Dialog Name + Beschreibung, erst Umbenennen dann Beschreibung; offenes Makro:
  Kopf sofort aktualisiert, `*` bleibt bei ungespeicherten Schritten; Beschreibungsfeld beim
  Speichern einer Aufnahme
- [x] Manuelle Abnahme durch den Nutzer (damalige Punkte 64–66, jetzt 87–89, 2026-10-26)

**Refactoring-Durchgang (2026-10-26, `/coderefactor`)**, Verhalten unverändert bis auf das
Escaping: gemeinsamer Abschluss von Umbenennen/Verschieben als `MainFrame#showRelocated`;
`editNameAndDescription` aufgeteilt (`currentDescription`, `renameIfChanged`); `deleteMacro`
nutzt `isOpenInEditor`; Makroname im Baum-Renderer jetzt über `HtmlText.escape` (Namen mit `&`
wurden ggf. als HTML-Entität gedeutet). `mvn test` grün (309 Tests).

---

## Responsive Hauptfenster 🔄

Bei verkleinertem Fenster wurden die rechten Elemente der Werkzeugleiste abgeschnitten.
Neu: `ui.widgets.WrapLayout` (FlowLayout, dessen Höhe sich nach der verfügbaren Breite richtet)
für die Haupt- und die Schritt-Werkzeugleiste. Die Steuerelemente sitzen jetzt direkt in der
Leiste (kein Unterpanel mehr), Beschriftung + Feld bleiben als Gruppe zusammen.
Mindestgröße des Fensters 480×360.

Nachtrag (2026-10-27): auch die in der Größe veränderbaren Dialoge nutzen `WrapLayout` —
Zeitplan-Übersicht (Leiste „Neuer Zeitplan", Stunde : Minute als Gruppe; Mindestgröße
480×360) und Zeitplan pro Makro (Fußzeile; Mindestgröße 360×260). Die übrigen Dialoge
(Schritt-Editor, Zeitplan-Eintrag, Einstellungen) sind per `pack()` fest und nicht
vergrößerbar, brauchen also keinen Umbruch.

**Nur manuell abnehmbar**
- [x] Headless-Layoutprüfung (jshell): Leiste bricht bei 700/350 px um, kein Element ragt über
  den Rand, beim Vergrößern wieder einzeilig; Layout übersteht `updateComponentTreeUI`
- [ ] Manuelle Abnahme: Fenster schmal ziehen → Knöpfe brechen um und bleiben sichtbar; Theme
  hell/dunkel wechseln; Kompakt-Modus an/aus (Aufnahme/Play/Stopp wieder vorne in der Leiste)
- [x] Headless-Layoutprüfung Zeitplan-Übersicht: Leiste „Neuer Zeitplan" bricht bei 480 px
  um, kein Element ragt über den Rand, bei 780 px wieder einzeilig
- [ ] Manuelle Abnahme: Zeitplan-Übersicht und Zeitplan-Dialog schmal ziehen → alles bleibt
  sichtbar und bedienbar

---

## Zusammenführung mit dem GitHub-Stand ✅

Am 2026-12-15 war `origin/master` seit dem 2026-09-18 eigenständig weiterentwickelt worden
(App-Logo, Makro löschen, Makro-Beschreibung, umbrechende Werkzeugleisten, Releases v0.2.0 und
v0.3.0). Der lokale Stand (S12–S15) wurde vorher als Branch `lokal-dez` gesichert und dann
zusammengeführt:

- Abschnittsnummern: lokale §27–§30 bleiben, die GitHub-Abschnitte sind jetzt §31 (App-Logo),
  §32 (Makro löschen, erste Fassung) und §33 (Makro-Beschreibung); Slices S12/S13 des GitHub-Stands
  heißen jetzt S16/S17, ihre Abnahmepunkte 62–66 jetzt 85–89.
- Löschen: die S14-Fassung bleibt, die erste Fassung ist entfernt (siehe S16); Entf-Taste
  übernommen.
- Werkzeugleiste: `WrapLayout` und Gruppen aus dem GitHub-Stand, Tooltips aus S15 daran angebracht.
- `mvn test` grün (391 Tests).
- [x] Manuelle Abnahme durch den Nutzer (Punkte 90–91) — abgenommen 2026-12-18

---

## S18 · Native Linux-Paketierung `.deb` ✅

Plan: `docs/plan.md` §34 (freigegeben 2026-12-16, Wayland-Hinweis ausdrücklich mit rein).

- [x] `AutostartCommandTest` (6 Tests) failing bestätigt, dann `AutostartCommand` implementiert:
  `jpackage.app-path` gesetzt → Starter direkt, sonst `java -jar` / `javaw -jar`; Pfade
  immer in Anführungszeichen. Linux- und Windows-Installer bekommen den Befehl übergeben
  (`WindowsAutostartInstallerTest` neu, 2 Tests; `LinuxAutostartInstallerTest` +1).
- [x] `WaylandHintTest` (8 Tests) failing bestätigt, dann `org.repeato.platform.WaylandHint`;
  `Settings.waylandHintDismissed` (Round-Trip in `SettingsStoreTest`); Dialog in
  `Main.showWaylandHintIfNeeded` (UI, manuell abzunehmen).
- [x] `packaging/build-deb.sh`, `packaging/repeato.png`, `packaging/linux/Repeato.desktop`
  (Vorlage mit `StartupWMClass=org-repeato-Main`).
- [x] `.deb` gebaut (`repeato_0.3.0_amd64.deb`, zunächst ~47 MB) und statisch geprüft: `Depends`
  enthält die JNativeHook-Bibliotheken, `.desktop` mit `StartupWMClass`, postinst registriert
  den Menüeintrag über `xdg-desktop-menu`.
- [x] Am entpackten Paket geprüft: Der Starter setzt `jpackage.app-path` und nutzt die
  gebündelte Runtime. Die WM-Klasse des Fensters ist per `xprop` `org-repeato-Main`.
  Installation per `apt` sowie Aufnahme und Wiedergabe sind **nicht** geprüft, das bleibt
  manuelle Abnahme.
- [x] **Schlanke Runtime** (Nachtrag, Nutzerwunsch vor dem Commit): `packaging/runtime-modules.txt`
  (`jdeps`: `java.base, java.desktop, java.naming, java.sql`, dazu `jdk.localedata` für die
  deutschen Wochentage; per `jlink`-Probe bestätigt, ohne das Modul stünde „Mon“ statt „Mo.“).
  `packaging/check-modules.sh` bricht ab, wenn die Liste nicht reicht (Negativprobe mit
  entferntem `java.naming` schlägt an). Läuft in `build-deb.sh` und in der CI. `.deb` 47 → 30 MB,
  installiert 176 → 100 MB. Die App startet aus dem schlanken Paket ohne Fehler, das Fenster geht
  auf. README-Befehl für Windows nimmt dieselbe Liste.
- [x] **Fehler aus der ersten Abnahme (Punkt 92):** Start aus `/opt` scheiterte mit
  `UnsatisfiedLinkError`, weil JNativeHook neben das root-eigene JAR entpacken wollte; aus dem
  Menü öffnete sich nichts, weil der `Error` den Fensteraufbau abbrach. Fix:
  `NativeLibraryDir` (5 Tests, failing bestätigt) → `~/.repeato/native/<version>`;
  `JNativeHookInputSource` übersetzt `LinkageError`. Beides mit schreibgeschützten Ordnern
  nachgestellt (`docs/plan.md` §34).
- [x] Branch-Coverage: `AutostartCommand` 10/10, `WaylandHint` 8/8. `AutostartInstallers`
  liest nur Umgebung und Properties (Adapter) und bleibt außen vor, wie bisher.
- [x] `mvn test` grün (413 Tests).
- [x] README (Linux-Installation, eigener Build), `docs/plan.md` §2, §19, §21, §34 nachgezogen.
- [x] Refactoring: Leer-Normalisierung des Starter-Pfads im Compact-Constructor von
  `AutostartCommand` statt in einer umgehbaren `of()`-Fabrik; gemeinsames `Main.saveSettings`
  für beide Startdialoge. `mvn test` weiter grün (413 Tests).
- [x] Manuelle Abnahme durch den Nutzer (Punkte 92–98) — abgenommen 2026-12-18

---

## S19 · Bugfix: offenes, geändertes Makro umbenennen/verschieben ✅

Spezifikation: `docs/plan.md` §33, „Offener Fund“ (2026-12-18 umgesetzt).

**Kern (TDD)**
- [x] `LoadedMacro.relocatedTo(Path)`: derselbe Stand (Makro-Objekt samt ungespeicherter
  Änderungen, Zeitstempel) unter neuem Pfad
- [x] `StoreTest`: umbenanntes bzw. verschobenes offenes Makro lässt sich ohne
  `ExternalChangeException` unter dem neuen Pfad speichern (das Verschieben der Datei behält den Zeitstempel bei);
  `relocatedTo` behält Makro-Objekt und Zeitstempel — Tests vor der Umsetzung rot bestätigt
- [x] `mvn clean test` grün (416 Tests); `relocatedTo` hat keine Zweige

**Nur manuell abnehmbar**
- [x] `MainFrame.showRelocated`: Ist das Makro offen, wird `currentLoaded` umgehängt,
  Screenshot-Ordner und Fenstertitel nachgezogen und der neue Baumeintrag ohne
  Auswahl-Listener markiert; der Baum wird ohne Listener neu gelesen
- [x] Manuelle Abnahme durch den Nutzer (Punkt 99) — abgenommen 2026-12-18

---

## S21 · `CLICK_ELEMENT`: Wiedergabe mit Koordinaten-Rückfall ✅

Spezifikation: `docs/plan.md` §36 (Entscheidungen vom Nutzer freigegeben 2026-12-18).

**Kern (TDD, jeweils rot bestätigt vor der Umsetzung)**
- [x] Paket `org.repeato.element`: Port `ElementTree` (+ `NONE`), `Element`, `ElementLevel`,
  `Bounds`; `SelectorMatcher` (Ebenen als Vorfahren, exakter Vergleich, ausgeblendete
  Teilbäume übersprungen, nächster Treffer zu den Koordinaten, Knotenobergrenze 5000);
  `ElementActions` (click → press → activate → jump, sonst Aktion 0)
- [x] `ClickElementAction` als Typ `CLICK_ELEMENT` (erbt von `CLICK`), Selektor als Liste,
  optionaler `timeout` (Standard 3000 ms), `toPlainClick()`
- [x] `ElementLocator`: Suchen mit Wiederholung alle 250 ms bis zum Timeout über die
  `TimeSource`; `TimeSource.millis()` als Default-Methode ergänzt
- [x] `Player`: Entscheidungskette — Auslösen per Aktion nur bei Linksklick, einfach, ohne
  gehaltene Taste; sonst Koordinaten + Warnung; Dry-Run sucht, löst aber nicht aus; Not-Aus
  bricht die Suche ab
- [x] UI-Modelle: `ActionTableModel` (Detailtext, `replace`), `SelectorText`
- [x] `mvn test` grün (484 Tests); Branch-Coverage aller neuen Kernklassen 100 %
  (offene Player-Zweige stammen aus früheren Slices)

**Adapter und Oberfläche (nur manuell abnehmbar)**
- [x] `backend/atspi/AtSpiElementTree` über `dbus-java` 5.2.2; am echten Bus geprüft
  (Wayland-Sitzung): Anwendungen, Rollen, Namen, Rechtecke, Zustände, Suche per
  `SelectorMatcher` (gnome-shell `menu „System“` in ≈ 300–500 ms) — auch aus dem Fat-JAR und
  aus einer jlink-Runtime mit der `.deb`-Modulliste. **Auslösen nicht automatisiert geprüft**
- [x] Build: `ServicesResourceTransformer` im Shade-Plugin; `packaging/runtime-modules.txt`
  um `jdk.net`, `jdk.security.auth` ergänzt (von `check-modules.sh` gemeldet)
- [x] Schritt-Editor: Selektor nur anzeigen, „In normalen Klick umwandeln“
- [x] Einstellungen → Wiedergabe: Schalter „Bedienelemente erkennen“ (nur Linux, systemweit)
- [x] Manuelle Abnahme durch den Nutzer (Punkte 100–104) — abgenommen 2026-12-18
  (101 unter Wayland und Xorg: Button zweimal und Link per AT-SPI ausgelöst, Maus unbewegt;
  104 mit neu gebautem und installiertem `.deb`, Dry-Run löst nichts aus)

---

## S22 · `CLICK_ELEMENT`: Aufnahme speichert den Selektor ✅

Spezifikation: `docs/plan.md` §36, „Aufnahme (S22)“ samt Präzisierungen und Befunden.

- [x] Kern (TDD): `ElementAtPoint`, `SelectorBuilder`, `SelectorCapture` (Gegenprobe),
  `BackgroundElementProbe` (Budget 1 s ab Klick)
- [x] `Recorder`: ein Eintrag je Ereignis statt paralleler Listen; `Compactor`: einfacher
  Linksklick mit Selektor → `CLICK_ELEMENT`
- [x] Bugfix aus S21: Der Adapter las übersetzte Aktionsnamen bzw. bei Firefox das
  Tastenkürzel, jetzt `Action.GetName` — ändert auch die Aktionswahl bei der Wiedergabe
- [x] Vorabtest in Firefox (Xorg): 6 von 6 Klickzielen einer Testseite richtig erkannt,
  ≈ 200–260 ms je Klick; Textfeld wie gewollt ohne Selektor
- [x] Manuelle Abnahme durch den Nutzer (Punkte 111–117) — abgenommen 2026-12-21
- [x] Refactoring-Durchlauf
- [x] Commit, PR gemergt, CI grün (2026-12-21)

---

## S23 · Bugfix: Dateirechte und Zeitplaner ✅

- [x] `StoreTest`: Rechte trotz vorhandenem `logs/`, Korrektur bestehender Installationen, eigenes
  Makroverzeichnis unberührt
- [x] `ScheduleCalculatorTest`: Wochenplan mit leeren und fehlenden Wochentagen
- [x] `SchedulerTest`: defekter Eintrag, werfender Listener, Fehler beim Melden und Speichern
- [x] KI-1 mit dem gebauten JAR in einem Test-Home nachgestellt: `700` bei neuer und bestehender
  Installation
- [x] Branch-Coverage: `Scheduler` und `ScheduleCalculator` vollständig. Offen bleiben der
  Windows-Zweig in `DirectoryPermissions` und ein Lesefehler beim rekursiven Löschen in `Store`
- [x] Manuelle Abnahme (Punkte 105 und 106, 2026-12-21). Die Meldung in der Statuszeile hat der
  Nutzer nicht gesehen; sie wurde stattdessen in einem Lauf mit Test-Home aus dem laufenden
  Programm ausgelesen

---

## S24 · Bugfix: Unvollständige, von Hand bearbeitete Dateien ✅

- [x] `MacroCodecTest`, `ScheduleCodecTest`: fehlende Felder, leere Dateien, leere Schritte/Einträge
- [x] `ScheduleCalculatorTest`: Vollständigkeit je Wiederholungsart
- [x] Tabellenmodelle: „unvollständig“, dazu ältere Lücken geschlossen
- [x] Start mit Test-Home geprüft: Hauptfenster öffnet sich mit `{}`, leerer Makrodatei und leerer
  `schedule.json`; der Bearbeiten-Dialog öffnet unvollständige Einträge mit Vorgaben
- [x] Manuelle Abnahme (Punkte 107 und 108, 2026-12-21)

---

## S25 · Bugfix: „Wiedergabe“ spielt immer das angezeigte Makro ✅

- [x] Fehler vor der Änderung mit Prüfskript im Test-Home belegt (Dry-Run), danach ohne Abweichung:
  Ladefehler, Makrowechsel im Countdown, zweiter Start, ungespeicherte Änderung, Countdown 0
- [x] `mvn package` in sauberer Kopie grün (514 Tests, keine neuen — reine UI-Schicht)
- [x] Manuelle Abnahme (Punkte 109 und 110, 2026-12-21)

---

## S26 · Bugfix: Geplanter Lauf nur, wenn Repeato frei ist ✅

- [x] Fehler vor der Änderung mit Prüfskript im Test-Home belegt (Makros nur aus Wartezeiten, ohne
  globalen Hook), danach ohne Abweichung
- [x] `StartGuardTest`, Branch-Coverage von `StartGuard` vollständig; `mvn test` grün (562 Tests)
- [x] Manuelle Abnahme (Punkte 118–121, 2026-12-21)
- [x] Nachtrag aus der Abnahme: Knöpfe ausgegraut, solange nichts starten darf (Prüfskript vorher/nachher)
- [x] Manuelle Abnahme des Nachtrags (Punkt 122, 2026-12-21)
- [x] Refactoring-Durchlauf
- [x] Commit, PR gemergt, CI grün (2026-12-21)

---

## S27 · Bugfix: Aufnahme behält Pausen am Anfang und Ende ✅

Spezifikation: `docs/plan.md` §41. Behebt KI-19.

- [x] Plan in `docs/plan.md` §41 (Entscheidungen mit dem Nutzer 2026-12-22)
- [x] Freigabe des Plans (2026-12-22)
- [x] TDD-Umsetzung `Recorder` und `Compactor`, Verdrahtung in `MainFrame` — `mvn test` grün (578 Tests)
- [x] Branch-Coverage im Kern geschlossen: alle neuen Zweige abgedeckt, offen bleibt nur ein
  vorbestehender in `Recorder.removeKeyDownEvents`
- [x] Manuelle Abnahme (Punkte 123–126, 2026-12-22). Dabei gefunden, nicht Teil von S27: KI-20
  (Rechtsklick) und der stillstehende Mauszeiger in der VirtualBox-VM (siehe KI-20 und Hinweis darunter)
- [x] Refactoring-Durchlauf: `Compactor.assignDelaysAndCollect` ohne Platzhalter `-1`, ohne
  `span` reicht die Aufnahme vom ersten bis zum letzten Schritt; Stillstand-Bedingung in
  `Recorder.approachStart` benannt — `mvn verify` grün (578 Tests)
- [x] Commit, PR #7 gemergt, CI grün (2026-12-22)

---

## S28 · Bugfix: Rechtsklick wird als Rechtsklick aufgenommen ✅

Spezifikation: `docs/plan.md` §42. Behebt KI-20.

- [x] Plan in `docs/plan.md` §42
- [x] Freigabe des Plans (2026-12-22)
- [x] TDD: Test auf richtige Zuordnung, Fehlschlag bestätigt, Adapter korrigiert — `mvn verify` grün (578 Tests)
- [x] Branch-Coverage: `JNativeHookMouseMapping` 6/6 Zweige
- [x] Manuelle Abnahme (Punkte 127–128, 2026-12-22)
- [x] Refactoring-Durchlauf — Zuordnung bleibt minimal; nur Tippfehler im Testnamen korrigiert, `mvn verify` grün (578 Tests)
- [x] Commit, PR, CI grün (PR #8, gemerged 2026-12-22)

---

## S29 · Fehler & Logging nachziehen, Teil Kern ✅

Spezifikation: `docs/plan.md` §43. Behebt KI-6 bis KI-9. Teil UI (KI-3 bis KI-5) folgt als S30.

- [x] Plan in `docs/plan.md` §43
- [x] Freigabe durch den Nutzer (2026-12-22)
- [x] Tests zuerst (7 neue, failing bestätigt): `PlayerTest`, `MacroLinkerTest`, `UncaughtExceptionLoggerTest`; Hilfsklasse `LogCapture`
- [x] Implementierung KI-6, KI-7, KI-8, KI-9 — `mvn verify` grün (585 Tests)
- [x] Branch-Coverage: neue Zweige in `Player` und `MacroLinker` abgedeckt; Rückfall in `AutostartInstallers.runningJarPath` bewusst ungetestet (§43)
- [x] Manuelle Abnahme (§43, „Manuelle Abnahme“, 2026-12-22)
- [x] Refactoring-Durchlauf — Diff bleibt minimal; nur eine überflüssige Variable in `PlayerTest` entfernt, `mvn verify` grün (585 Tests)
- [x] Commit, PR #9, CI grün (vom Nutzer bestätigt 2026-12-23)

---

## S30 · Fehler & Logging nachziehen, Teil UI ✅

Spezifikation: `docs/plan.md` §44. Behebt KI-3 bis KI-5.

- [x] Plan in `docs/plan.md` §44
- [x] Freigabe durch den Nutzer (2026-12-23)
- [x] Tests zuerst (`ErrorTextTest`, 5 Tests), failing bestätigt
- [x] Implementierung KI-3, KI-4, KI-5 — `mvn verify` grün (590 Tests)
- [x] Branch-Coverage für `ErrorText` geschlossen (8/8); übrige Änderungen sind Swing-Verdrahtung, nur manuell abnehmbar
- [x] Manuelle Abnahme (§44, „Manuelle Abnahme“, 2026-12-25). Punkte 1–6 bestanden, alle Fehlerfälle mit Stacktrace im Log. Bei 6.3 schlugen nur die Aufräumbefehle der Anleitung fehl, weil es vorher keine `schedule.json` gab; die Anleitung ist korrigiert. Dabei gefunden, nicht Teil von S30: KI-21
- [x] Refactoring-Durchlauf (2026-12-25) — gemeinsamer `ErrorDialog` statt sechs Kopien, `screenshotsUnavailable` lokal statt als Feld, Hook-Fehler über `reportStatusFailure`; `mvn verify` grün (590 Tests). Dabei gefunden, nicht Teil von S30: KI-22
- [x] Kurze Nachprüfung durch den Nutzer: Fehlerdialog im Zeitplan, Aufnahmestart (2026-12-25)
- [x] Commit, PR #10, CI grün (vom Nutzer bestätigt 2026-12-25)

---

## S31 · Echter Linter statt reiner Kompilierprüfung ✅

Spezifikation: `docs/plan.md` §45.

- [x] Plan freigegeben (2026-12-25), in `docs/plan.md` §45 eingetragen
- [x] PMD mit `config/pmd.xml` an `mvn verify` gebunden, CI auf `mvn -B verify` umgestellt; kein Fund im bestehenden Code
- [x] Gegenprobe mit absichtlich fehlerhaftem Code: alle sieben Regeln greifen, `mvn verify` wird rot
- [x] Hook: Kompilierfehler in neuen Dateien werden erkannt (vorher übersehen), Nicht-Java-Dateien übersprungen. PMD wegen der Laufzeit nicht im Hook (§45)
- [x] `mvn clean verify` grün (590 Tests). Die früher für S30 genannte Zahl 600 war falsch gezählt (vermutlich veraltete Berichte in `target/`) und ist korrigiert
- [x] Manuelle Abnahme (§45, 2026-12-25)
- [x] Refactoring-Durchlauf (2026-12-25) — ungenutzten Checkstyle-Zweig aus dem Hook entfernt, `mvn verify` in der README ergänzt
- [x] Commit, PR #11, CI grün (vom Nutzer bestätigt 2026-12-25)

---

## S32 · CD, Teil Linux: Release-Entwurf mit `.deb` per Tag 🟡

Spezifikation: `docs/plan.md` §46.

- [x] Plan freigegeben (2026-12-30), in `docs/plan.md` §46 eingetragen
- [x] `packaging/test-checks.sh` failing bestätigt, dann `check-tag.sh` und `check-deb.sh`; läuft auch in der CI
- [x] `.github/workflows/release.yml`, Version 0.4.0, README „Creating a release“
- [x] Lokal auf Rechner B: `mvn clean verify` grün (590 Tests), `.deb` gebaut, Abhängigkeiten vollständig
- [x] Workflow auf GitHub gelaufen (2026-12-30): `v0.4.0` grün mit Entwurf, `v9.9.9` bricht bei der Tag-Prüfung ab
- [x] Manuelle Abnahme (Punkte 129–131, 2026-12-30); auf Rechner A (Ubuntu 24.04) nicht getestet, Entscheidung des Nutzers: geringes Risiko, da das Paket auf 24.04 gebaut wird
- [x] Refactoring-Durchlauf (2026-12-30) — Paketpfad in `build-deb.sh` nur noch an einer Stelle
- [ ] Commit, PR, CI grün; danach Tag `v0.4.0` auf `master`

---

## Manuelle Abnahme

Vom **Nutzer** auf Windows oder in einer Linux-Xorg-Sitzung durchzuführen.
Auf der Entwicklungsmaschine (Wayland) nicht prüfbar. Quelle: `docs/plan.md` §18.

| # | Prüfung | Slice | Status |
|---|---|---|---|
| 1 | Links-, Rechts-, Mittelklick werden aufgezeichnet | S3 | ✅ |
| 2 | Doppelklick wird als `CLICK count:2` erkannt | S3 | ✅ |
| 3 | Scrollen vertikal | S3 | ✅ |
| 4 | Drag-and-drop, Pfad bleibt erhalten | S3 | ✅ |
| 5 | `Strg+C` landet als `HOTKEY`, nicht als vier Einzelereignisse | S3 | ✅ |
| 6 | Umlaute und Sonderzeichen (`ä ß @ €`) werden korrekt wiedergegeben | S2 | ✅ |
| 7 | Gedrückt gehaltene Taste (`KEY_DOWN`/`KEY_UP`) | S3 | ✅ |
| 8 | Stopp-Hotkey landet **nicht** in der Aufnahme | S5 | ✅ |
| 9 | Wiedergabe auf dem zweiten Monitor trifft | S2 | ✅ |
| 10 | Wiedergabe nach Auflösungswechsel trifft (`SCREEN_RELATIVE`) | S2 | ✅ |
| 11 | Not-Aus mitten im Drag → keine hängende Maustaste | S5 | ✅ |
| 12 | Not-Aus bei gedrücktem `Strg` → keine hängende Modifier-Taste | S5 | ✅ |
| 13 | Not-Aus während langer `WAIT`-Aktion greift sofort | S5 | ✅ |
| 14 | Endloswiedergabe lässt sich mit `Pause` beenden | S5 | ✅ |
| 15 | Geschwindigkeit 0,25× und 5× verhalten sich plausibel | S5 | ✅ |
| 16 | Klick-Screenshots zeigen den Zustand **vor** dem Klick | S7 | ✅ |
| 17 | Geplanter Start zeigt Vorwarnfenster und lässt sich abbrechen | S8 | ✅ |
| 18 | Makro läuft nach Löschen des `.thumbs`-Ordners weiter | S7 | ✅ |
| 19 | Autostart-Häkchen legt den Eintrag an und entfernt ihn wieder | S8 | ✅ |
| 20 | Schritt bearbeiten (Delay, Text, X/Y je nach Typ), löschen, per Hoch/Runter verschieben — Schrittliste aktualisiert sich sofort | S6 | ✅ |
| 21 | Sternchen im Titel erscheint bei Änderung, verschwindet nach „Speichern" | S6 | ✅ |
| 22 | Makrowechsel im Baum bei ungespeicherten Änderungen fragt nach, Datei parallel im Texteditor geändert löst beim Speichern die Konfliktwarnung aus | S6 | ✅ |
| 23 | Wiedergabe trifft bei Windows-Anzeigeskalierung ≠ 100 % (z. B. 150 %) — DPI-Fix nach Meldung vom 2026-09-06 | S6 | ✅ |
| 24 | Wiedergabe trifft bei mehreren Monitoren mit unterschiedlicher Skalierung (bekannte Restgrenze an der Monitorgrenze, `plan.md` §6) | S6 | ✅ (2026-12-14) |
| 25 | Einstellungen-Dialog: Hotkeys umbelegen wirkt sofort (alte Kombination reagiert nicht mehr, neue schon), ungültige Eingabe wird abgewiesen | S9 | ✅ |
| 26 | Dunkles Thema bleibt nach Neustart erhalten (aus `settings.json` gelesen) | S9 | ✅ |
| 27 | Einmaliger Hinweis erscheint beim allerersten Start und danach nicht mehr | S9 | ✅ |
| 28 | Nach Wiedergabe/Aufnahme steht ein neuer Eintrag in `~/.repeato/logs/repeato.log` | S9 | ✅ |
| 29 | Menüleiste zeigt die Reihenfolge Einstellungen, Zeitplan, Ansicht | S10 | ✅ |
| 30 | ~~„Ansicht → Kompakter Modus" reduziert das Fenster …~~ — **durch S-UI6 ersetzt** (eigene schwebende Karte statt geschrumpftem Fenster, siehe Punkte 47–53) | S10 | ❌ |
| 31 | „Einstellungen → Durchsuchen…" öffnet einen Verzeichnisauswahldialog und übernimmt den gewählten Pfad korrekt ins Textfeld; Speicherortwechsel wirkt wie zuvor erst nach Neustart | S10 | ✅ |
| 32 | `Repeato-0.1.0.exe` installiert und startet Repeato auf einem Windows-Rechner ohne separat installiertes Java (Installations-Assistent, Startmenü-/Desktop-Verknüpfung, Deinstallation über „Apps") | S11 | ✅ |
| 33 | Countdown-Karte erscheint vor Aufnahme und Wiedergabe mittig und lässt sich mit `Esc` abbrechen | S-UI3 | ✅ |
| 34 | Aufnahme-Leiste liegt sichtbar über der aufgezeichneten Anwendung, die Laufzeit läuft, und die Anwendung behält den Tastaturfokus | S-UI3 | ✅ |
| 35 | „Stoppen" in der Leiste führt zum Speichern-Dialog, „Verwerfen" nach Rückfrage nicht | S-UI3 | ✅ |
| 36 | Not-Aus während Countdown und während Aufnahme lässt kein schwebendes Fenster zurück | S-UI3 | ✅ |
| 37 | Vorwarnfenster zeigt Zeitplan und Fortschrittsbalken; „Jetzt starten" startet sofort | S-UI3 | ✅ |
| 38 | Schritt-Editor per Doppelklick: Kopfzeile zeigt Schrittnummer + Aktionstyp, Felder (X/Y/Pause bzw. Text/Pause) passend zum Aktionstyp, „Speichern" übernimmt Änderungen, „Abbrechen"/Fenster schließen verwirft sie | S-UI4 | ✅ |
| 39 | Screenshot-Box zeigt bei CLICK/DRAG mit vorhandenem Thumbnail das Bild, sonst „kein Screenshot vorhanden"; bei anderen Aktionstypen fehlt die Box ganz | S-UI4 | ✅ |
| 40 | „Duplizieren" im Editor fügt eine Kopie direkt hinter dem Schritt ein und schließt den Dialog, Schrittliste aktualisiert sich | S-UI4 | ✅ |
| 41 | „Nach oben"/„Nach unten" im Editor verschieben den Schritt (am ersten/letzten Schritt deaktiviert), „Löschen" entfernt ihn — jeweils Dialog schließt sich danach | S-UI4 | ✅ |
| 42 | `Esc` schließt den Schritt-Editor wie „Abbrechen" | S-UI4 | ✅ |
| 43 | Einstellungen-Dialog: Kategorien links sind klickbar, wechseln die Feldergruppe rechts sofort | S-UI5 | ✅ |
| 44 | Theme (Hell/Dunkel) und Kompakt-Modus im Dialog wirken nach „Speichern" wie die bisherigen Menüpunkte und bleiben mit „Ansicht" synchron (beide Richtungen) | S-UI5 | ✅ |
| 45 | Koordinatenmodus-Karte anklicken übernimmt den gewählten Modus nach „Speichern" korrekt (`SCREEN_RELATIVE`/`ABSOLUTE`) | S-UI5 | ✅ |
| 46 | „Durchsuchen…" öffnet weiterhin den Verzeichnisauswahldialog; ungültige Hotkey-Eingabe zeigt die Warnung und hält den Dialog offen statt ihn zu schließen | S-UI5 | ✅ |
| 47 | Kompakt-Modus aktivieren (Menü) lässt das Hauptfenster verschwinden und zeigt die schwebende Karte mit korrektem Makronamen + Wiederholungs-Text | S-UI6 | ✅ |
| 48 | Aufnahme/Wiedergabe/Stopp funktionieren aus der Kompakt-Karte heraus identisch zum Vollfenster | S-UI6 | ✅ |
| 49 | Erweitern-Knopf („⤢") bringt das Vollfenster zurück, „Ansicht → Kompakter Modus" ist danach unchecked | S-UI6 | ✅ |
| 50 | Kompakt-Karte folgt Hell-/Dunkel-Theme beim Wechsel | S-UI6 | ✅ |
| 51 | Tray „Öffnen" holt im Kompakt-Modus die Karte nach vorne statt das Vollfenster zu erzwingen; im Vollfenster-Zustand weiterhin das Vollfenster | S-UI6 | ✅ |
| 52 | Start mit „Minimiert im Tray starten" **und** Kompakt-Modus zugleich aktiv: nichts erscheint beim Programmstart, erstes „Öffnen" aus dem Tray zeigt korrekt die Karte | S-UI6 | ✅ |
| 53 | Globale Hotkeys (Aufnahme-Toggle, Wiedergabe-Start, Stopp) funktionieren, während nur die Kompakt-Karte sichtbar ist | S-UI6 | ✅ |
| 54 | Kompakt-Karte lässt sich an der Kopfzeile per Ziehen frei auf dem Bildschirm verschieben (auch über Monitorgrenzen) | S-UI6 | ✅ |
| 55 | Zeitplan-Übersicht (Menü „Zeitplan" → „Zeitplan-Übersicht…") zeigt alle Einträge aller Makros korrekt (Wiederholung, Nächster/Letzter Lauf, Aktiv-Status) | S-UI7 | ✅ |
| 56 | „Aktiv"-Toggle pausiert/reaktiviert einen Eintrag sofort, pausierte Zeile bleibt grau markiert und der Scheduler löst für sie nichts mehr aus (auch nach Neustart der App) | S-UI7 | ✅ |
| 57 | Neuer Zeitplan über die untere Leiste: „einmalig"/„täglich" legt direkt an, „wöchentlich" öffnet den bekannten Zeitplan-Eintrag-Dialog vorbelegt mit dem gewählten Makro; Doppelklick auf eine Zeile öffnet den bestehenden Pro-Makro-Zeitplan-Dialog | S-UI7 | ✅ |
| 58 | „Mit Windows starten"-Toggle im Übersicht-Dialog bleibt synchron mit dem Menüpunkt „Zeitplan → Autostart einrichten" (beide Richtungen) | S-UI7 | ✅ |
| 59 | Zeitplan-Dialog eines Makros (Baum-Kontextmenü „Zeitplan…“): Liste zeigt die Einträge, „Neu…“/„Bearbeiten…“ öffnen den Zeitplan-Eintrag-Dialog im neuen Look, „Löschen“ entfernt den ausgewählten Eintrag sofort | S-UI8 | ✅ |
| 60 | Zeitplan-Eintrag-Dialog: Typ-Umschalter (Einmalig/Täglich/Wöchentlich), Uhrzeit-, Datums- und Wochentage-Felder übernehmen bestehende Werte beim Bearbeiten korrekt; „Wöchentlich“ ohne gewählten Wochentag zeigt die Warnung und speichert nicht; `Esc` schließt wie „Abbrechen“ | S-UI8 | ✅ |
| 61 | Dunkel-Theme: Segmentierte Auswahl (z. B. Zeitplan-Typ, Einstellungen-Theme) hat einen sichtbaren Rahmen und eine sichtbare Auswahl-Füllung; Kategorie-Zähler-Badges im Baum sind lesbar | S-UI8 | ✅ |
| 62 | „Makro-Aufruf einfügen…“ fügt hinter dem gewählten Schritt einen `RUN_MACRO`-Schritt mit dem gewählten Ziel ein; Sternchen im Titel, nach „Speichern“ steht der Schritt in der JSON-Datei | S12 | ✅ |
| 63 | Wiedergabe: das Untermakro läuft an der richtigen Stelle, danach geht das Hauptmakro weiter | S12 | ✅ |
| 64 | Not-Aus während des Untermakros → keine hängenden Tasten/Maustasten | S12 | ✅ |
| 65 | Ziel umbenennen oder löschen → Wiedergabe startet nicht, Statuszeile nennt den kaputten Verweis | S12 | ✅ |
| 66 | Zyklus (von Hand im JSON, A ruft B, B ruft A) → Wiedergabe startet nicht, Meldung zeigt die Kette | S12 | ✅ |
| 67 | Schritt-Editor: Ziel eines `RUN_MACRO`-Schritts lässt sich ändern | S12 | ✅ |
| 68 | Zeitplan-Lauf eines Makros mit Makro-Aufruf funktioniert | S12 | ✅ |
| 69 | Aufnahme per Stopp-Knopf in der Aufnahme-Leiste beenden → letzter Schritt ist der letzte echte, kein `MOUSE_DOWN`/keine Anfahrt zur Leiste | S13 | ✅ |
| 70 | Dasselbe mit „■ Stopp Aufnahme“ in der Werkzeugleiste und in der Kompakt-Karte | S13 | ✅ |
| 71 | Aufnahme per Stopp-Hotkey beenden, nachdem zuletzt geklickt wurde → dieser letzte Klick bleibt erhalten | S13 | ✅ |
| 72 | „Verwerfen“ → „Weiter aufnehmen“ → weiter aufnehmen und stoppen: weder der Verwerfen-Klick noch der Klick in der Rückfrage stehen im Makro; „Verwerfen“ bestätigt verwirft wie bisher | S13 | ✅ |
| 73 | Rechtsklick auf ein Makro → „Löschen…“ (rot) → „In den Papierkorb“: Makro verschwindet aus dem Baum, liegt samt `.thumbs`-Ordner im Papierkorb und lässt sich von dort zurückholen | S14 | ✅ |
| 74 | Rechtsklick auf eine Kategorie mit Unterkategorie → Rückfrage nennt die Makro-Anzahl; der ganze Ordner landet als ein Eintrag im Papierkorb | S14 | ✅ |
| 75 | Makro mit Zeitplan löschen → Rückfrage nennt „1 Zeitplan wird ebenfalls entfernt.“; danach fehlt er in der Zeitplan-Übersicht | S14 | ✅ |
| 76 | Makro löschen, das von einem anderen per `RUN_MACRO` aufgerufen wird → Rückfrage listet den Aufrufer; nach dem Löschen meldet dessen Wiedergabe den kaputten Verweis | S14 | ✅ |
| 77 | Geöffnetes Makro mit ungespeicherter Änderung löschen → Rückfrage warnt; danach ist der Editor leer, kein Sternchen im Titel. Ein **anderes** Makro löschen → das geöffnete bleibt geöffnet und ausgewählt | S14 | ✅ |
| 78 | Während Aufnahme oder Wiedergabe ist „Löschen…“ ausgegraut; „Abbrechen“ und `Esc` in der Rückfrage löschen nichts | S14 | ✅ |
| 79 | Gibt es keinen Papierkorb (vermutlich je nach Linux-Desktop), kommt die zweite Rückfrage „Endgültig löschen“; nur nach Bestätigung ist das Makro weg | S14 | ✅ |
| 80 | Maus ca. eine halbe Sekunde über Aufnahme/Wiedergabe/Stopp/Pause, Geschwindigkeit (Feld **und** Schnellwahl-Segmente, auch über dem Zahlenfeld und den Pfeilen), Wiederholungen, endlos, Dry-Run, Screenshots und den Schritt-Werkzeugen halten → Erklärung erscheint, lange Texte umgebrochen, bleibt ca. 20 s stehen | S15 | ✅ |
| 81 | Tooltips von Aufnahme/Wiedergabe/Stopp nennen das Tastenkürzel; Hotkey in den Einstellungen ändern und speichern → Tooltip zeigt sofort das neue Kürzel | S15 | ✅ |
| 82 | Einstellungsdialog: jede Einstellung zeigt ihre Erklärung, sowohl über der Beschriftung als auch über dem Feld/Schalter; die beiden Koordinatenmodus-Karten haben je eine eigene | S15 | ✅ |
| 83 | Menüpunkte (Ansicht, Einstellungen, Zeitplan, Rechtsklick im Makrobaum), Schritt-Bearbeiten-Dialog, Zeitplan-Übersicht (inkl. Aktiv-Schalter in der Tabelle), Zeitplan-Eintrag und „Einfügen“ im Makro-Aufruf-Dialog zeigen ihre Erklärungen | S15 | ✅ |
| 84 | Kompaktleiste: „⤢“ und die drei Knöpfe zeigen ihre Tooltips, obwohl die Leiste keinen Fokus hat; nach Hell/Dunkel-Wechsel passen die Tooltip-Farben zum Thema | S15 | ✅ |
| 85 | Makro löschen per Kontextmenü und Entf: Rückfrage nennt Papierkorb und ggf. Zeitplan-Anzahl; danach liegen Makro und `.thumbs` im Windows-Papierkorb, die Zeitplan-Einträge sind aus der Übersicht verschwunden, ein offener Editor ist leer; während Wiedergabe ist „Löschen…" ausgegraut — *erste Fassung, ersetzt durch S14 (Punkte 73–79, 90)* | S16 | ✅ |
| 86 | Makro mit Zeitplan umbenennen und verschieben: Zeitplan-Übersicht zeigt danach den neuen Namen/Pfad, der Eintrag löst weiterhin aus | S16 | ✅ |
| 87 | Rechtsklick → „Name und Beschreibung…“: Beschreibung nachtragen erscheint sofort im Editor-Kopf und steht in der JSON-Datei; leeren entfernt sie wieder („(ohne Beschreibung)“); Name und Beschreibung gleichzeitig ändern klappt | S17 | ✅ |
| 88 | Offenes Makro mit ungespeicherten Schritt-Änderungen: Beschreibung ändern → `*` bleibt, Datei enthält die alten Schritte; danach „Speichern“ ohne Konflikt-Rückfrage | S17 | ✅ |
| 89 | Neue Aufnahme speichern mit Beschreibung → erscheint im Editor-Kopf; Beschreibung mit `<b>` wird wörtlich angezeigt, nicht fett | S17 | ✅ |
| 90 | Makro bzw. Kategorie im Baum markieren, **Entf** drücken → dieselbe Rückfrage wie über „Löschen…“ im Kontextmenü; während Aufnahme oder Wiedergabe passiert nichts | Merge | ✅ |
| 91 | Nach der Zusammenführung: Hauptfenster schmal ziehen → Werkzeugleiste bricht um, Tooltips an Geschwindigkeit/Wiederholungen/endlos/Dry-Run/Screenshots bleiben; Aufnahme speichern fragt weiterhin Name, Kategorie und Beschreibung ab, und der Stopp-Klick landet nicht in der Aufnahme | Merge | ✅ |
| 92 | `sudo apt install ./target/installer/repeato_0.3.0_amd64.deb` installiert ohne Fehler; Repeato steht im Anwendungsmenü mit Logo, startet, und das Dock zeigt das Repeato-Logo statt eines generischen Icons | S18 | ✅ |
| 93 | Installiertes Repeato startet auch ohne systemweites Java (z. B. aus dem Menü statt aus einer SDKMAN-Shell, oder auf einem Rechner/einer VM ohne Java) | S18 | ✅ |
| 94 | In der **Xorg**-Sitzung: Aufnahme, Wiedergabe und Klick-Screenshots funktionieren aus dem installierten Paket | S18 | ✅ |
| 95 | In der **Wayland**-Sitzung: beim Start erscheint der Hinweis „Xorg-Sitzung benötigt“; „OK“ → erscheint beim nächsten Start wieder; „Nicht mehr anzeigen“ → erscheint nicht mehr. In der Xorg-Sitzung erscheint er nie | S18 | ✅ |
| 96 | Linux: Autostart im installierten Repeato aktivieren → `~/.config/autostart/repeato.desktop` enthält `Exec="/opt/repeato/bin/Repeato"`; ab- und wieder anmelden → Repeato startet. **Windows:** mit einem neu gebauten Installer dasselbe, `Repeato.bat` startet `Repeato.exe` | S18 | ✅ |
| 97 | `sudo apt remove repeato` entfernt Programm und Menüeintrag; `~/.repeato/` mit den Makros bleibt erhalten | S18 | ✅ |
| 98 | Schlanke Runtime: Zeitplan-Dialoge (Wiederholung „wöchentlich“, Zeitplan-Übersicht) zeigen deutsche Wochentage („Mo.“, „Di.“, nicht „Mon“). **Windows:** Installer mit dem README-Befehl (Modulliste) neu bauen, er startet, und Aufnahme, Wiedergabe sowie Zeitplan funktionieren wie bisher | S18 | ✅ |
| 99 | Makro öffnen, einen Schritt ändern (Sternchen im Titel), dann per Kontextmenü umbenennen → **keine** „Verwerfen?“-Rückfrage, Titel zeigt den neuen Namen mit Sternchen, die Änderung ist noch da; „Speichern“ ohne Konflikt-Rückfrage, die Datei unter dem neuen Namen enthält die Änderung, Screenshots in der Schrittliste sind weiter sichtbar. Dasselbe mit „Verschieben“. Gegenprobe: ein **anderes** Makro umbenennen, während das geöffnete geändert ist → Rückfrage wie bisher | S19 | ✅ |
| 100 | Einstellungen → Wiedergabe: Schalter „Bedienelemente erkennen“ zeigt den aktuellen Systemzustand; Einschalten zeigt den Neustart-Hinweis; danach liefert `busctl --user get-property org.a11y.Bus /org/a11y/bus org.a11y.Status IsEnabled` → `b true`, und der Schalter steht beim nächsten Öffnen auf „an“. Unter Windows fehlt der Schalter | S21 | ✅ |
| 101 | Firefox neu starten, Testseite öffnen, Makro „S21 Element-Klick“ abspielen (Fenster darf verschoben oder verdeckt sein): Zähler steht auf 2, darunter „Link ausgelöst“; die Maus bewegt sich nicht; keine Warnung in der Statuszeile. **Auch in der Wayland-Sitzung** | S21 | ✅ |
| 102 | Makro „S21 Rückfall“ in der Xorg-Sitzung: nach ≈ 1 s Klick auf (100, 100); Statuszeile zeigt die Warnung „Element push button „Gibt es nicht“ (Firefox): nicht gefunden — Klick auf die gespeicherten Koordinaten“ | S21 | ✅ |
| 103 | Schrittliste zeigt bei `CLICK_ELEMENT` Ziel und Koordinaten; Schritt-Editor zeigt den Selektor eingerückt, „In normalen Klick umwandeln“ macht daraus `CLICK` (Sternchen im Titel), „Speichern“ schreibt `"type" : "CLICK"` ohne `element` | S21 | ✅ |
| 104 | Dry-Run mit „S21 Element-Klick“: Zähler bleibt unverändert, Wiedergabe endet ohne Fehler. Installiertes `.deb` (neu gebaut): Punkt 101 läuft auch dort | S21 | ✅ |
| 105 | Repeato beenden, `chmod 755 ~/.repeato`, Repeato starten → `stat -c %a ~/.repeato` zeigt `700`; Makros und Einstellungen sind unverändert da | S23 | ✅ |
| 106 | In `~/.repeato/schedule.json` von Hand einen Wochenplan ohne Wochentage und einen Eintrag ohne `time` neben einen gültigen Eintrag in etwa 2 Minuten setzen, Repeato starten → Statuszeile meldet „Zeitplan-Eintrag fehlerhaft“, und das Vorwarnfenster des gültigen Eintrags erscheint trotzdem | S23 | ✅ |
| 107 | Makrodateien mit Inhalt `{}` und ganz ohne Inhalt in `~/.repeato/macros/` legen, Repeato starten → Hauptfenster öffnet sich; die erste lädt mit 0 Schritten, die leere meldet beim Anklicken „Die Datei enthält kein Makro“ | S24 | ✅ |
| 108 | Zeitplan-Eintrag ohne `time` in `schedule.json` → Zeitplan-Übersicht und Zeitplan-Dialog des Makros öffnen sich und zeigen „unvollständig“; Eintrag bearbeiten (Vorgabe 09:00) und speichern → nächster Lauf wird angezeigt | S24 | ✅ |
| 109 | Ein gutes Makro anklicken, dann eine leere Makrodatei → Schrittliste leer, Wiedergabe-Knopf grau, Wiedergabe-Hotkey startet nichts; gutes Makro wieder anklicken → Schritte da, Wiedergabe funktioniert | S25 | ✅ |
| 110 | Wiedergabe von Makro A starten und im Countdown Makro B anklicken → es läuft A, wie auf der Countdown-Karte angekündigt | S25 | ✅ |
| 111 | Button und Link auf einer Webseite in Firefox aufnehmen → Schrittliste zeigt Element-Klicks; Fenster verschieben, abspielen → beide werden ausgelöst, keine Warnung | S22 | ✅ |
| 112 | Textfeld anklicken und tippen, Doppelklick, Rechtsklick, Ziehen, Strg+Klick → gewöhnliche Schritte wie bisher, Wiedergabe wie bisher | S22 | ✅ |
| 113 | In Firefox klicken, dann in ein Fenster, das Firefox verdeckt → der zweite Klick enthält kein Firefox-Element | S22 | ✅ |
| 114 | Klicks in Nautilus → gewöhnliche Klicks. „Bedienelemente erkennen“ ausschalten → auch in Firefox nur gewöhnliche Klicks | S22 | ✅ |
| 115 | Zügige Klickfolge aufnehmen → Pausen in der Schrittliste stimmen, „Stoppen“ reagiert spätestens nach etwa 1 s | S22 | ✅ |
| 116 | Aufnahme über die eigene Leiste stoppen → der Stopp-Klick ist nicht enthalten | S22 | ✅ |
| 117 | Makro „S21 Element-Klick“ erneut abspielen (geänderte Aktionswahl) → Verhalten wie in Punkt 101 | S22 | ✅ |
| 118 | Zeitplan-Eintrag in etwa 2 Minuten anlegen und vorher eine lange Wiedergabe starten → kein Vorwarnfenster, Statuszeile meldet „Geplanter Lauf übersprungen“, die Wiedergabe läuft normal zu Ende | S26 | ✅ |
| 119 | Dasselbe während einer Aufnahme → die Aufnahme enthält nichts Fremdes und lässt sich speichern | S26 | ✅ |
| 120 | Bei offenem Vorwarnfenster Wiedergabe- und Aufnahme-Hotkey drücken → nur der geplante Lauf startet. Beim nächsten Mal im Vorwarnfenster „Abbrechen“ → beides geht wieder | S26 | ✅ |
| 121 | Wiedergabe starten und im Countdown den Aufnahme-Hotkey drücken → es startet nur die Wiedergabe | S26 | ✅ |
| 122 | Geplanten Lauf abwarten: Im Vorwarnfenster und während der Wiedergabe sind „Aufnahme“ und „Wiedergabe“ ausgegraut, auch wenn man dabei ein anderes Makro anklickt; danach sind beide wieder aktiv | S26 | ✅ |
| 123 | Aufnahme starten, nach dem Countdown ca. 3 s warten, dann klicken, ca. 3 s warten, per Hotkey stoppen → erster Schritt hat `delay` ≈ 3000, am Ende steht ein `WAIT` ≈ 3000; beim Abspielen sind beide Pausen spürbar | S27 | ✅ |
| 124 | Aufnahme: Maus ein Stück bewegen, ca. 1 s stillhalten, dann zum Stopp-Knopf der Aufnahme-Leiste fahren und klicken → die erste Bewegung bleibt als `MOVE` im Makro, die Fahrt zum Knopf und der Klick fehlen, das `WAIT` am Ende reicht bis zum Beginn der Fahrt | S27 | ✅ |
| 125 | Wie 124, aber kurz auf dem Stopp-Knopf verharren, bevor geklickt wird → Ergebnis wie 124 | S27 | ✅ |
| 126 | Aufnahme: „Verwerfen“ → „Weiter aufnehmen“, danach eine Taste drücken und per Hotkey stoppen → das Makro endet mit der Taste und einem `WAIT`, nicht mit einem Klick | S27 | ✅ |
| 127 | Rechtsklick aufnehmen → im JSON steht `"button": "RIGHT"`; Mittelklick aufnehmen → `"MIDDLE"` | S28 | ✅ |
| 128 | Aufgenommenen Rechtsklick abspielen → das Kontextmenü öffnet sich | S28 | ✅ |
| 129 | Test-Tag `v0.4.0` auf dem Slice-Branch pushen → auf GitHub erscheint ein Release-Entwurf mit `repeato_0.4.0_amd64.deb` | S32 | ✅ |
| 130 | Dieses `.deb` auf Ubuntu 24.04 und 26.04 installieren, in der Xorg-Sitzung ein Makro aufnehmen und abspielen → alles wie bisher | S32 | ✅ 26.04 (Rechner B) getestet 2026-12-30; 24.04 (Rechner A) nicht getestet, vom Nutzer ohne Test abgenommen |
| 131 | Falschen Tag `v9.9.9` pushen → der Workflow bricht ab, es entsteht kein Entwurf | S32 | ✅ |

Hinweis zu #9/#10: Die dortige Abnahme fand vermutlich bei 100 % Skalierung statt — der
DPI-Bug (#23) trat erst bei 150 % zutage. Kein Widerspruch, aber #23/#24 sind die genauere
Nachprüfung.

---

## Offene Entscheidungen

Aus `docs/plan.md` §20. Erledigte hierher nachtragen, nicht in `plan.md` verstecken.

| # | Frage | Fällig bis | Status |
|---|---|---|---|
| 1 | Paketname im Code (Vorschlag `org.repeato`) | S0 | ✅ `org.repeato` bestätigt |
| 2 | Lizenz | vor Veröffentlichung | ✅ MIT, `LICENSE`-Datei angelegt (2026-09-08) |
| 3 | Abbruch bei Nutzer-Mausbewegung während der Wiedergabe? | nach Praxiserfahrung | ✅ Nein — Makro läuft weiter, Abbruch nur per Not-Aus/Stopp (entschieden 2026-12-14) |
| 4 | Versionen der Abhängigkeiten prüfen (v. a. JNativeHook) | S0 | ✅ siehe S0-Notiz — JNativeHook weiterhin 2.2.2, keine neueren Releases |

---

## Abweichungen von der Spezifikation

Wenn die Umsetzung von `docs/plan.md` abweicht: hier mit Datum, Grund und
Nachtrag-Status eintragen. Leer heißt: keine Abweichung.

| Datum | Abweichung | Grund | In `plan.md` nachgezogen |
|---|---|---|---|
| 2026-09-06 | `ScreenInfo`/`recordedScreens`/`currentScreens` beschreiben jetzt physische statt logische Pixel; `RobotInputSink` rechnet vor `Robot.mouseMove` in Javas logischen Raum um (`backend.robot.DisplayScaling`) | DPI-Bug: `JNativeHook` meldet physische, `Robot`/`GraphicsDevice` logische Pixel — bei Skalierung ≠ 100 % driftete jeder Klick | ✅ §6 |
| 2026-09-12 | Windows-Installer wird per direktem `jpackage`-CLI-Aufruf gebaut statt über ein `dist-windows`-Maven-Profil mit `jpackage-maven-plugin` | Für einen einzelnen manuell angestoßenen Build bringt das Plugin keinen Gewinn gegenüber dem direkten Aufruf; Architektur-Invariante bleibt gewahrt, da `mvn test`/`mvn package` weiterhin ohne WiX durchlaufen | ✅ §24 |
| 2026-09-12 | `--type exe` ist entgegen der ursprünglichen Annahme in §24 **nicht** Inno-Setup-basiert, sondern nutzt ebenfalls WiX (Burn-Bootstrapper um die MSI) | Erst beim Bauen festgestellt (WiX v3.14 war für `--type exe` erforderlich, `candle.exe`/`light.exe`) | ✅ §24 |

---

## Known Issues

Bekannte Fehler und Abweichungen von den Konventionen in `docs/VISION.md`, bewusst noch nicht
korrigiert. Bestandsaufnahme vom 2026-12-21; Zeilennummern beziehen sich auf Commit `dc0fcbf`,
Pfade auf `src/main/java/org/repeato/`.

**Fehler**

- [x] **KI-1 · Dateirechte greifen bei Neuinstallation nicht** — behoben in S23 (2026-12-21)
- [x] **KI-2 · Laufzeitfehler beendet den Zeitplaner still** — behoben in S23 (2026-12-21)

- [x] **KI-11 · Zeitplan-Dialoge vertragen keinen Eintrag ohne `time`** — behoben in S24 (2026-12-21)
- [x] **KI-12 · Makrodatei ohne `actions` verhindert den Start** — behoben in S24 (ebenso leere
  Makrodateien und eine leere `schedule.json`) (2026-12-21)
- [ ] **KI-13 · Zeitplan-Einträge ohne `macroPath` oder `id`** (aus dem Code abgeleitet, nur nach
  Bearbeitung von Hand möglich): `ScheduleStore.retarget`, `ScheduleDialog` und die Tabellenmodelle
  rechnen nicht mit `null`.
- [x] **KI-14 · „Wiedergabe“ spielt nach einem Ladefehler das vorherige Makro** — behoben in S25
  (ebenso Makrowechsel und zweiter Start im Countdown) (2026-12-21)
- [x] **KI-15 · Geplanter Lauf startet auch während einer laufenden Wiedergabe oder Aufnahme** —
  behoben in S26 (2026-12-21)

- [ ] **KI-16 · Kein Element-Klick aus der Aufnahme bei Skalierung ≠ 100 %** (S22): Umrechnung
  zwischen AT-SPI- und Hook-Koordinaten ungeklärt, Klicks bleiben gewöhnliche `CLICK`-Schritte.
- [ ] **KI-17 · „Neu laden“ in Firefox wird als gewöhnlicher Klick aufgenommen** (S22): gefunden, aber
  bei der Gegenprobe verworfen; vermutlich, weil der Knopf beim Laden zu „Abbrechen“ wird.
- [ ] **KI-18 · Geplanter Lauf startet auch bei offenem Dialog** (aus dem Code abgeleitet, nicht
  nachgestellt): Bei „Aufnahme speichern“ oder den Einstellungen könnte das Makro in den Dialog tippen.
- [x] **KI-19 · Aufnahme verliert Pausen am Anfang und Ende** (vom Nutzer gemeldet 2026-12-21, im
  Code bestätigt): `Compactor.assignDelaysAndCollect` kennt nur Zeiten zwischen Schritten. Die Zeit
  vor dem ersten und nach dem letzten Ereignis fehlt; beim Stoppen per Klick streicht
  `Recorder.removeTrailingClick` auch die gesamte Mausbewegung seit der letzten anderen Eingabe. — behoben in S27 (`docs/plan.md` §41)
- [x] **KI-20 · Rechtsklick wird als Mittelklick aufgenommen** (bei der S27-Abnahme gefunden
  2026-12-22): `JNativeHookMouseMapping` ordnet `NativeMouseEvent.BUTTON2` der mittleren und
  `BUTTON3` der rechten Taste zu. Nach JNativeHook-Konvention ist `BUTTON2` rechts. Beleg: im
  Testmakro mit Rechtsklick steht `"button": "MIDDLE"`, in keinem Makro kommt `RIGHT` vor. Bereits
  aufgenommene Makros enthalten Mittelklicks statt Rechtsklicks. — behoben in S28 (`docs/plan.md` §42); gespeicherte Makros werden bewusst nicht umgeschrieben
- [ ] **KI-21 · Zielkategorie beim Verschieben wird frei eingetippt** (bei der S30-Abnahme gefunden,
  2026-12-25): „Verschieben…“ fragt per Textfeld. Unter Linux legt `abnahme` einen neuen Ordner neben
  `Abnahme` an, statt den vorhandenen zu treffen; Tippfehler erzeugen ebenso neue Kategorien. Ideen:
  Auswahlliste der vorhandenen Kategorien (editierbar, damit neue weiter möglich sind) oder Treffer
  ohne Rücksicht auf Groß-/Kleinschreibung auf den vorhandenen Ordner abbilden. Entscheidung im eigenen Plan.
- [ ] **KI-22 · Statusmeldungen über Fehler werden sofort überschrieben** (beim S30-Refactoring aus dem
  Code abgeleitet, 2026-12-25, nicht nachgestellt): Die Meldung steht dann nur noch im Log. Betrifft
  „Globale Hotkeys/Aufnahme nicht verfügbar“ (durch `reportStartupNotices`, wenn es zusätzlich einen
  Startfehler gibt), „Theme konnte nicht gesetzt werden“ (durch „Einstellungen gespeichert“) und
  „Makrobaum konnte nicht gelesen werden“ (durch die Erfolgsmeldung nach Umbenennen, Verschieben
  oder Löschen).
- *Kein Fehler, Hinweis zur Testumgebung:* In der VirtualBox-VM mit Mausintegration steht der
  sichtbare Mauszeiger beim Abspielen von `MOVE` still, Hover-Effekte entstehen trotzdem. Sichtbar ist
  dort der Zeiger des Host-Rechners. Zur Prüfung die Mausintegration abschalten (Host-Taste + I) oder
  auf echter Hardware testen.

**Abweichungen: Fehler & Logging**

- [x] **KI-3 · UI-Fehler ohne Log-Eintrag:** `ui/MainFrame.java:729`, `:839`, `:887`, `:915`,
  `:931`, `:972`, `:996`, ~~`:1050`~~ (S25), `:1140`, `:1420`, `:1474`, `:1514`, `:1656`, `:1660`;
  `ui/SettingsDialog.java:373` — behoben in S30 (`docs/plan.md` §44)
- [x] **KI-4 · Nicht gespeicherte/ausgeführte Änderung ohne Dialog:** nur Statuszeile in
  `ui/MainFrame.java:746`, `:887`, `:915`, `:931`, `:1420`, `:1656`, `:1660`; gar keine Meldung
  beim Speichern der Einstellungen (`ui/MainFrame.java:1769`, `Main.java:176`) — behoben in S30 (`docs/plan.md` §44)
- [x] **KI-5 · Weitere Fehler nur im Log, ohne Meldung:** `Main.java:75`, `:93`, `:210`,
  `ui/ScheduleOverviewDialog.java:251`, `ui/MainFrame.java:1373`, `:1709` — behoben in S30 (`docs/plan.md` §44)
- [x] **KI-6 · Stacktrace fehlt im Player:** `player/Player.java:139` und `:180-182` behalten nur
  `getMessage()` (kann `null` sein) — behoben in S29 (`docs/plan.md` §43)
- [x] **KI-7 · Ursache geht verloren:** `MacroLinkException` nimmt keine `cause` an
  (`player/MacroLinkException.java`, geworfen in `player/MacroLinker.java:80-84`) — behoben in S29 (`docs/plan.md` §43)
- [x] **KI-8 · Verschluckte Fehler ohne Begründung:** `backend/robot/RobotInputSink.java:94`,
  `autostart/AutostartInstallers.java:45`, `player/Player.java:152` — behoben in S29 (`docs/plan.md` §43)
- [x] **KI-9 · Kein globaler `UncaughtExceptionHandler`** — behoben in S29 (`docs/plan.md` §43)

**Abweichungen: Secrets**

- [ ] **KI-10 · `.env` fehlt in `.gitignore`.** Derzeit ohne Folgen, da es keine `.env` gibt.

---

## Future — nicht im MVP, nicht in Arbeit

Keine Aufgaben, nur die Richtung. Vollständig mit Begründung in `docs/plan.md` §21.

**Roadmap „Bedienelemente erkennen“** (`docs/plan.md` §21): AT-SPI-Spike (S20) → `CLICK_ELEMENT`
mit Koordinaten-Rückfall → Element-Picker/Selektor-Editor → Bilderkennung → Wayland → Variablen,
`IF`/`LOOP`, Lauf-Historie

**Nahe dran:** ~~native Pakete für Linux~~ (als `.deb` in S18) · CLI-Modus · Tags · Lauf-Historie in der UI · Zwischenablage als
eigener Aktionstyp · Hotkeys pro Makro · Undo/Redo im Editor

**Mittelfristig:** Makro-Verkettung (`RUN_MACRO` in Arbeit, S12) · `WINDOW_RELATIVE`-Koordinaten ·
weitere Trigger (Datei-Watcher) · natives Linux-Backend über `/dev/input` + `/dev/uinput`
(erschließt Wayland)

**Langfristig:** OCR und Bilderkennung · `WAIT_FOR_IMAGE` / `WAIT_FOR_TEXT` ·
Bedingungslogik (`IF`, `LOOP`) · Variablen und Datenquellen
