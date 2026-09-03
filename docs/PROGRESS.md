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
| **Aktiver Slice** | S3 · Aufnahme end-to-end |
| **Zuletzt abgeschlossen** | S1 · Datenmodell, JSON, Koordinaten (S2 wartet ebenfalls nur noch auf manuelle Abnahme) |
| **Nächster Schritt** | Manuelle Abnahme von S2 (`Robot`-Backend) und S3 (`JNativeHook`-Backend, Recorder end-to-end) auf Windows/Xorg, danach S4 |
| **Blockiert durch** | Manuelle Abnahme (diese Maschine kann `Robot`/JNativeHook nicht verifizieren, `CLAUDE.md`) |

**Gesamt:** 2 von 10 Slices abgeschlossen, S2 und S3 bis auf manuelle Abnahme fertig.

---

## Slices

Vertikal geschnitten gemäß Workflow. Die Reihenfolge folgt `docs/plan.md`
Abschnitt 22, ist aber zu Slices gebündelt: S0/S1 sind gemeinsames Fundament
und nicht sinnvoll vertikal teilbar, ab S2 ist jeder Slice für sich benutzbar.

| # | Slice | Status | Ergebnis, an dem man ihn misst |
|---|---|---|---|
| S0 | Toolchain & Projektgerüst | ✅ | `mvn test` läuft grün durch |
| S1 | Datenmodell, JSON, Koordinaten | ✅ | Makrodatei lässt sich schreiben und fehlerfrei zurücklesen |
| S2 | Wiedergabe end-to-end | 🟡 | Handgeschriebenes JSON steuert die echte Maus |
| S3 | Aufnahme end-to-end | 🟡 | Aufnehmen → speichern → abspielen ergibt dasselbe Ergebnis |
| S4 | Ablage & Oberfläche | ⬜ | Makros im Baum verwalten und per Knopf starten |
| S5 | Steuerung & Not-Aus | ⬜ | `Pause` stoppt jederzeit, ohne hängende Tasten |
| S6 | Schritt-Editor | ⬜ | Aufnahme in der UI nachbearbeiten und speichern |
| S7 | Klick-Screenshots | ⬜ | Schrittliste zeigt, worauf geklickt wurde |
| S8 | Zeitplan & Autostart | ⬜ | Makro startet zur geplanten Zeit mit Vorwarnung |
| S9 | Einstellungen, Logging, Abnahme | ⬜ | Manuelle Abnahmeliste vollständig durch |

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

## S2 · Wiedergabe end-to-end 🟡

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

⚠️ **Erste manuelle Abnahme durch den Nutzer aussteht** — ab hier ist auf dieser Maschine
nichts mehr verifizierbar. Bekannte Lücke dabei: `Robot` kennt kein horizontales Mausrad;
`RobotInputSink.scroll(..., horizontal=true)` wirft bewusst `UnsupportedOperationException`
statt etwas Falsches zu simulieren.

## S3 · Aufnahme end-to-end 🟡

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

⚠️ **Manuelle Abnahme durch den Nutzer aussteht** (`JNativeHookInputSource` selbst, Recorder
end-to-end) — auf dieser Maschine nicht verifizierbar, siehe Abschnitt „Manuelle Abnahme"
unten.

## S4 · Ablage & Oberfläche ⬜

- [ ] `Store`: Laden/Speichern gegen `~/.repeato/macros/`
- [ ] `~/.repeato/` beim ersten Anlegen mit restriktiven Dateirechten (`chmod 700`/ACL) — Sicherheitsergänzung nach S3, `docs/plan.md` §12
- [ ] Ordnerstruktur als Kategorien, kein Index (`docs/plan.md` §12)
- [ ] Umbenennen und Verschieben
- [ ] Erkennung externer Änderungen über Änderungszeitpunkt beim Speichern
- [ ] Swing + FlatLaf, hell/dunkel
- [ ] Ordnerbaum links, Schrittliste rechts, Werkzeugleiste, Statuszeile
- [ ] Tray-Icon mit Zustandsfarbe, Fenster schließen ≠ App beenden

## S5 · Steuerung & Not-Aus ⬜

- [ ] Globale Hotkeys `Strg+Alt+R` / `Strg+Alt+P` / `Pause`, konfigurierbar
- [ ] **Echo-Unterdrückung** zwischen Player und Hook
- [ ] **Selbstfilterung** der eigenen Steuertasten inkl. `KEY_UP`
- [ ] Aufnahme und Wiedergabe gegenseitig gesperrt
- [ ] Not-Aus: `volatile` Flag + `interrupt()` aus laufendem `sleep`
- [ ] Geschwindigkeitsfaktor inkl. Untergrenze 5 ms
- [ ] Wiederholungen fest/endlos, Pause dazwischen (Standard 500 ms)
- [ ] Pausieren und Fortsetzen
- [ ] Delay-Kappung
- [ ] Countdown 3-2-1 vor Aufnahme und manueller Wiedergabe

## S6 · Schritt-Editor ⬜

- [ ] Schrittliste mit allen Feldern
- [ ] Schritt löschen
- [ ] Wartezeit, Text und Koordinaten bearbeiten
- [ ] Verschieben per Hoch/Runter
- [ ] Explizites Speichern, Sternchen bei ungespeicherten Änderungen
- [ ] Warnung bei extern geänderter Datei

Nicht enthalten (bewusst, `docs/plan.md` §19): Drag-and-drop, Mehrfachauswahl,
Undo/Redo, Suchen/Ersetzen.

## S7 · Klick-Screenshots ⬜

- [ ] Ausschnitt (120×80) **vor** dem Klick aufnehmen
- [ ] Ablage im Nebenordner `<makro>.thumbs/`, Referenz über `thumb`
- [ ] Vorschau in der Schrittliste
- [ ] Makro läuft weiter, wenn der Ordner fehlt
- [ ] In den Einstellungen abschaltbar

## S8 · Zeitplan & Autostart ⬜

- [ ] `~/.repeato/schedule.json`, getrennt von den Makrodateien
- [ ] Einmalig / täglich / wöchentlich (keine Cron-Syntax)
- [ ] Berechnung des nächsten Ausführungszeitpunkts, gegen einspeisbare Uhr getestet
- [ ] Verpasste Läufe protokollieren und **überspringen**, nicht nachholen
- [ ] Verwaiste Einträge beim Start sichtbar markieren
- [ ] **Vorwarnfenster** 10 s, immer im Vordergrund, abbrechbar auch per `Pause`
- [ ] Autostart Windows (Autostart-Ordner) und Linux (`~/.config/autostart/`)
- [ ] Option „minimiert im Tray starten", beide Häkchen standardmäßig aus

## S9 · Einstellungen, Logging, Abnahme ⬜

- [ ] `~/.repeato/settings.json` mit allen Feldern aus `docs/plan.md` §15
- [ ] Rollierendes Log unter `~/.repeato/logs/`
- [ ] Einmaliger Klartext-Hinweis zu Passwörtern (`docs/plan.md` §17)
- [ ] Ausführbares JAR baut sauber
- [ ] Manuelle Abnahmeliste vollständig durch

---

## Manuelle Abnahme

Vom **Nutzer** auf Windows oder in einer Linux-Xorg-Sitzung durchzuführen.
Auf der Entwicklungsmaschine (Wayland) nicht prüfbar. Quelle: `docs/plan.md` §18.

| # | Prüfung | Slice | Status |
|---|---|---|---|
| 1 | Links-, Rechts-, Mittelklick werden aufgezeichnet | S3 | ⬜ |
| 2 | Doppelklick wird als `CLICK count:2` erkannt | S3 | ⬜ |
| 3 | Scrollen vertikal | S3 | ⬜ |
| 4 | Drag-and-drop, Pfad bleibt erhalten | S3 | ⬜ |
| 5 | `Strg+C` landet als `HOTKEY`, nicht als vier Einzelereignisse | S3 | ⬜ |
| 6 | Umlaute und Sonderzeichen (`ä ß @ €`) werden korrekt wiedergegeben | S2 | ⬜ |
| 7 | Gedrückt gehaltene Taste (`KEY_DOWN`/`KEY_UP`) | S3 | ⬜ |
| 8 | Stopp-Hotkey landet **nicht** in der Aufnahme | S5 | ⬜ |
| 9 | Wiedergabe auf dem zweiten Monitor trifft | S2 | ⬜ |
| 10 | Wiedergabe nach Auflösungswechsel trifft (`SCREEN_RELATIVE`) | S2 | ⬜ |
| 11 | Not-Aus mitten im Drag → keine hängende Maustaste | S5 | ⬜ |
| 12 | Not-Aus bei gedrücktem `Strg` → keine hängende Modifier-Taste | S5 | ⬜ |
| 13 | Not-Aus während langer `WAIT`-Aktion greift sofort | S5 | ⬜ |
| 14 | Endloswiedergabe lässt sich mit `Pause` beenden | S5 | ⬜ |
| 15 | Geschwindigkeit 0,25× und 5× verhalten sich plausibel | S5 | ⬜ |
| 16 | Klick-Screenshots zeigen den Zustand **vor** dem Klick | S7 | ⬜ |
| 17 | Geplanter Start zeigt Vorwarnfenster und lässt sich abbrechen | S8 | ⬜ |
| 18 | Makro läuft nach Löschen des `.thumbs`-Ordners weiter | S7 | ⬜ |
| 19 | Autostart-Häkchen legt den Eintrag an und entfernt ihn wieder | S8 | ⬜ |

---

## Offene Entscheidungen

Aus `docs/plan.md` §20. Erledigte hierher nachtragen, nicht in `plan.md` verstecken.

| # | Frage | Fällig bis | Status |
|---|---|---|---|
| 1 | Paketname im Code (Vorschlag `org.repeato`) | S0 | ✅ `org.repeato` bestätigt |
| 2 | Lizenz | vor Veröffentlichung | ⬜ |
| 3 | Abbruch bei Nutzer-Mausbewegung während der Wiedergabe? | nach Praxiserfahrung | ⏸️ |
| 4 | Versionen der Abhängigkeiten prüfen (v. a. JNativeHook) | S0 | ✅ siehe S0-Notiz — JNativeHook weiterhin 2.2.2, keine neueren Releases |

---

## Abweichungen von der Spezifikation

Wenn die Umsetzung von `docs/plan.md` abweicht: hier mit Datum, Grund und
Nachtrag-Status eintragen. Leer heißt: keine Abweichung.

| Datum | Abweichung | Grund | In `plan.md` nachgezogen |
|---|---|---|---|
| — | — | — | — |

---

## Future — nicht im MVP, nicht in Arbeit

Keine Aufgaben, nur die Richtung. Vollständig mit Begründung in `docs/plan.md` §21.

**Nahe dran:** native Pakete via `jpackage` · CLI-Modus · Tags · Lauf-Historie in der UI ·
Zwischenablage als eigener Aktionstyp · Hotkeys pro Makro · Undo/Redo im Editor

**Mittelfristig:** Makro-Verkettung (`RUN_MACRO`) · `WINDOW_RELATIVE`-Koordinaten ·
weitere Trigger (Datei-Watcher) · natives Linux-Backend über `/dev/input` + `/dev/uinput`
(erschließt Wayland)

**Langfristig:** OCR und Bilderkennung · `WAIT_FOR_IMAGE` / `WAIT_FOR_TEXT` ·
Bedingungslogik (`IF`, `LOOP`) · Variablen und Datenquellen
