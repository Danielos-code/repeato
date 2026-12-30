# Repeato — Konzept & Funktionsumfang

> Ergebnis einer Konzeptionssitzung vom 28.08.2026. Dieses Dokument ist die Übergabe an
> den umsetzenden Agenten. Es beschreibt **was** gebaut wird und **warum** so — nicht die
> konkrete Klassenaufteilung. Alle mit „bewusst nicht" markierten Punkte sind entschieden,
> nicht vergessen.

---

## 1. Zweck

Eine schlanke Java-Desktop-Anwendung für **Linux**, die auch unter Windows läuft. Sie
zeichnet Maus- und Tastaturaktionen auf, speichert sie in einer von Hand editierbaren Datei
und spielt sie wieder ab — wobei die Wiedergabe die echte Maus und Tastatur des Systems
steuert.

**Primärer Anwendungsfall:** banale repetitive Aufgaben automatisieren.

**Anlass:** Unter Linux fehlt ein praktisches Automatisierungswerkzeug für den Desktop. Was
es gibt, deckt nur Teile ab: `xdotool` und `ydotool` senden Eingaben, AutoKey erwartet
Python-Skripte, SikuliX erkennt Bilder, dogtail bedient Programme über die
Barrierefreiheits-Schnittstelle — aber keines nimmt auf, lässt die Aufnahme bequem
nachbearbeiten und erkennt Bedienelemente.

**Langfristige Richtung** (ausdrücklich nicht Gegenstand des MVP): Ausbau Richtung
Desktop-Automatisierungsplattform mit OCR/Bilderkennung, Bedingungslogik und Triggern,
konzeptionell in Richtung Power Automate Desktop. Das MVP muss diese Richtung **nicht
umsetzen**, aber sich **nicht dagegen verbauen** — daraus leiten sich die Architektur-
regeln in Abschnitt 4 und das erweiterbare Dateiformat in Abschnitt 5 ab.

---

## 2. Zielplattform & Umgebung

**Entscheidung: Linux primär, Windows ebenfalls unterstützt.**

| | |
|---|---|
| Linux (X11/Xorg) | Hauptplattform. Voll unterstützt, als `.deb` installierbar (§34). |
| Linux (Wayland) | **Noch nicht unterstützt**, siehe unten; Repeato warnt beim Start (§34). Wayland-Unterstützung ist Ziel der Roadmap (§21, §35). |
| Windows | Voll unterstützt, als Installer paketiert (§24). |
| macOS | Nicht im Umfang. |

### Befunde auf der Entwicklungsmaschine

Erhoben am 28.08.2026 auf `/home/admini/Projekte/transcriptor`:

- **Ubuntu 24.04.4 LTS, GNOME auf Wayland** (`XDG_SESSION_TYPE=wayland`).
- **Kein JDK, kein Maven, kein Gradle installiert.** Die Toolchain-Einrichtung ist Teil
  der Umsetzung (Temurin JDK 21 + Maven).
- `/usr/share/xsessions/ubuntu-xorg.desktop` ist vorhanden → der Nutzer kann sich am
  Anmeldebildschirm in einer **Xorg-Sitzung** anmelden. Das ist der vorgesehene Weg,
  die Anwendung unter Linux zu betreiben und zu testen.
- `/dev/uinput` gehört `root`, der Nutzer ist **nicht** in der Gruppe `input`.
- Der Nutzer ist in der Gruppe `vboxsf`, nutzt also VirtualBox (relevant für die
  Hotkey-Wahl, siehe Abschnitt 9).

### Warum Wayland nicht funktioniert

Unter Wayland sind globale Eingabe-Hooks systemseitig abgeriegelt. Konkret:

- **Aufnahme:** JNativeHook nutzt X11-Mechanismen und sieht unter XWayland bestenfalls
  Ereignisse, die an XWayland-Clients gehen — keine systemweite Aufzeichnung.
- **Wiedergabe:** `java.awt.Robot` stellt Ereignisse nur an XWayland-Clients zu; native
  Wayland-Anwendungen erhalten sie nicht.
- **Screenshots:** `Robot.createScreenCapture` liefert unter Wayland häufig schwarze Bilder.

### Konsequenz für die Entwicklung

> **Wichtig für den umsetzenden Agenten:** Auf der Entwicklungsmaschine ist Wayland die
> Standardsitzung; für manuelle Tests meldet sich der Nutzer in der Xorg-Sitzung an.
> Bauen und Unit-Tests funktionieren in beiden uneingeschränkt, **Hooks, `Robot` und
> Screenshots lassen sich unter Wayland nicht verifizieren**. Alles, was nicht headless testbar
> ist, muss vom Nutzer manuell abgenommen werden (Abschnitt 17). Daraus folgt die
> Grundregel der Architektur: *die nicht automatisiert testbare Schicht so dünn wie
> irgend möglich halten.*

---

## 3. Technischer Stack

| Bereich | Wahl | Begründung |
|---|---|---|
| Java | **21 LTS** (Temurin) | Breit unterstützt, `jpackage` an Bord |
| Build | **Maven** | Vorhersehbarer als Gradle, gute `jpackage`-Anbindung |
| JSON | **Jackson Databind** | Polymorphe Typen über `@JsonTypeInfo` — trägt die Aktions-Registry |
| Globale Hooks | **JNativeHook** (`com.github.kwhat`-Fork) | Der gepflegte Fork, nicht das Original |
| Wiedergabe | **java.awt.Robot** | Im JDK, kein nativer Code nötig (Ausnahme: Monitor-Geometrie bei gemischter DPI-Skalierung, siehe §6 Nachtrag 2026-09-10 — dafür JNA, Windows-only) |
| UI | **Swing + FlatLaf** | Swing ist im JDK und `jpackage`-freundlich; FlatLaf löst die Optik |
| Logging | **SLF4J + Logback** | Rollierender Datei-Appender out of the box |
| Tests | **JUnit 5** | — |

**Nicht gewählt und warum:** JavaFX (separate plattformspezifische Module, verkompliziert
die Paketierung ohne Gegenwert für Baum + Tabelle + Werkzeugleiste). Gradle (mehr
Freiheitsgrade als hier nötig). Eine Datenbank (siehe Abschnitt 12).

Konkrete Versionsnummern der Abhängigkeiten sind bei der Umsetzung gegen die aktuellen
Releases zu prüfen.

---

## 4. Architektur

### Schichten

```
┌─────────────────────────────────────────────────┐
│  UI (Swing)          — Fenster, Baum, Tabelle,  │
│                        Tray, Einstellungen      │
├─────────────────────────────────────────────────┤
│  Kern (kein Swing!)                             │
│    Recorder    RawEvent-Strom einsammeln        │
│    Compactor   RawEvent[] → Action[]  (rein)    │
│    Store       Laden/Speichern von Makros       │
│    Player      Action[] abspielen               │
│    Scheduler   Zeitgesteuerte Wiedergabe        │
├─────────────────────────────────────────────────┤
│  Backends (dünne Adapter, kaum Logik)           │
│    InputSource   ← JNativeHook                  │
│    InputSink     → Robot                        │
│    ScreenCapture → Robot                        │
└─────────────────────────────────────────────────┘
```

### Vier Architekturregeln

1. **Der Kern kennt kein Swing.** Recorder, Compactor, Store, Player und Scheduler werden
   über eine schlichte Java-API gesteuert. Die Oberfläche ist ein Aufrufer unter mehreren
   möglichen. *Grund:* Ein späterer CLI-Modus oder eine Skript-Schnittstelle ist damit ein
   Nachmittag Arbeit statt eines Umbaus. Der CLI-Modus selbst ist bewusst **nicht** im MVP
   (Abschnitt 18) — die Entkopplung, die ihn billig macht, schon.

2. **Eingabe und Ausgabe hinter Schnittstellen.** `InputSource` (Aufnahme) und `InputSink`
   (Wiedergabe) sind Interfaces; JNativeHook und `Robot` sind je eine Implementierung.
   *Grund:* Testbarkeit (Attrappen in Unit-Tests) und die Option, später ein natives
   Linux-Backend über `/dev/input` + `/dev/uinput` zu ergänzen, ohne den Kern anzufassen.

3. **Aktionstypen sind eine offene Registry, kein festes Enum.** Jede Aktion trägt ein
   `type`-Feld, Jackson löst polymorph auf. *Grund:* `WAIT_FOR_IMAGE`, `IF`, `LOOP`,
   `RUN_MACRO` sind dann additiv nachrüstbar, ohne das Format zu brechen.

4. **Die Adapter enthalten keine Logik, nur Übersetzung.** Alles, was eine Entscheidung
   trifft, gehört in den Kern — weil nur der Kern automatisiert testbar ist.

---

## 5. Dateiformat

### Grundsätze

- **Eine Datei pro Makro**, JSON, von Hand lesbar und editierbar. Das ist eine
  Kernanforderung, kein Nice-to-have — mehrere Entscheidungen in diesem Dokument sind
  ihr untergeordnet.
- **Die Datei ist eigenständig.** Alles, was zur Wiedergabe nötig ist, steht darin. Man
  kann sie weitergeben, und sie funktioniert.
- **Der Dateiname ist die Identität.** Kein `name`-Feld im JSON, das vom Dateinamen
  abweichen könnte. Umbenennen in der UI = Datei umbenennen. Anzeigename = Dateiname
  ohne Endung.
- Endung: `.macro.json`
- `formatVersion` in jeder Datei. Beim Laden einer unbekannt hohen Version: verweigern
  mit klarer Meldung, nicht raten.
- **Fehlende Felder werden beim Lesen ergänzt** (§38): keine `actions` = keine Schritte,
  `coordinateMode` = `SCREEN_RELATIVE`. Leere Dateien und leere Schritte werden gemeldet.

### Aufbau

```json
{
  "formatVersion": 1,
  "description": "Legt eine neue Rechnung im ERP an",
  "createdAt": "2026-08-28T10:15:00+02:00",
  "coordinateMode": "SCREEN_RELATIVE",
  "typeTextCompaction": true,
  "recordedScreens": [
    { "index": 0, "primary": true,  "x": 0,    "y": 0, "width": 2560, "height": 1440 },
    { "index": 1, "primary": false, "x": 2560, "y": 0, "width": 1920, "height": 1080 }
  ],
  "actions": [
    { "type": "MOVE", "delay": 0, "duration": 180, "screen": 0,
      "path": [[0.41,0.33],[0.43,0.34],[0.44,0.35]] },

    { "type": "CLICK", "delay": 60, "screen": 0,
      "x": 0.44, "y": 0.35, "button": "LEFT", "count": 1,
      "thumb": "0002.png" },

    { "type": "HOTKEY", "delay": 550, "keys": ["CTRL","C"] },

    { "type": "TYPE_TEXT", "delay": 300, "text": "Rechnung 2026" },

    { "type": "DRAG", "delay": 200, "duration": 400, "screen": 0,
      "button": "LEFT", "from": [0.20,0.50], "to": [0.60,0.50],
      "path": [[0.20,0.50],[0.31,0.50],[0.47,0.50],[0.60,0.50]] },

    { "type": "SCROLL", "delay": 120, "amount": -3 },

    { "type": "KEY_PRESS", "delay": 100, "key": "ENTER" },

    { "type": "WAIT", "delay": 2000 }
  ]
}
```

### Aktionstypen im MVP

| Typ | Felder | Zweck |
|---|---|---|
| `MOVE` | `duration`, `screen`, `path[]` | Mausbewegung ohne gedrückte Taste |
| `CLICK` | `x`, `y`, `screen`, `button`, `count` | Klick; `count: 2` = Doppelklick |
| `DRAG` | `from`, `to`, `path[]`, `duration`, `button` | Ziehen mit gedrückter Taste |
| `SCROLL` | `amount`, optional `horizontal` | Mausrad |
| `MOUSE_DOWN` / `MOUSE_UP` | `x`, `y`, `screen`, `button` | Notausgang, wenn der Compactor nicht falten kann |
| `KEY_PRESS` | `key`, optional `location` | Einzelne physische Taste (inkl. Steuertasten) |
| `KEY_DOWN` / `KEY_UP` | `key`, optional `location` | Gedrückt halten (Spiele, Sonderfälle) |
| `HOTKEY` | `keys[]` | Tastenkombination, z. B. `["CTRL","C"]` |
| `TYPE_TEXT` | `text`, optional `charInterval` | Textblock, layout-unabhängig |
| `WAIT` | nur `delay` | Explizite Pause, meist von Hand eingefügt |
| `RUN_MACRO` | `macro` | Ruft ein anderes Makro als Baustein auf — Nachtrag S12, siehe §27 |

**Bekannte Einschränkung (seit S2):** `java.awt.Robot` kennt kein horizontales Mausrad.
`SCROLL` mit `horizontal: true` lässt sich im MVP nicht wiedergeben — das `Robot`-Backend
wirft dafür bewusst eine Exception, statt eine vertikale Bewegung unterzuschieben.

Jede Aktion hat zusätzlich `delay` (Abschnitt 7) und optional `coordinateMode` als
Überschreibung (Abschnitt 6) sowie `thumb` (Abschnitt 11).

### Warum `TYPE_TEXT` und `KEY_PRESS` getrennt sind

`KEY_PRESS` speichert eine **physische Tastenposition**. Welches Zeichen dabei entsteht,
entscheidet das Layout des abspielenden Systems: Keycode 90 ist auf US-Layout `Y`, auf
DE-Layout `Z`. Ein `@` auf deutschem Layout ist `AltGr+Q` — roh aufgezeichnet und auf
US-Layout abgespielt kommt ein `q` heraus.

`TYPE_TEXT` speichert dagegen den **Text** und überlässt dem Player die Frage, wie das
aktuelle Layout dieses Zeichen erzeugt. Zusätzlich: In der Datei steht `"text": "Rechnung
2026"` statt dreizehn Keycode-Zeilen (Editierbarkeit), ein 40-Zeichen-Text wird in 600 ms
statt in Sekunden getippt (Geschwindigkeit), und es ist der einzige Ort, an dem später
Variablen (`{{rechnungsnummer}}`) andocken könnten.

`KEY_PRESS` bleibt trotzdem nötig, weil manche Anwendungen auf das physische Tastenereignis
reagieren und nicht auf eingefügten Text — Spiele, Terminals, Tastenkombinationen,
gedrückt gehaltene Tasten mit Auto-Repeat.

**Bekannte Einschränkung:** `Robot` hat keine „tippe diesen String"-Methode. Für ASCII
lässt sich der Keycode über `KeyEvent.getExtendedKeyCodeForChar` zur Laufzeit ermitteln,
für Umlaute und Sonderzeichen ist das layoutabhängig unzuverlässig. Vorgesehene Lösung:
`TYPE_TEXT` tippt zeichenweise und fällt bei nicht abbildbaren Zeichen auf Einfügen über
die Zwischenablage zurück (`Strg+V`). Nebenwirkung: die Zwischenablage wird überschrieben.
Sichern und Wiederherstellen versuchen, aber nicht als garantiert dokumentieren.

---

## 6. Koordinatenmodi

Der Modus wird **pro Aufnahme** festgelegt und kann **pro Aktion** überschrieben werden.

### `SCREEN_RELATIVE` — Standard

Gespeichert werden eine Bildschirmkennung (`screen`) plus Bruchwerte zwischen 0 und 1,
bezogen auf die Grenzen **dieses einen** Bildschirms. `x: 0.5, y: 0.5` ist dessen Mitte,
nicht die Mitte des Gesamtdesktops.

Wiedergabe: Bildschirm ermitteln → aktuelle Grenzen holen → multiplizieren → Ursprung
addieren.

### `ABSOLUTE`

`x`/`y` sind ganzzahlige Pixel im **virtuellen Desktop** (Gesamtrechteck über alle
Monitore). Ursprung ist die linke obere Ecke des Primärmonitors; ein Monitor links davon
hat negative x-Werte. Wiedergabe 1:1 ohne Umrechnung. Die einzige Variante, die bei
identischem Setup garantiert exakt trifft.

### `WINDOW_RELATIVE` — **Future, nicht im MVP**

Bruchwerte bezogen auf die Client-Fläche eines identifizierten Fensters. Bewusst
ausgeklammert: braucht native Fenster-APIs (JNA/User32 unter Windows, X11 unter Linux)
und eine Strategie zur Wiedererkennung von Fenstern (Prozessname? Titel? Titel ändern
sich ständig). Das ist ein Teilprojekt, kein Feature.

### Bildschirmzuordnung

Javas `GraphicsDevice`-IDs sind weder stabil noch zwischen Systemen übertragbar. Deshalb:

- Gespeichert wird der **Index** in `screen` plus das komplette Monitor-Setup zur
  Aufnahmezeit in `recordedScreens`.
- Bei der Wiedergabe wird der Bildschirm mit demselben Index genommen, **wenn die
  Monitoranzahl übereinstimmt**, sonst der Primärmonitor.
- Abweichungen erzeugen eine **sichtbare Warnung im Log und in der Statuszeile** — keine
  stille Fehlplatzierung.

### Prinzipielle Grenze (nicht behebbar im MVP)

`SCREEN_RELATIVE` skaliert x und y unabhängig. Bei gleichem Seitenverhältnis
(1920×1080 → 2560×1440) trifft das exakt. Bei **anderem** Seitenverhältnis (16:9 → 16:10)
verzerrt es: Anwendungen skalieren ihre Oberfläche nicht proportional mit, ein Knopf am
Rand bleibt gleich groß und wandert nur. Prozentkoordinaten treffen dann daneben. Das ist
keine Umsetzungsschwäche, sondern eine Grenze des Ansatzes — sauber lösbar erst mit
`WINDOW_RELATIVE` oder Bilderkennung. Als bekannte Einschränkung dokumentieren.

### Windows-Bildschirmskalierung (DPI) — Nachtrag nach S5-Abnahme

**Bug, gefunden 2026-09-06:** Bei Windows-Anzeigeskalierung ≠ 100 % meldet `JNativeHook`
Mausereignisse in **physischen** Pixeln, während `java.awt.Robot`/`GraphicsDevice` (und
damit die ursprüngliche `AwtScreens`-Implementierung) in Javas **logischen**, um den
Skalierungsfaktor verkleinerten Pixeln arbeiten. Ohne Umrechnung driftet ein Klick am
Bildschirmrand am stärksten weg vom aufgezeichneten Punkt — Symptom war ein Klick in der
Taskleiste unten, der bei der Wiedergabe mittig-rechts landete. Nachgewiesen über eine
reale Aufnahme: `recordedScreens` zeigte `1280×720` (Javas logische Größe bei 150 %),
aufgezeichnete `SCREEN_RELATIVE`-Werte lagen aber über 1.0 (z. B. `y: 1.465`), was bei
korrekter Umrechnung unmöglich ist.

**Entscheidung:** `ScreenInfo`/`recordedScreens`/`currentScreens` beschreiben seit S6
durchgängig **physische** Pixel (`AwtScreens.toPhysical`, Skalierungsfaktor je Monitor aus
`GraphicsConfiguration.getDefaultTransform()`) — das ist der Koordinatenraum, den
`JNativeHook` ohnehin meldet, `JNativeHookInputSource` brauchte deshalb keine Änderung.
Einzig `RobotInputSink` muss vor jedem `Robot.mouseMove` zurück in Javas logischen Raum
umrechnen (`backend.robot.DisplayScaling`, pro Zielmonitor mit dessen eigener Skalierung).

**Diese Einschätzung war zu optimistisch — siehe Korrektur unten.**

### Mehrmonitor mit unterschiedlicher Skalierung — Bug, gefunden 2026-09-10

Der Nutzer meldete: Wiedergabe auf dem zweiten Monitor macht nichts auf diesem Monitor,
sondern landet am Rand des Hauptmonitors. Keine kleine Randungenauigkeit, sondern
kompletter Fehltreffer.

**Beweis aus einer realen Aufnahme** (`test1009_2.macro.json`, zwei Monitore):
`recordedScreens` zeigt Monitor 0 bei `x:0` mit `width:1920`, Monitor 1 aber bei
`x:2880` — eine Phantom-Lücke von `960` Pixeln zwischen beiden, die es auf einem
Desktop mit nebeneinanderstehenden Monitoren nicht gibt. Nutzer hat nachgeprüft: **beide
Monitore stehen auf 150 %**, nicht auf unterschiedlichen Werten — die Ursache ist also
keine Mehrdeutigkeit zwischen zwei verschiedenen Skalierungen, sondern grundsätzlicher.
Rückgerechnet (`2880 / 1.5 = 1920`) muss `GraphicsConfiguration.getBounds()` für den
zweiten Monitor einen rohen Ursprung von `x:1920` gemeldet haben — das ist die
**physische** Breite von Monitor 0, nicht dessen **logische** Breite (`1280`). Der von
AWT gemeldete Ursprung steht demnach nicht in derselben Einheit wie Breite/Höhe
desselben Rechtecks — ein in mehreren offenen JDK-Bugs (u. a. JDK-8211715, JDK-8249592)
beschriebenes, nicht spezifiziertes Verhalten für Nicht-Primärmonitore unter HiDPI. Eine
Korrektur der AWT-Formel (z. B. „Ursprung mit der Skalierung des Primärmonitors statt
der eigenen umrechnen") wäre daher keine verlässliche Lösung, da die Einheit des rohen
AWT-Ursprungs selbst nicht konsistent ist — das bestätigt die Entscheidung für den
nativen Weg (unten) zusätzlich.

Als Folge fallen Mauspunkte kurz hinter der echten Monitorgrenze in `findContaining`
zwischen die Stühle (weder im einen noch im (fälschlich verschobenen) anderen
Rechteck) und fallen auf den Primärmonitor zurück — das erzeugt die aufgezeichneten,
eigentlich unmöglichen `SCREEN_RELATIVE`-Werte über 1.0. Bei der Wiedergabe führt der
gleiche Rückfall auf den Primärmonitor mit einem Wert >1 zu einem Ziel weit außerhalb
dessen Grenzen, das Windows/`Robot` an den Rand klemmt.

**Root Cause:** `AwtScreens.toPhysicalBounds` skaliert den **Ursprung** (x/y) eines
Monitors mit dessen **eigener** Skalierung — unter der Annahme, der von AWT gemeldete
rohe Ursprung stehe in derselben logischen Einheit wie Breite/Höhe desselben Rechtecks.
Der bestehende Test `ursprungEinesNichtPrimaeenMonitorsWirdMitskaliert` deckt nur diese
Annahme an einem konstruierten Beispiel ab (nicht an einer echten AWT-Abfrage) und hätte
den Bug deshalb nicht gefunden. Die reale Aufnahme zeigt: Die Annahme trifft nicht zu,
und zwar unabhängig davon, ob alle Monitore gleich oder unterschiedlich skaliert sind —
der zweite Monitor war hier bei identischer 150-%-Skalierung betroffen.

**Entscheidung:** Statt Javas AWT-Rechtecke hochzurechnen (deren Ursprungs-Semantik bei
gemischtem DPI laut mehreren offenen JDK-Bugs, u. a. JDK-8249592, nicht eindeutig
spezifiziert ist), werden die physischen Monitor-Rechtecke direkt nativ von Windows
abgefragt (`EnumDisplayMonitors`/`GetMonitorInfo` über JNA) — dieselbe Quelle, aus der
`SetCursorPos` und damit sowohl `JNativeHook` als auch `Robot` ihre Koordinaten
beziehen, also ohne Umrechnungsmehrdeutigkeit. Javas `GraphicsDevice`-Skalierungsfaktor
pro Monitor wird weiterhin gebraucht, aber nur noch für die Rückrichtung
(physisch → Javas logische Pixel vor `Robot.mouseMove`, `DisplayScaling`), nicht mehr
für die Bestimmung der Monitor-Position selbst.

**Bewusste Abweichung von Abschnitt 3:** Der Stack nennt `java.awt.Robot` explizit mit
der Begründung „kein nativer Code nötig". Für die Monitor-Geometrie stimmt das ab jetzt
nicht mehr — ein neuer JNA-Dependency kommt hinzu, nur für die Bildschirmerkennung,
Windows-only (auf der Linux-Xorg-Testumgebung bleibt der bisherige AWT-Weg als
Rückfall, weil dort zum Entwickeln nur ein Monitor zur Verfügung steht — Ursprung
`(0,0)`, also der einzige Fall, in dem die AWT-Formel unabhängig von der
Einheiten-Frage immer richtig liegt).

**Korrektur der bisherigen Restgrenze:** Die Annahme „bei gleicher Skalierung war die
Umrechnung schon vorher exakt" ist durch diesen Bug widerlegt — 150 %/150 % war
betroffen. Der native Fix behebt den Nicht-Primärmonitor-Fall deshalb unabhängig davon,
ob die Skalierung gleich oder unterschiedlich ist, weil er AWTs Ursprungsberechnung für
alle Monitore außer dem Primären gar nicht mehr benutzt.

---

## 7. Zeitmodell

**Relative Delays**, keine absoluten Zeitstempel.

- `delay` = Wartezeit **vor** der Aktion, gemessen ab dem Ende der vorherigen.
- `duration` bei `MOVE`/`DRAG` = Zeit, über die der Pfad abgefahren wird. Getrennt vom
  `delay`, weil das eine eine Pause und das andere eine Bewegungsdauer ist.

*Grund für relativ:* Löscht man in einer Zeitstempel-Datei einen Schritt, müssen alle
folgenden Zeitstempel neu berechnet werden. Bei relativen Delays löscht man eine Zeile.
Der Geschwindigkeitsregler wird eine Multiplikation, die Delay-Kappung ein `min()`.

*Bewusst akzeptierter Nachteil:* `Thread.sleep(250)` schläft real 250–265 ms; über
hunderte Schritte summiert sich das zu mehreren Sekunden Drift. Für Makro-Zwecke irrelevant.

**Geschwindigkeitsfaktor** wirkt auf `delay`, `duration` **und** das Tippintervall von
`TYPE_TEXT` — sonst fühlt sich 3× inkonsistent an. Untergrenze **5 ms** pro Wartezeit,
damit bei hohen Faktoren nichts auf 0 kollabiert und Anwendungen mitkommen.

**Delay-Kappung:** Option, alle Wartezeiten auf einen Maximalwert zu begrenzen (z. B.
500 ms). Aufgezeichnete Denkpausen sind oft mehrere Sekunden lang; die Kappung ist der
gezieltere Hebel als der Geschwindigkeitsfaktor.

---

## 8. Aufnahme

### Ablauf

Der Recorder schreibt **rohe Events** in eine Liste. Die Verdichtung zu semantischen
Aktionen passiert **beim Speichern**, nicht live.

*Gründe:* Der Hook-Callback bleibt dumm und schnell (JNativeHook-Callbacks können den
Input-Thread blockieren). Der Compactor wird eine reine Funktion `List<RawEvent> →
List<Action>` — die eine Komponente, die sich ohne Maus und Tastatur gründlich testen
lässt. Und man kann später mit anderen Parametern neu verdichten, ohne den Recorder
anzufassen.

*Kosten:* Rohevents liegen bis zum Speichern im RAM. Bei ~40 Events/s und 10 Minuten
Aufnahme rund 24.000 kleine Objekte — unkritisch.

### Abtastung der Mausbewegung

Ein Bewegungspunkt wird festgehalten, wenn seit dem letzten **mindestens 15 ms** vergangen
sind **oder** der Cursor sich um **mehr als 5 Pixel** bewegt hat. Grob genug, um
Sensorzittern nicht mitzuschreiben; fein genug für flüssige Bewegung.

### Pfadvereinfachung (im Compactor)

Punkte, die kaum von der Geraden zwischen ihren Nachbarn abweichen, werden verworfen
(Douglas-Peucker-artig). Aus zweihundert Punkten einer geraden Bewegung bleibt ein Dutzend
— ohne sichtbaren Unterschied, aber mit überschaubaren `path`-Arrays im Editor.

**Bei `DRAG` deutlich zurückhaltender vereinfachen** als bei `MOVE`: Beim Ziehen ist der
Pfad die eigentliche Information, weil viele Anwendungen auf Zwischenpositionen reagieren
(Auswahlrahmen, Schieberegler, Drag-and-drop mit Zwischenzielen). Bei reiner Bewegung
zählt dagegen meist nur das Ziel.

### Verdichtungsregeln für `TYPE_TEXT`

- Nur **druckbare Zeichen** ohne Modifier außer Shift.
- `Enter`, `Tab`, `Esc`, Pfeiltasten, F-Tasten bleiben **immer** eigenständige
  `KEY_PRESS`-Aktionen — sie lösen in Formularen Verhalten aus und dürfen nicht in einem
  Textblock verschwinden.
- **Mindestlänge 3 Zeichen.**
- Pause > **1000 ms** zwischen zwei Anschlägen bricht den Block ab. Eine lange Pause heißt
  meist: der Nutzer hat auf eine UI-Reaktion gewartet (Autocomplete, Feldvalidierung).
  Darüber hinweg zu verdichten zerstört genau das Timing, das die Aufnahme richtig gemacht hat.
- **Backspace beendet den Block.** Korrekturen bleiben sichtbar, statt stillschweigend
  eingerechnet zu werden.
- Pro Makro abschaltbar (`typeTextCompaction: false`) — für Anwendungen, die auf echte
  Einzelereignisse reagieren.

*Bewusst akzeptierter Verlust:* `TYPE_TEXT` gibt das originale Tipp-Timing auf. Die
Wiedergabe tippt mit gleichmäßigem Intervall (Standard **15 ms/Zeichen**, einstellbar).

### Weitere Verdichtung

- `KEY_DOWN CTRL` → `KEY_DOWN C` → `KEY_UP C` → `KEY_UP CTRL` → `HOTKEY ["CTRL","C"]`
- `MOUSE_DOWN` → `MOVE*` → `MOUSE_UP` an anderer Position → `DRAG`
- Zwei Klicks am selben Punkt innerhalb der Doppelklickzeit → `CLICK` mit `count: 2`

### Filterung der eigenen Steuertasten

Der Recorder verwirft alle Ereignisse, die zu einem seiner eigenen Hotkeys gehören —
**Drücken und Loslassen**, sonst bleibt ein einsames `KEY_UP` übrig. Ohne das landet die
Stopp-Taste als letzte Aktion in der Aufnahme und das Makro beendet sich beim Abspielen
selbst.

*Hinweis Slice-Zuschnitt:* Diese Filterung setzt die globale Hotkey-Verdrahtung voraus und
gehört damit zu S5, nicht zu S3 (`docs/PROGRESS.md`) — der Recorder aus S3 kennt noch keine
eigenen Steuertasten.

### Ergänzung (S3-Umsetzung): konkrete Schwellwerte für den Compactor

Für Doppelklick, gehaltene Einzeltaste und Pfadvereinfachung nennt dieser Abschnitt bewusst
keine Zahlen — nur „Doppelklickzeit" bzw. „deutlich zurückhaltender". Bei der S3-Umsetzung
festgelegt, mangels Praxiswerten mit Begründung statt Nutzerrückfrage:

| Konstante | Wert | Begründung |
|---|---|---|
| `HELD_KEY_THRESHOLD_MS` | 300 ms | Trennt schnellen Tastendruck (`KEY_PRESS`) von bewusst gehaltener Taste (`KEY_DOWN`/`KEY_UP`, Abnahmepunkt §18 Nr. 7). Normales Tippen liegt bei 50–200 ms, OS-Auto-Repeat setzt meist erst ab ~500 ms ein. |
| `DOUBLE_CLICK_TIME_MS` | 400 ms | Größenordnung der OS-Standardwerte (Windows 500 ms, viele Linux-DEs 400 ms). |
| `DOUBLE_CLICK_DISTANCE_PX` / `MIN_DRAG_DISTANCE_PX` | 5 px | Gleicher Wert wie die Maus-Abtastschwelle oben — eine Bedeutung („das ist eine bedeutungsvolle Bewegung"), nicht zwei verschiedene Zahlen ohne Not. `MIN_DRAG_DISTANCE_PX` verhindert außerdem einen leeren `DRAG` durch Zittern beim Klicken (fällt dann auf `CLICK` zurück). |
| `MOVE_SIMPLIFY_EPSILON_PX` | 3,0 px | Douglas-Peucker-Toleranz für `MOVE`. |
| `DRAG_SIMPLIFY_EPSILON_PX` | 0,5 px | Deutlich enger als `MOVE`, wie oben gefordert — Zwischenpositionen bleiben fast vollständig erhalten. |

Alle fünf Werte werden vorerst als Konstanten im Code geführt und wandern erst mit S9
(`~/.repeato/settings.json`) in die Konfiguration.

**Erkennung von Text für `TYPE_TEXT`:** Der Compactor stützt sich nicht auf eine
layoutabhängige Tasten→Zeichen-Übersetzung, sondern auf JNativeHooks eigenes
`nativeKeyTyped`-Ereignis, das bereits das vom Betriebssystem/Layout aufgelöste Zeichen
liefert. Konsistent mit der Begründung in §5, warum `TYPE_TEXT` überhaupt existiert — schon
die Aufnahme muss layoutunabhängig sein, nicht erst die Wiedergabe.

**Bekannte Einschränkung (JNativeHook 2.2.2, per `javap` gegen die Bibliothek geprüft):**
Kein separater Code für `AltGr` (läuft unter normalem `Alt`), keine eigenen Codes für
Numpad-Operatoren (`+ - * /`). Analog zur bereits dokumentierten Robot-Einschränkung beim
horizontalen Scrollen (§5) als bekannte Grenze akzeptiert, nicht als Bug behandelt.

---

## 9. Wiedergabe

### Startzustand

Vor der ersten Aktion springt der Player **hart auf den Startpunkt des ersten Pfades**.
Damit beginnt jeder Durchlauf aus demselben Zustand und Durchlauf 7 verhält sich wie
Durchlauf 1.

### Steuerung

- **Geschwindigkeit:** Faktor, Vorschlag 0,25× bis 5×.
- **Wiederholungen:** feste Anzahl oder unbegrenzt.
- **Pause zwischen Durchläufen:** einstellbar, Standard **500 ms**. Ohne Pause kommen
  Anwendungen nicht hinterher.
- **Pausieren/Fortsetzen** während der Wiedergabe.
- **Dry-Run:** Das Makro läuft durch und wartet die Zeiten ab, sendet aber keine echten
  Eingaben, sondern protokolliert nur. Schalter in der Werkzeugleiste. Für die Entwicklung
  der einzige Weg, den kompletten Wiedergabepfad zu testen, ohne dass die Maschine
  losklickt.

### Countdown vor dem Start

Kurzer Countdown (3–2–1) vor Aufnahme und manueller Wiedergabe, damit man ins Zielfenster
wechseln kann. Beim geplanten Start eine längere, abbrechbare Variante (Abschnitt 13).

Es startet das Makro, das die Countdown-Karte nennt, auch wenn währenddessen ein anderes
angeklickt wird (§39).

### Not-Aus und Cleanup

Bei Abbruch, in dieser Reihenfolge:

1. **Ein `volatile` Abbruchflag setzen**, das der Wiedergabe-Thread zwischen jeder Aktion
   prüft — und ihn per `interrupt()` aus jedem `sleep` wecken, damit ein Makro mit
   30-Sekunden-Wartezeit nicht 30 Sekunden lang auf den Not-Aus pfeift.
2. **Cleanup:** jede Taste und Maustaste loslassen, die der Player gedrückt hat. Der
   Player führt Buch über alles Gedrückte und noch nicht Losgelassene.
3. Erst dann als beendet melden.

> Ohne dieses Cleanup bleibt `Strg` systemweit hängen und der Rechner ist unbenutzbar, bis
> der Nutzer die Taste manuell drückt. **Das Cleanup muss auch laufen bei:** normalem Stop,
> Exception im Player, Ende der Wiederholungen, und über einen **Shutdown-Hook**, falls die
> JVM stirbt. Ebenso beim Beenden einer Aufnahme, die mitten in einem Drag endet.

### Echo-Unterdrückung

Während der Wiedergabe erzeugt der Player Ereignisse, **die der Aufnahme-Hook ebenfalls
sieht**. Er kann von sich aus nicht unterscheiden, ob der Nutzer `Strg` gedrückt hat oder
das Makro. Zwei Folgen: der Not-Aus könnte vom Makro selbst ausgelöst werden, und eine
Aufnahme während der Wiedergabe würde sich selbst mitschneiden.

**Lösung:** Der Player meldet jedes Ereignis, das er gleich sendet, an einen kleinen
Puffer; der Hook verwirft eingehende Ereignisse, die innerhalb weniger Millisekunden dazu
passen. Nicht hundertprozentig wasserdicht (theoretisch drückt der Nutzer im selben Moment
dieselbe Taste), in der Praxis zuverlässig.

**Ergänzend:** Während der Wiedergabe ist die Aufnahme gesperrt und umgekehrt.

---

## 10. Hotkeys

### Ausgangslage

**JNativeHook kann Ereignisse nicht schlucken.** Es hört global mit, blockiert aber nichts
— jeder Hotkey erreicht **zusätzlich** die Anwendung im Vordergrund. Das bestimmt die
Auswahl.

### Standardbelegung (alle in den Einstellungen frei belegbar)

| Taste | Funktion |
|---|---|
| `Strg+Alt+R` | Aufnahme starten / stoppen |
| `Strg+Alt+P` | Wiedergabe starten |
| `Pause` | **Stopp / Not-Aus** — beendet, was gerade läuft |

`Pause` ist der eine große rote Knopf: Läuft eine Aufnahme, beendet er sie; läuft eine
Wiedergabe, bricht er sie ab und räumt auf. **Eine Taste, in jeder Situation dieselbe
Bedeutung.**

### Begründung der Auswahl

**Warum der Not-Aus eine einzelne, folgenlose Taste sein muss:** Er wird per Definition
gedrückt, *während das Makro läuft* — und das Makro manipuliert in dem Moment selbst den
Modifier-Zustand. Hält es `Strg` und der Nutzer drückt `Shift+I`, sieht die Anwendung
`Strg+Shift+I`. Der Hook hat dasselbe Problem in der Gegenrichtung: Er müsste den
Modifier-Zustand mitführen, aber der ist durch injizierte Events verschmutzt.
Tastenkombinationen sind genau dann am unzuverlässigsten, wenn man sie am dringendsten
braucht. Dazu tippt `Shift+I` zusätzlich ein `I` in das Feld, in dem das Makro arbeitet.

**Warum `Pause`:** Praktisch keine Anwendung reagiert darauf. Rutscht der Tastendruck
durch, passiert nichts. Bei `Esc` wäre das Gegenteil der Fall — Dialoge schließen sich,
und man könnte `Esc` nie in einem Makro aufzeichnen. Nachteil von `Pause`: fehlt auf
manchen Notebook-Tastaturen, deshalb konfigurierbar.

**Warum die rechte Strg-Taste nicht Standard ist:** Technisch unterscheidbar (JNativeHook
liefert `getKeyLocation()`), aber sie ist ein Modifier — rutscht sie durch, während das
Makro `Shift` hält, sieht die App `Strg+Shift`. Und **VirtualBox belegt sie standardmäßig
als Host-Key** (der Nutzer arbeitet mit VirtualBox). Als konfigurierbare Alternative
anbieten, nicht als Standard.

**Warum Kombinationen bei Start/Aufnahme in Ordnung sind:** Die werden gedrückt, wenn kein
Makro läuft — der Modifier-Zustand ist sauber. Und sie nehmen `F9`/`F10` nicht den
Anwendungen weg.

### Bewusst nicht im MVP

**Eigene Hotkeys pro Makro.** Bringt Konfliktverwaltung mit sich („diese Kombination ist
bereits vergeben") und lenkt vom Kern ab. Der Play-Knopf plus die globale Wiedergabe-Taste
für das ausgewählte Makro reichen.

---

## 11. Klick-Screenshots

Bei jedem `CLICK` und `DRAG` wird optional ein kleiner Ausschnitt (Vorschlag 120×80) um
den Klickpunkt aufgenommen und als PNG abgelegt. Die Aktion referenziert ihn über `thumb`.

**Nutzen:** In der Schrittliste steht sonst `CLICK bei 0.44 / 0.35` — eine Zahl, die
nichts sagt. Mit dem Ausschnitt sieht man „das war der Speichern-Knopf". Beim
Nachbearbeiten einer Aufnahme von letzter Woche ist das der Unterschied zwischen
„verstehe ich" und „nehme ich neu auf". Und es sind exakt die Referenzbilder, die eine
spätere Bilderkennung braucht.

**Ablage: Nebenordner.**

```
rechnung-anlegen.macro.json
rechnung-anlegen.thumbs/
    0002.png
    0006.png
```

*Warum nicht im JSON:* Base64 macht die Datei megabytegroß und unlesbar — das tötet die
Kernanforderung. Ein ZIP-Container wäre eigenständig, aber dann öffnet man die Datei nicht
mehr im Editor. Der Nebenordner hält das JSON sauber.

**Die Bilder sind ausdrücklich entbehrlich.** Fehlt der Ordner, läuft das Makro trotzdem;
in der Schrittliste steht dann nur die Koordinate. Damit bleibt die Eigenständigkeit für
alles Funktionale erhalten — verloren geht Komfort, nicht Funktion.

**Wichtig beim Timing:** Der Ausschnitt muss **vor** dem Klick aufgenommen werden, sonst
sieht man bereits dessen Reaktion.

**Abschaltbar in den Einstellungen** — nicht jeder will, dass bei jedem Klick
Bildschirminhalt auf die Platte wandert. Derselbe Datenschutzpunkt wie bei den Passwörtern,
nur visuell.

---

## 12. Ablage & Verwaltung

**Das Dateisystem ist die Wahrheit. Keine Datenbank, keine Index-Datei.**

```
~/.repeato/
├── macros/
│   ├── Buchhaltung/
│   │   ├── rechnung-anlegen.macro.json
│   │   ├── rechnung-anlegen.thumbs/
│   │   └── monatsabschluss.macro.json
│   └── Tests/
│       └── login-flow.macro.json
├── settings.json
├── schedule.json
└── logs/
```

Das Arbeitsverzeichnis ist in den Einstellungen änderbar. Unterordner sind Kategorien, die
UI spiegelt die Ordnerstruktur als Baum.

**Dateirechte (Ergänzung, Sicherheitsüberlegung nach S3):** Makros können im Klartext
Passwörter enthalten (§17) — das ist eine bewusste Entscheidung, keine Lücke. Das größte
reale Risiko dabei ist nicht der Recorder selbst, sondern dass andere Nutzer auf demselben
Rechner mitlesen können, wenn `~/.repeato/` mit den Standard-Dateirechten des Systems
angelegt wird. Deshalb legt der `Store` das Verzeichnis beim ersten Anlegen mit
möglichst restriktiven Rechten an — unter Linux/macOS `chmod 700` (nur der Besitzer darf
hinein), unter Windows eine entsprechend eingeschränkte ACL. Kostet keine Bedienbarkeit
(die Datei bleibt genauso von Hand editierbar), schließt aber den billigsten Angriffsweg.
Gehört bereits in S4, weil der `Store` die Stelle ist, die das Verzeichnis überhaupt anlegt.
**Seit S23 (§37)** wird `~/.repeato/` unter Linux bei jedem Start geprüft, nicht nur beim
ersten Anlegen.

*Warum kein Index:* Sobald eine Index-Datei danebenliegt, gibt es zwei Wahrheiten, die
auseinanderlaufen — man verschiebt ein Makro im Dateimanager, der Index weiß nichts davon,
die App zeigt Geisterelemente. Ohne Index sind Verschieben, Umbenennen, Kopieren, Sichern,
Weitergeben und Versionieren mit Git genau das, was man im Dateimanager ohnehin tut. Preis:
eine Verzeichnissuche beim Start statt eines Datenbankzugriffs — bei einigen hundert Makros
nicht messbar.

**Bewusste Einschränkung:** Ein Makro liegt in genau einem Ordner. Kategorien sind
hierarchisch, nicht überlappend — „Buchhaltung" *und* „Monatlich" gleichzeitig geht nicht.
Tags wären die Alternative, brauchen aber wieder einen Index oder ein Feld, über das die UI
alle Dateien scannen müsste. Für v1 bleiben es Ordner; Tags sind später additiv ergänzbar,
ohne das Format zu brechen. → Future.

---

## 13. Zeitgesteuerter Start

**Der Zeitplan steht in `~/.repeato/schedule.json`, nicht in der Makrodatei.**

*Grund:* Wann *dieser Nutzer* ein Makro laufen lassen will, ist keine Eigenschaft des
Makros. Gibt man die Datei weiter, soll der Zeitplan nicht mitwandern. *Preis:* Benennt man
ein Makro um, zeigt der Zeitplan ins Leere — die App prüft das beim Start und **markiert
verwaiste Einträge sichtbar**, statt sie stillschweigend zu verschlucken.

**Wiederholungsarten:** einmalig (Datum + Uhrzeit), täglich (Uhrzeit), wöchentlich
(Wochentage + Uhrzeit). **Keine Cron-Syntax** — die feste Auswahl deckt praktisch alles ab
und bleibt bedienbar.

**Die App muss laufen.** Der Zeitplan ist ein Timer im Prozess, keine Eintragung im
Windows-Aufgabenplaner. Ist die App zur geplanten Zeit nicht gestartet oder der Rechner aus,
passiert nichts.

**Verpasste Läufe werden protokolliert und übersprungen, nicht nachgeholt.** Ein Makro, das
um drei Uhr nachts laufen sollte und stattdessen losläuft, während der Nutzer am Rechner
arbeitet, ist genau das, was niemand will.

**Ein fehlerhafter Eintrag** (z. B. nach Bearbeitung von Hand) wird übersprungen und einmal
gemeldet; die übrigen Einträge laufen weiter (§37). Die Zeitplan-Dialoge zeigen ihn als
„unvollständig“, dort lässt er sich reparieren (§38).

**Ein Lauf startet nur, wenn Repeato frei ist.** Läuft bei Fälligkeit eine Aufnahme, eine
Wiedergabe oder ein Countdown, wird er übersprungen und gemeldet, nicht nachgeholt (§40).

### Vorwarnfenster — sicherheitsrelevant

Ein geplanter Start wird **nie sofort** ausgeführt. Stattdessen: ein kleines Fenster,
immer im Vordergrund, mit **10 Sekunden Countdown** und großem Abbrechen-Knopf; `Pause`
bricht dort ebenfalls ab. Läuft der Countdown durch, startet das Makro.

*Grund:* Bisher hat der Nutzer die Wiedergabe selbst ausgelöst und wusste, dass die Maus
gleich weg ist. Ein Zeitplan nimmt ihm das ab. Für den unbeaufsichtigten Nachtlauf ist das
Fenster folgenlos; für den Fall „ich sitze gerade davor" rettet es ihn.

Es ist dasselbe Bauteil wie der Start-Countdown aus Abschnitt 9, nur in längerer,
abbrechbarer Ausprägung.

### Autostart

Folgt direkt aus dem Zeitplan — ein Zeitplan, der nur auslöst, wenn man zufällig an den
Start der App gedacht hat, ist keiner.

- **Windows:** Verknüpfung im Autostart-Ordner des Benutzers.
- **Linux:** `.desktop`-Datei in `~/.config/autostart/`.

Beides ohne Administratorrechte, ohne Registry, und im Dateimanager wieder entfernbar.
Dazu die Option **„minimiert im Tray starten"**. Beide Häkchen standardmäßig **aus**.

---

## 14. Oberfläche

**Ein Fenster, geteilt:** links der Ordnerbaum der Makros, rechts die Schrittliste des
ausgewählten Makros plus Kopfdaten. Oben eine Werkzeugleiste (Aufnahme, Wiedergabe, Stopp,
Geschwindigkeit, Wiederholungen, Dry-Run), unten eine Statuszeile.

**Tray-Icon:** Beim Schließen des Fensters bleibt die App im Tray, damit Hotkeys und
Zeitplan weiterlaufen. Farbwechsel als Zustandsanzeige (Ruhe / Aufnahme / Wiedergabe).

### Schritt-Editor — harte Umfangsgrenze

**Drin:** Schritte ansehen (mit Vorschaubild, falls vorhanden), einzelne löschen,
Wartezeit ändern, Text und Koordinaten bearbeiten, per Hoch/Runter-Knopf verschieben.

**Draußen:** Umsortieren per Drag-and-drop, Mehrfachauswahl, Undo/Redo, Suchen und Ersetzen
über Schritte.

**Speichern explizit per Knopf**, Sternchen im Titel bei ungespeicherten Änderungen. Kein
Autosave — ein versehentlich gelöschter Schritt darf nicht sofort die Datei überschreiben.

### Externe Änderungen

Ändert man eine Makrodatei parallel im Texteditor, weiß die App nichts davon. Lösung: Die
App merkt sich den Änderungszeitpunkt beim Laden und warnt beim Speichern, wenn er sich
geändert hat („Datei wurde extern geändert — überschreiben oder neu laden?"). Ein
Dateisystem-Watcher wäre eleganter, ist aber deutlich mehr Maschinerie für einen seltenen
Fall. → Future.

---

## 15. Einstellungen

`~/.repeato/settings.json`. Enthält mindestens:

- Arbeitsverzeichnis für Makros
- Hotkey-Belegung (drei Einträge)
- Standard-Koordinatenmodus für neue Aufnahmen
- Klick-Screenshots an/aus, Ausschnittgröße
- Tippintervall für `TYPE_TEXT` (Standard 15 ms)
- Abtastschwellen für Mausbewegung (15 ms / 5 px)
- Pause zwischen Wiederholungen (Standard 500 ms)
- Delay-Kappung an/aus + Maximalwert
- Countdown-Dauern (manuell / geplant)
- Autostart, minimiert starten
- Theme (hell/dunkel)

---

## 16. Protokollierung

Rollierende Textdatei unter `~/.repeato/logs/`. Festgehalten wird: welches Makro wann
gestartet wurde, wie es endete (fertig / abgebrochen / Fehler), bei welchem Schritt es
endete, sowie Warnungen zur Bildschirmzuordnung und übersprungene Zeitplan-Läufe.

Keine Lauf-Historie mit Statistiken in der UI (→ Future). Aber ohne Log steht man bei „das
Makro hat gestern etwas Komisches gemacht" völlig im Dunkeln.

**Ergänzung (S9-Umsetzung): konkrete Rotationsparameter.** Dieser Abschnitt nennt bewusst
keine Zahlen, nur „rollierend". Bei der S9-Umsetzung festgelegt (Logback
`SizeAndTimeBasedRollingPolicy`, `src/main/resources/logback.xml`): täglicher Rollover, 10 MB
je Datei, 14 Tage Aufbewahrung, 200 MB Gesamtobergrenze. Pfad `${user.home}/.repeato/logs/`
ist statisch — unabhängig vom seit S9 konfigurierbaren Makro-Arbeitsverzeichnis
(`Settings.macrosDirectory`, §15), weil `logback.xml` beim JVM-Start geladen wird, bevor
`settings.json` gelesen werden kann. `Player` und `Scheduler` loggen über SLF4J; ein
`logback-test.xml` unter `src/test/resources/` überschreibt das für Testläufe auf
konsolen-only, damit `mvn test` nicht in den echten `~/.repeato/logs/` des Entwicklers
schreibt.

---

## 17. Sicherheit & Datenschutz

**Tastatureingaben werden im Klartext gespeichert**, Passwörter eingeschlossen. Das ist
eine **bewusste Entscheidung**, kein Versehen: Das Automatisieren von Passworteingaben ist
ein ausdrücklich gewünschter Anwendungsfall.

Umsetzung: ein **einmaliger Hinweis** beim ersten Start bzw. bei der ersten Aufnahme —
„Aufnahmen können sensible Eingaben wie Passwörter im Klartext enthalten. Bitte die
Dateien entsprechend schützen." Kein Masking, keine Verschlüsselung, keine Blockade.

Analog bei den Klick-Screenshots: abschaltbar, mit Hinweis, dass Bildschirminhalt auf der
Platte landet.

---

## 18. Teststrategie

**Grundregel: die nicht automatisiert testbare Schicht so dünn wie irgend möglich halten.**
Alles, was eine Entscheidung trifft, gehört in den Kern.

### Ohne Bildschirm testbar (der Löwenanteil)

- **Compactor** als reine Funktion `List<RawEvent> → List<Action>`: Hotkey-Erkennung,
  Textverdichtung mit allen Schwellwerten aus Abschnitt 8, Drag-Zusammenfassung,
  Doppelklick-Erkennung, Pfadvereinfachung.
- **Koordinaten-Umrechnung** zwischen allen Modi, inklusive Monitorzuordnung und dem
  Fallback bei abweichender Monitoranzahl.
- **JSON-Rundlauf** mit allen Aktionstypen, inklusive polymorpher Auflösung und Verhalten
  bei unbekannter `formatVersion`.
- **Store** gegen ein temporäres Verzeichnis: Laden, Speichern, Umbenennen, Verschieben,
  Erkennung externer Änderungen.
- **Player gegen eine `InputSink`-Attrappe**, die nur protokolliert, was gesendet werden
  sollte: Reihenfolge, Geschwindigkeitsfaktor, Wiederholungen, Pause zwischen Durchläufen,
  Abbruchverhalten und vor allem **das Modifier-Cleanup**.
  → Wartezeiten laufen über eine **einspeisbare Zeitquelle**, sonst dauert die Testsuite so
  lange wie die Makros.
- **Scheduler:** Berechnung des nächsten Ausführungszeitpunkts für täglich/wöchentlich,
  Verhalten bei verpassten Läufen — ebenfalls gegen eine einspeisbare Uhr.

### Nur manuell prüfbar

Die beiden dünnen Adapter (JNativeHook → `RawEvent`, `InputSink` → `Robot`) und die
Bildschirmaufnahme.

**Präzisierung (S3-Umsetzung):** Die JNativeHook→kanonischer-Name-Übersetzungstabelle
(Tasten und Maustasten) referenziert ausschließlich Konstanten aus `NativeKeyEvent` und
`NativeMouseEvent` — anders als `GlobalScreen` laden diese beim Klassenladen keine native
Bibliothek (per `javap` geprüft). Diese Mapping-Tabellen sind damit entgegen der
ursprünglichen Einschätzung **ohne Bildschirm automatisiert testbar**; nur das tatsächliche
Registrieren des globalen Hooks (`GlobalScreen.registerNativeHook()`) und die
Vorzeichen-Konvention beim Scrollen bleiben manuell zu prüfen.

### Manuelle Abnahmeliste

Vom Nutzer auf Windows bzw. in einer Linux-Xorg-Sitzung durchzuführen:

- [ ] Aufnahme mit Links-, Rechts- und Mittelklick
- [ ] Doppelklick wird als `CLICK count:2` erkannt
- [ ] Scrollen vertikal
- [ ] Drag-and-drop, Pfad bleibt erhalten
- [ ] Tastenkombination (`Strg+C`) landet als `HOTKEY`, nicht als vier Einzelereignisse
- [ ] Umlaute und Sonderzeichen (`ä`, `ß`, `@`, `€`) werden korrekt wiedergegeben
- [ ] Gedrückt gehaltene Taste (`KEY_DOWN`/`KEY_UP`)
- [ ] Stopp-Hotkey landet **nicht** in der Aufnahme
- [ ] Wiedergabe auf dem zweiten Monitor trifft
- [ ] Wiedergabe nach Auflösungswechsel trifft (`SCREEN_RELATIVE`)
- [ ] Not-Aus mitten in einem Drag → keine hängende Maustaste
- [ ] Not-Aus während gedrücktem `Strg` → keine hängende Modifier-Taste
- [ ] Not-Aus während einer langen `WAIT`-Aktion greift sofort
- [ ] Endloswiedergabe lässt sich mit `Pause` beenden
- [ ] Geschwindigkeitsfaktor 0,25× und 5× verhalten sich plausibel
- [ ] Klick-Screenshots zeigen den Zustand **vor** dem Klick
- [ ] Geplanter Start zeigt das Vorwarnfenster und lässt sich abbrechen
- [ ] Countdown-Karte erscheint vor Aufnahme und Wiedergabe mittig und lässt sich mit `Esc` abbrechen (S-UI3)
- [ ] Aufnahme-Leiste liegt sichtbar über der aufgezeichneten Anwendung, die Laufzeit läuft, und die Anwendung behält den Tastaturfokus (S-UI3)
- [ ] „Stoppen" in der Leiste führt zum Speichern-Dialog, „Verwerfen" nach Rückfrage nicht (S-UI3)
- [ ] Not-Aus während Countdown und während Aufnahme lässt kein schwebendes Fenster zurück (S-UI3)
- [ ] Vorwarnfenster zeigt Zeitplan und Fortschrittsbalken; „Jetzt starten" startet sofort (S-UI3)
- [ ] Schritt-Editor: Felder passend zum Aktionstyp, Speichern übernimmt, Abbrechen/`Esc` verwirft (S-UI4)
- [ ] Schritt-Editor: Duplizieren/Nach oben/Nach unten/Löschen wirken sofort und schließen den Dialog (S-UI4)
- [ ] Makro läuft nach Löschen des `.thumbs`-Ordners weiterhin
- [ ] Rechtsklick → „Löschen…“ an Makro und Kategorie: Rückfrage nennt Zeitpläne und Aufrufer, Makro bzw. Ordner landet im Papierkorb, Zeitpläne sind weg (S14)
- [ ] Hilfe-Tooltips erscheinen nach kurzem Verweilen an Schaltflächen, Spinnern (auch über dem Eingabefeld), Segmenten und Einstellungen; Aufnahme/Wiedergabe/Stopp nennen das aktuelle Tastenkürzel (S15)
- [ ] Autostart-Häkchen legt den Eintrag an und entfernt ihn wieder
- [ ] Makro mit Zeitplan umbenennen/verschieben: Eintrag zeigt auf den neuen Pfad und löst weiter aus (S16)
- [ ] Entf-Taste im Makrobaum löscht Makro bzw. Kategorie mit derselben Rückfrage wie das Kontextmenü; während Aufnahme oder Wiedergabe ohne Wirkung (S14, §32)

---

## 19. MVP-Umfang

### Enthalten

| Bereich | Umfang |
|---|---|
| Aufnahme | Maus (Bewegung, alle Tasten, Scroll, Drag), Tastatur (Einzeltasten, Kombinationen, Halten), roh + Verdichtung beim Speichern |
| Format | Editierbares JSON, offene Aktions-Registry, `formatVersion` |
| Koordinaten | `ABSOLUTE` + `SCREEN_RELATIVE`, pro Aufnahme mit Override pro Aktion |
| Wiedergabe | Geschwindigkeit, Wiederholungen (fest/endlos), Pause zwischen Durchläufen, Pausieren, Not-Aus mit Cleanup, Dry-Run, Countdown |
| Hotkeys | Drei globale, konfigurierbar; Echo-Unterdrückung; Filterung der eigenen Tasten |
| Zeitplan | Einmalig / täglich / wöchentlich, Vorwarnfenster, verpasste Läufe überspringen |
| Autostart | Windows-Autostart-Ordner / Linux `.desktop`, „minimiert starten" |
| Verwaltung | Ordnerbaum als Kategorien, Umbenennen, Verschieben; Löschen seit S14 (§29) |
| Editor | Schritte ansehen/löschen/verschieben, Wartezeit, Text und Koordinaten bearbeiten, explizites Speichern |
| Screenshots | Ausschnitt pro Klick im Nebenordner, abschaltbar |
| UI | Swing + FlatLaf, ein Fenster, Tray-Icon, Statuszeile |
| Betrieb | Einstellungsdatei, rollierendes Log |
| Paketierung | Ausführbares JAR |

### Bewusst **nicht** im MVP

| Weggelassen | Grund |
|---|---|
| **Fehlererkennung während der Wiedergabe** | Braucht mindestens OCR oder Bildabgleich. Das Makro läuft stur durch wie ein klassischer Recorder. Bei Wiederholungen am deutlichsten spürbar: läuft Durchlauf 1 aus dem Ruder, laufen 2–10 in denselben Fehler, nur schneller. |
| **CLI-Modus** | Die GUI mit Hotkeys deckt den Anwendungsfall ab. Teuer nachzurüsten ist nicht der CLI-Modus, sondern die Entkopplung des Kerns — und die ist als Architekturregel 1 verbindlich. |
| **`WINDOW_RELATIVE`-Koordinaten** | Braucht native Fenster-APIs und eine Fenster-Wiedererkennungsstrategie. Eigenes Teilprojekt. |
| **Hotkeys pro Makro** | Bringt Konfliktverwaltung mit sich, lenkt vom Kern ab. |
| **Tags** | Bräuchten Index oder Volldatei-Scan. Ordner reichen für einige Dutzend Makros. |
| **Undo/Redo, Drag-and-drop im Editor** | Umfangsdisziplin. |
| **Dateisystem-Watcher** | Änderungszeitpunkt-Prüfung beim Speichern reicht für einen seltenen Fall. |
| **Native Pakete (`jpackage`)** | Für Windows umgesetzt (§24), für Linux als `.deb` (§34). macOS bleibt außen vor. |
| **Wayland-Unterstützung** | Siehe Abschnitt 2. |
| **Sichern/Wiederherstellen der Zwischenablage als Garantie** | Wird versucht, aber nicht zugesichert. |

---

## 20. Offene Fragen

1. **Paketname und Projektname im Code.** Vorschlag `org.repeato` — vom Nutzer zu
   bestätigen.
2. **Lizenz.** MIT, entschieden am 2026-09-08 im Hinblick auf eine spätere
   Veröffentlichung auf GitHub — permissiv, kompatibel mit den verwendeten
   Abhängigkeiten (Jackson/FlatLaf: Apache-2.0, Logback: EPL/LGPL,
   JNativeHook: LGPL-3.0). Siehe `LICENSE` im Projektwurzelverzeichnis.
3. **Verhalten, wenn der Nutzer während der Wiedergabe selbst die Maus bewegt.** MVP: das
   Makro läuft stur weiter. Ob ein automatischer Abbruch bei erkannter Nutzerbewegung
   sinnvoll wäre, hängt an der Echo-Unterdrückung und ist erst nach ersten Praxiserfahrungen
   zu entscheiden.
   **Entschieden (2026-12-14), nach Praxiserfahrung: kein automatischer Abbruch.** Eine
   Mausbewegung des Nutzers bricht das Makro nicht ab; abgebrochen wird ausschließlich über
   Stopp-Hotkey/Not-Aus. Das bisherige Verhalten bleibt also bestehen, im Code ändert sich
   nichts.
4. **Genaue Versionen der Abhängigkeiten** bei der Umsetzung gegen aktuelle Releases prüfen
   — insbesondere JNativeHook, das seit Längerem keine großen Releases hatte.

---

## 21. Future Features

Keine Zusagen, nur die Richtung.

### Roadmap: Bedienelemente erkennen (Stand 2026-12-18)

Ziel ist, dass ein Makro Bedienelemente wiederfindet, statt blind auf Koordinaten zu klicken.
Gesucht wird in einer Rückfallkette **Selektor → Bild → Koordinaten**: Die Koordinaten bleiben
als letzte Stufe erhalten, bestehende Makros laufen also unverändert weiter. Jede Stufe
bekommt einen eigenen Plan und eine eigene Freigabe.

1. **AT-SPI-Spike (S20, §35)** — Machbarkeit klären: Lassen sich Elemente in Firefox über
   die Linux-Barrierefreiheits-Schnittstelle aus Java finden und auslösen?
2. **`CLICK_ELEMENT`** — Klick auf ein per Selektor beschriebenes Element, mit den
   Koordinaten als Rückfall. Die Aufnahme speichert den Selektor des geklickten Elements
   automatisch mit.
3. **Element-Picker und Selektor-Editor** im Schritt-Editor.
4. **Bilderkennung** (`CLICK_IMAGE`, `WAIT_FOR_IMAGE`) als mittlere Stufe, in reinem Java.
   Die Klick-Screenshots aus §11 sind die Referenzbilder.
5. **Wayland-Unterstützung** — Eingaben, Bildschirmfotos und globale Hotkeys über die
   xdg-desktop-portals bzw. `/dev/uinput` (siehe „Natives Linux-Backend“ unten). Erst hier
   Wechsel auf JDK 25, damit native Aufrufe über die Foreign Function & Memory API statt
   über JNA laufen.
6. **Variablen und Datenquellen, `IF`/`LOOP`, Lauf-Historie** (siehe unten).

Die Punkte darunter bleiben als weitere Ideen stehen; wo sie in der Roadmap aufgehen, ist das
vermerkt.

### Nahe dran

- ~~**Native Pakete für Linux (`.deb`/AppImage)** via `jpackage`~~ — **umgesetzt als `.deb`
  in S18, siehe §34** (Windows: §24). AppImage und `.rpm` bewusst nicht.
- **CLI-Modus** — `--play <pfad> --repeat N --speed X --dry-run`, `--list`. Macht das
  Werkzeug skriptfähig (Windows-Aufgabenplaner, cron). *Nicht headless-fähig:* `Robot`
  braucht eine grafische Sitzung.
- **Tags** zusätzlich zu Ordnern.
- **Lauf-Historie in der UI** (Roadmap Stufe 6) — was lief wann, wie oft, mit welchem Ergebnis.
- **Zwischenablage-Aktion** als eigener Typ (`PASTE`), statt nur als Rückfallebene von
  `TYPE_TEXT`.
- **Eigene Hotkeys pro Makro** inklusive Konflikterkennung.
- **Undo/Redo und Drag-and-drop im Schritt-Editor.**

### Mittelfristig

- **Makro-Verkettung** — mehrere Makros als Sequenz, oder ein Makro als Baustein in einem
  anderen (`RUN_MACRO`-Aktion). Erster echter Schritt Richtung Plattform: Bausteine statt
  linearer Skripte.
  **Teil „Makro als Baustein“ umgesetzt in S12, siehe §27.** Offen bleibt die Sequenz
  mehrerer Makros ohne Trägermakro.
- **`WINDOW_RELATIVE`-Koordinaten** — Klicks relativ zur Client-Fläche eines
  identifizierten Fensters. Löst zugleich das Seitenverhältnis-Problem aus Abschnitt 6.
- **Weitere Trigger** — Datei-Watcher, Systemereignisse.
- **Natives Linux-Backend** (Roadmap Stufe 5) über `/dev/input` (Aufnahme) und `/dev/uinput` (Wiedergabe),
  nach dem Vorbild von `ydotool`. Läuft unabhängig vom Display-Server und würde Wayland
  erschließen. Braucht Rechte-Einrichtung: Nutzer in Gruppe `input`, udev-Regel für
  `/dev/uinput`. Passt ohne Kernumbau hinter die `InputSource`/`InputSink`-Schnittstellen.

### Die eigentliche Zukunftsmusik

- **OCR und Bilderkennung** (Bilderkennung: Roadmap Stufe 4) — die Klick-Screenshots aus Abschnitt 11 sind bereits die
  Referenzbilder dafür.
- **`WAIT_FOR_IMAGE` / `WAIT_FOR_TEXT`** (`WAIT_FOR_IMAGE`: Roadmap Stufe 4) als Aktionstypen — damit erst wird echte
  Fehlererkennung möglich („warte, bis der Speichern-Dialog erscheint; brich ab, wenn er
  nach 10 s nicht da ist").
- **Bedingungslogik** (Roadmap Stufe 6) — `IF`, `LOOP` als Aktionstypen. Die offene Aktions-Registry ist
  genau dafür gebaut.
- **Variablen und Datenquellen** (Roadmap Stufe 6) — Platzhalter im Makro (`"text": "{{rechnungsnummer}}"`),
  gefüttert aus CSV oder Zwischenablage; ein Makro läuft über 200 Datenzeilen. Der Schritt
  vom Makro zum Prozess. `TYPE_TEXT` ist der Anker, an dem das andockt.

---

## 22. Empfohlene Umsetzungsreihenfolge

1. **Toolchain einrichten** — Temurin JDK 21 und Maven installieren, Maven-Projekt anlegen,
   Abhängigkeiten einbinden, leerer Testlauf.
2. **Datenmodell + JSON** — Aktionstypen, Kopfdaten, polymorphe Serialisierung, Tests für
   den Rundlauf. Das ist das Fundament, an dem alles hängt.
3. **Koordinaten-Umrechnung** mit Tests — vor allem, weil sie sonst später schwer zu
   debuggen ist.
4. **Compactor** mit Tests gegen handgeschriebene `RawEvent`-Folgen. Die aufwendigste reine
   Logik im Projekt und die mit dem größten Testwert.
5. **Player gegen die `InputSink`-Attrappe** mit Tests — inklusive Cleanup, Abbruch,
   Wiederholungen, Geschwindigkeit.
6. **`Robot`-Backend** anschließen → erste echte Wiedergabe eines von Hand geschriebenen
   JSON. **Erster Punkt, an dem der Nutzer manuell abnehmen muss.**
7. **JNativeHook-Backend** + Recorder → erste echte Aufnahme.
8. **Store** und Verzeichnisstruktur.
9. **UI** — Baum, Schrittliste, Werkzeugleiste, Tray.
10. **Hotkeys** inklusive Echo-Unterdrückung und Selbstfilterung.
11. **Klick-Screenshots.**
12. **Editor-Funktionen.**
13. **Zeitplan, Vorwarnfenster, Autostart.**
14. **Einstellungen, Logging, Hinweistext.**
15. **Manuelle Abnahmeliste** durchgehen.

Schritte 2–5 laufen vollständig auf der Wayland-Entwicklungsmaschine. Ab Schritt 6 braucht
es Windows oder eine Linux-Xorg-Sitzung.

---

## 23. UI-Erweiterung: Menü, Ansichtsmodus, Speicherort (S10)

Nachtrag vom 09.09.2026, nach Abschluss aller 10 MVP-Slices — Nutzerwunsch nach drei
UI-Verbesserungen, die in §14 so nicht vorgesehen waren.

**Menüreihenfolge:** Einstellungen, Zeitplan, Ansicht (vorher: Ansicht, Zeitplan,
Einstellungen). Das Menü „Zeitplan" enthält Autostart/Tray sowie (seit §26, UI-Redesign)
zusätzlich den Zugang zum globalen `ScheduleOverviewDialog` — die hier ursprünglich
festgehaltene bewusste Auslassung eines globalen Zeitplan-Übersichtsfensters wurde in §26
bewusst aufgehoben. Zeitpläne lassen sich weiterhin zusätzlich pro Makro über das
Kontextmenü im Baum verwalten (`ScheduleDialog`).

**Kompakt-Modus** (Menü „Ansicht" → „Kompakter Modus", `JCheckBoxMenuItem` analog zum
Theme-Umschalter): reduziert das Fenster auf **nur** Aufnahme/Stopp/Wiedergabe. Ausgeblendet
werden Makrobaum, Schrittliste samt Schritt-Editor-Werkzeugleiste, Statuszeile sowie in der
Werkzeugleiste Pause, Geschwindigkeit, Wiederholungen/Endlos, Dry-Run und
Screenshots-Checkbox. Das Fenster schrumpft dabei (`pack()`) auf eine schmale Leiste und
stellt beim Zurückschalten die vorherige Fenstergröße wieder her. Der Zustand wird in
`settings.compactMode` persistiert (Feld analog `theme`) und beim Start sofort angewendet.

**Makro-Speicherort:** Das bestehende Textfeld im Einstellungen-Dialog bekommt einen
„Durchsuchen…“-Button (`JFileChooser`, `DIRECTORIES_ONLY`). Das Verhalten bleibt wie in §15
dokumentiert — der neue Pfad wirkt **erst nach Neustart**, vorhandene Makrodateien werden
**nicht** automatisch verschoben. Bewusste Entscheidung: automatisches Verschieben hätte
Randfälle (Zielordner nicht leer, Berechtigungen, laufende Aufnahme/Wiedergabe) geöffnet, die
der geringe Zusatznutzen nicht rechtfertigt.

---

## 24. Native Windows-Paketierung mit `jpackage` (umgesetzt, S11, 2026-09-12)

Nachtrag vom 09.09.2026 — Nutzerwunsch: Repeato ohne Umweg über IDE/`java -jar` starten
können. Das ist eine bewusste Abweichung von §19/§21: dort stand „Native Pakete (`jpackage`)
— erst wenn v1 stabil ist“. Mit MVP + S10 durch die manuelle Abnahme galt dieser Zeitpunkt
als erreicht; §19 und §21 sind entsprechend nachgezogen.

**Umgesetzt am 2026-09-12** (S11, siehe `docs/PROGRESS.md`) — mit zwei Abweichungen von der
ursprünglichen Planung unten in diesem Abschnitt, statt im Code versteckt.

### Ziel

Ein doppelklickbarer Windows-Installer (`.msi`, ersatzweise `.exe`), der eine gebündelte
Java-Runtime mitbringt — der Nutzer braucht kein separat installiertes JDK/JRE mehr,
bekommt einen Startmenü-Eintrag und eine Deinstallationsmöglichkeit über
„Programme und Features“.

### Warum `jpackage` und nicht Alternativen

`jpackage` ist seit JDK 14 Teil des JDK selbst (Temurin 21 ist auf beiden Maschinen
vorhanden, Abschnitt „Entwicklungsumgebung“ in `CLAUDE.md`) — keine zusätzliche
Werkzeugkette wie Launch4j oder Install4j nötig, die separat gepflegt werden müsste. Nachteil
gegenüber diesen: kein eigenes UI für den Installer-Assistenten über WiX' Bordmittel hinaus,
aber das ist für ein Ein-Personen-Tool ausreichend.

### Kritische Randbedingung: Plattform-Bindung des Build-Schritts

**`jpackage` paketiert immer für das Betriebssystem, auf dem es ausgeführt wird — es
cross-kompiliert nicht.** Der Windows-Installer muss also **auf der Windows-Maschine**
gebaut werden, nicht auf der Wayland-Entwicklungsmaschine. Das ist keine Einschränkung
gegenüber dem Status quo: Windows ist ohnehin die primäre Zielplattform, auf der der Nutzer
bereits manuell testet (`CLAUDE.md`, Abschnitt „Entwicklungsumgebung“). Eine Linux-Paketierung
(`.deb`/AppImage) bliebe technisch genauso möglich, ist aber **nicht Ziel dieses Abschnitts**
— sie steht weiterhin unter „Nahe dran“ in §21, falls später gewünscht.

### Voraussetzungen auf der Windows-Maschine

- Temurin JDK 21 (vorhanden) — `jpackage` ist darin enthalten, keine separate Installation.
- **WiX Toolset v3** — wird von `jpackage` sowohl für `--type msi` als auch für
  `--type exe` vorausgesetzt (Korrektur gegenüber der ursprünglichen Annahme unten: `exe` ist
  **nicht** Inno-Setup-basiert, sondern ein WiX-Burn-Bootstrapper, der die MSI kapselt —
  dieselbe Toolchain, kein separates Werkzeug). Ohne WiX bleibt nur `--type app-image` (kein
  Installer, nur ein startbarer Ordner). Auf der Windows-Maschine bereits vorhanden
  (WiX Toolset v3.14, via `winget install --id WiXToolset.WiXToolset`), `candle.exe`/
  `light.exe` liegen unter `C:\Program Files (x86)\WiX Toolset v3.14\bin` und müssen der
  `PATH`-Variable der jeweiligen Shell hinzugefügt werden, bevor `jpackage` läuft.

### Umsetzung

- Das bestehende Fat-JAR (`maven-shade-plugin`, `mvn package`) bleibt unverändert bestehen —
  es ist weiterhin der Weg für Entwickler und für Linux/Xorg.
- **Abweichung von der Planung:** Statt eines `dist-windows`-Maven-Profils mit
  `org.panteleyev:jpackage-maven-plugin` wird `jpackage` direkt über die Kommandozeile
  aufgerufen, mit `--input target --main-jar repeato-0.1.0-SNAPSHOT.jar` gegen das bereits
  gebaute Fat-JAR. Grund: Für einen einzelnen manuell angestoßenen Build auf der
  Windows-Maschine bringt das zusätzliche Plugin keinen Gewinn gegenüber einem direkten
  Aufruf; die Architektur-Invariante bleibt trotzdem gewahrt, weil `mvn test`/`mvn package`
  auf der Linux-Entwicklungsmaschine unverändert ohne WiX durchlaufen — nur der zusätzliche,
  separate `jpackage`-Aufruf braucht WiX, nicht der normale Build. Genauer Befehl:

  ```powershell
  mvn -DskipTests package
  $env:PATH = "C:\Program Files (x86)\WiX Toolset v3.14\bin;$env:PATH"
  jpackage --type exe --input target --main-jar repeato-0.1.0-SNAPSHOT.jar `
    --main-class org.repeato.Main --name Repeato --app-version 0.1.0 `
    --vendor "Repeato" --description "Makro-Recorder und -Player" `
    --dest target\installer --win-shortcut --win-menu --win-menu-group "Repeato" `
    --win-dir-chooser --win-per-user-install --license-file LICENSE
  ```

- Ausgabe: `target/installer/Repeato-<version>.exe` (~86 MB, gebündelte Java-Runtime
  eingeschlossen).
- **App-Icon:** ~~bewusst auf das `jpackage`-Standardicon verzichtet~~ — seit §31 gibt es ein
  eigenes Logo; der Installer bekommt es über `--icon packaging\repeato.ico` (Befehl in
  `README.md` entsprechend ergänzt).
- **Vertrieb:** Fertige Installer werden nicht ins Git-Repo committet (`target/` ist über
  `.gitignore` ausgeschlossen — Build-Artefakte gehören nicht in die Commit-Historie). Statt
  dessen als Anhang an ein GitHub Release: `gh release create v<version>
  target/installer/Repeato-<version>.exe`. Release `v0.1.0` ist so angelegt
  (https://github.com/Danielos-code/repeato/releases/tag/v0.1.0); das Repo ist
  öffentlich (Stand 2026-12-30), veröffentlichte Releases kann also jeder herunterladen.

### Bewusst nicht enthalten

| Weggelassen | Grund |
|---|---|
| **Code-Signing** | Kein Zertifikat vorhanden. Windows SmartScreen zeigt beim ersten Start eine Warnung — hinnehmbar für den Eigenbedarf, kein Vertriebsprodukt. |
| **Auto-Update-Mechanismus** | `jpackage` liefert keinen mit; ein eigener wäre deutlich mehr Aufwand als der Nutzen für ein Einzelplatz-Tool rechtfertigt. |
| **Linux-/macOS-Pakete** | Siehe oben — bleibt unter „Nahe dran“ in §21, nicht Teil dieses Abschnitts. |
| **CI-Automatisierung des Windows-Builds (CD)** | Automatischer Installer-Build/-Release bei jedem Tag bräuchte einen `windows-latest`-Runner samt WiX-Setup — Aufwand steht für ein Projekt mit seltenen Releases (privat/Familie) nicht im Verhältnis zum Nutzen. Der Nutzer baut den Installer weiterhin manuell, analog zur bestehenden manuellen Abnahme. Reines CI für die Testsuite (ohne Installer-Build) ist seit 2026-09-13 eingerichtet, siehe §25. Für das Linux-Paket seit S32 automatisiert, siehe §46. |

### Nachzuziehende Änderungen bei Umsetzung

- [x] §19, Tabelle „Bewusst nicht im MVP“: Zeile „Native Pakete (`jpackage`)“ verweist jetzt
  hierher.
- [x] §21, „Nahe dran“: Eintrag auf Linux-/macOS-Pakete eingegrenzt.
- [x] `docs/PROGRESS.md`: Slice S11 angelegt.
- [ ] Abnahmeliste-Position #32: Installer installiert und startet Repeato auf einem
  Windows-Rechner ohne separat installiertes JDK/JRE — **noch nicht rigoros geprüft**: der
  Build- und Testrechner hat selbst ein Temurin/OpenJDK 24 systemweit installiert, ein Lauf
  dort belegt also nicht zuverlässig, dass die im Installer gebündelte Runtime wirklich
  eigenständig reicht. Verifikation entweder auf einem Rechner ganz ohne Java (z. B. dem der
  Mutter, für die der Installer gedacht ist) oder mit temporär aus `PATH` entferntem Java.

**Umgesetzt am 2026-09-12** (S11) — die Abweichungen von der ursprünglichen Planung stehen
oben in diesem Abschnitt statt im Code versteckt (Workflow in `CLAUDE.md`).

---

## 25. Continuous Integration für die Testsuite (umgesetzt, 2026-09-13)

Nachtrag vom 13.09.2026 — Nutzerwunsch: Regressionen automatisch auffangen, ohne dass `mvn
test` von Hand angestoßen werden muss, plus ein ehrlicher „Tests bestehen"-Badge für die
README (Recruiter-Publikum, siehe README-Erstellung).

**Bewusst kleiner Schnitt gegenüber vollem CI/CD:** Nur die bereits automatisiert testbare
Kern-Logik läuft in CI — GitHub-Actions-Runner haben keinen Bildschirm, `Robot` und
JNativeHook liefen dort ohnehin nie (dieselbe Einschränkung wie auf der Wayland-Maschine,
`CLAUDE.md` „Entwicklungsumgebung"). Die manuelle Abnahmeliste in `PROGRESS.md` bleibt davon
unberührt — CI ersetzt sie nicht, sondern deckt exakt den Teil ab, der schon jetzt ohne
Bildschirm läuft.

- `.github/workflows/test.yml`: bei jedem Push/PR auf `master` `mvn -B test` auf
  `ubuntu-latest` mit Temurin 21 (`actions/setup-java@v4`, Maven-Dependency-Cache eingebaut).
  **Seit 2026-12-16 (§34):** `mvn -B package` statt `test`, danach
  `packaging/check-modules.sh` gegen das Fat-JAR. Ein Installer wird weiterhin nicht gebaut.
  **Seit S31 (§45):** `mvn -B verify`, damit auch PMD läuft.
- Kein Installer-Build, kein Release-Automatismus — das bleibt bewusst Handarbeit
  (Begründung siehe §24, „Bewusst nicht enthalten"). **Seit S32 (§46):** Das `.deb` und ein
  Release-Entwurf entstehen per Tag, der Windows-Installer bleibt Handarbeit.
- README trägt seither den Live-Badge
  `https://github.com/Danielos-code/repeato/actions/workflows/test.yml/badge.svg`.

---

## 26. UI-Redesign nach Mockups (S-UI, ab 2026-09-13)

Nachtrag vom 13.09.2026 — Nutzer hat Mockups (`docs/design/repeato-mockups.dc.html`, 8 Screens 1a–1h)
für einen neuen visuellen Look vorgelegt. Ziel ist die **optische** Umsetzung der bestehenden
Funktionalität, kein neues Feature-Set — mit vier ausdrücklich mit dem Nutzer geklärten
Ausnahmen, die über reine Optik hinausgehen:

1. **Fensterrahmen bleibt nativ — außer im Kompakt-Modus.** Die macOS-artigen Ampelpunkte in
   den Mockups werden nicht nachgebaut — native Windows-Titelleiste und -Fensterverwaltung
   (Verschieben, Snap) bleiben für das Hauptfenster erhalten, nur der Fensterinhalt wird neu
   gestaltet. **Ausnahme (S-UI6, geklärt 2026-09-15):** Der Kompakt-Modus (Mockup 1g) wird
   mockup-treu als eigenes undekoriertes, abgerundetes schwebendes Fenster gebaut statt als
   geschrumpftes Hauptfenster — Details im S-UI6-Abschnitt unten.
2. **Schritt-Editor bleibt Dialog.** Mockup 1h zeigt ihn als eingebettetes Seitenpanel; das
   wird nicht übernommen, um MainFrame nicht strukturell umzubauen — `ActionEditDialog` bleibt
   ein Dialog, nur optisch angeglichen.
3. **Wiedergabe-Fortschritt ohne Kern-Änderung.** Mockup 1b zeigt Live-Schritt-Hervorhebung,
   Fortschrittsbalken und Restzeit-Schätzung während der Wiedergabe. Das würde einen
   Fortschritts-Listener im Player-Kern voraussetzen (den es heute nicht gibt — der Player
   liefert erst am Ende ein `PlaybackResult`). Bewusst **nicht** umgesetzt: nur der neue Look
   für die bereits vorhandenen Infos (Status, Durchlauf-Zähler, Pause/Not-Aus), ohne
   Live-Hervorhebung und ohne Restzeit. Kann später als eigenständiges Feature nachgezogen
   werden, wenn Fortschritts-Tracking gebraucht wird.

**Bewusste Korrektur von §23:** Mockup 1e zeigt eine Zeitplan-Übersicht über alle Makros
hinweg. Das steht im Widerspruch zur bisherigen bewussten Auslassung in §23 („kein globales
Zeitplan-Übersichtsfenster über alle Makros“) — der Nutzer hat sich hier **bewusst für die
Funktionserweiterung** entschieden. §23 gilt damit als überholt: Es gibt jetzt zusätzlich zur
bestehenden Pro-Makro-Verwaltung (`ScheduleDialog`, weiterhin über das Baum-Kontextmenü
erreichbar) ein globales `ScheduleOverviewDialog`, erreichbar über das Zeitplan-Menü. Dafür
bekommt `ScheduleEntry` zwei neue Felder: `active` (Default `true`, vom Scheduler beim
Auslösen respektiert) und `lastRunAt` (vom Scheduler nach jedem ausgelösten Lauf
geschrieben).

**Design-Fundament:** Die App nutzt bislang reines FlatLaf-Core ohne jegliches Custom-Styling.
Neue Pakete `org.repeato.ui.theme` (`RepeatoTheme` — Farb-/Radius-Konstanten aus dem
Mockup-CSS, `apply(boolean dark)` für Hell/Dunkel) und `org.repeato.ui.widgets`
(`ToggleSwitch`, `SegmentedControl`, `Badge` — Bausteine, die FlatLaf nicht mitbringt) bilden
die Grundlage für alle Screens. Schriftart bleibt Segoe UI (FlatLaf-Windows-Standard), für
Monospace-Stellen (Koordinaten, Dauern, Hotkeys) wird Consolas verwendet.

**Bekannte Grenze:** Das Tray-Kontextmenü (`TrayIconController`, AWT `TrayIcon`/`PopupMenu`)
ist natives OS-Chrome und lässt sich mit Swing/FlatLaf nicht umstylen — bleibt bewusst bei der
Windows-Standard-Optik.

Umsetzung in Slices S-UI0…S-UI8, Details und Datei-Zuordnung siehe Plan-Datei der Session
(`~/.claude/plans/cryptic-juggling-lampson.md`) bzw. `PROGRESS.md`.

### S-UI3: Aufnahme-Leiste und Countdown-Overlay (umgesetzt 2026-09-14)

Aufnahme- und Startzustand standen bis hierher nur in der Statuszeile des Hauptfensters — also
genau dann unsichtbar, wenn sie gebraucht werden: sobald der Fokus in der aufgezeichneten
Anwendung liegt oder das Fenster im Tray hängt. Mockup 1c ersetzt das durch eine schwebende
Leiste, Mockup 1d durch eine Countdown-Karte; das bestehende Vorwarnfenster für geplante Läufe
(§13) bekommt das Kartenlayout aus 1d rechts.

Vier Abweichungen von den Mockups, mit dem Nutzer geklärt:

| Mockup zeigt | Entscheidung | Grund |
|---|---|---|
| „Pause" in der Aufnahme-Leiste | **weggelassen** | Eine Aufnahme-Pause gibt es weder im `Recorder` noch in §8 — das wäre neue Funktionalität, und §26 ist ausdrücklich „nur Optik". Kann später als eigenes Feature nachgezogen werden. |
| „9 Schritte erfasst" | **nur Laufzeit `00:14`** | Während der Aufnahme liegen nur Rohereignisse vor; die Schrittzahl entsteht erst beim Verdichten im `Compactor` nach dem Stoppen (§8). Eine Live-Näherung wäre eine Zahl, die sich beim Speichern noch einmal ändert. |
| „Aufnahme verwerfen?" | **umgesetzt**, ausgelöst über einen neuen „Verwerfen"-Knopf in der Leiste | Bisher gab es während der Aufnahme keinen Verwerfen-Weg, und das Abbrechen des Speichern-Dialogs verwarf stillschweigend. Die Aufnahme läuft während der Rückfrage weiter, „Weiter aufnehmen" muss deshalb nichts fortsetzen. |
| „Jetzt starten" im Vorwarnfenster | **umgesetzt** | Reine UI-Abkürzung: bricht den Countdown ab und startet sofort — derselbe Pfad wie ein abgelaufener Countdown. |

Die drei schwebenden Fenster (Aufnahme-Leiste, Countdown-Karte, Vorwarnfenster) sind
**undekoriert**, wie in den Mockups. Das ist kein Widerspruch zu Punkt 1 oben — der betrifft
das Hauptfenster, das seine native Titelleiste behält. Die Schlagschatten der Mockups entfallen
(in Swing nicht sauber darstellbar), die abgerundeten Ecken laufen über Fenster-Transparenz und
fallen auf rechteckig zurück, wo die Grafikumgebung sie nicht unterstützt.

**Die Aufnahme-Leiste ist bewusst nicht fokussierbar** — sie darf der aufgezeichneten Anwendung
den Tastaturfokus nicht wegnehmen, sonst landen Tastendrücke im falschen Fenster. Die
Verwerfen-Rückfrage setzt sich dagegen selbst auf „immer im Vordergrund", weil sie sonst hinter
der aufgezeichneten Anwendung verschwände.

**Bekannte Grenze:** Klicks auf die Leiste und auf die Rückfrage landen in der laufenden
Aufnahme — der globale Hook sieht sie wie jeden anderen Klick. Das gilt heute schon für den
Stopp-Knopf in der Werkzeugleiste; die Selbstfilterung aus §8 deckt nur Tasten ab. Sauber ist
weiterhin nur der Hotkey. *(Stopp- und Verwerfen-Klick: behoben in §28, S13.)*

### S-UI4: Schritt-Editor (umgesetzt 2026-09-14)

`ActionEditDialog` optisch an Mockup 1h angeglichen — vom `JOptionPane`-Helfer zu einem
eigenständigen, weiterhin **nativ dekorierten** `JDialog` (Nutzer-Entscheidung #1, oben: die
Ampelpunkte des Mockups betreffen nur die drei schwebenden Overlays aus S-UI3, nicht die
normalen App-Dialoge). Aktionstyp/X/Y/Pause bzw. Text/Pause als beschriftete Felder,
Screenshot-Vorschau bei CLICK/DRAG (bestehendes Thumbnail aus `ActionTableModel`
wiederverwendet statt neu geladen), Fußzeile mit Speichern/Abbrechen plus einer zweiten Zeile
Duplizieren/Nach oben/Nach unten/Löschen.

Zwei Abweichungen vom Mockup:

| Mockup zeigt | Entscheidung | Grund |
|---|---|---|
| „Position neu wählen" | **weggelassen** | Bräuchte eine Bildschirm-Erfassungs-UI für eine neue Koordinate — neue Funktionalität, nicht Teil dieser Slice-Beschreibung. Koordinaten bleiben über X/Y von Hand änderbar. |
| Aktionstyp als Dropdown | **nicht editierbares Textfeld statt Dropdown-Optik** | Der Aktionstyp ist nicht umschaltbar (das wäre eine neue Funktion); ein Dropdown-Chevron auf einem nicht klickbaren Feld wäre irreführend. |

**Bewusste Funktionserweiterung, durch das Mockup veranlasst:** Duplizieren/Verschieben/
Löschen standen bisher nur als Werkzeugleisten-Knöpfe neben der Schrittliste, Mockup 1h zeigt
sie zusätzlich im Editor. `ActionTableModel.duplicate(row)` kopiert die Aktion über
`ObjectMapper.convertValue` (keine geprüfte Ausnahme, anders als der ursprünglich erwogene
Umweg über einen JSON-String) — funktioniert für jeden Aktionstyp ohne Anpassung, weil die
Aktions-Registry offen ist (Architekturregel 3). Die drei Fußzeilen-Links wirken sofort auf
die gespeicherte Aktion, unabhängig von noch ungespeicherten Formular-Änderungen — sie sind
als Kurzbefehle gedacht, nicht Teil des Speichern-Flusses.

### S-UI5: Einstellungen (umgesetzt 2026-09-15)

`SettingsDialog` war bisher ein reiner `JOptionPane`-Wrapper um ein langes
`GridBagLayout`-Formular mit allen 15 Feldern in einer Spalte. Mockup 1f zeigt stattdessen ein
zweispaltiges Layout: links eine Kategorie-Navigation (Allgemein, Hotkeys, Wiedergabe,
Darstellung, Erweitert), rechts die Felder der gewählten Kategorie. Umgesetzt als
eigenständiger, weiterhin nativ dekorierter `JDialog` nach dem Strukturmuster von
`ActionEditDialog` (S-UI4) statt des `JOptionPane`-Wrappers.

Das Mockup selbst legt die Zuordnung der 15 Felder auf die fünf Kategorien nicht fest (es
zeigt nur einen statischen Screenshot mit „Allgemein" aktiv und allen Feldgruppen sichtbar).
Gewählte Aufteilung: **Allgemein** — Speicherort der Makros, Koordinatenmodus; **Hotkeys** —
die drei Hotkey-Felder; **Wiedergabe** — Wiederholungspause, Delay-Kappung, beide
Countdown-Dauern, Tippintervall; **Darstellung** — Theme, Kompakt-Modus; **Erweitert** —
Klick-Screenshots (an/aus + Ausschnittmaße), Maus-Abtastschwellen.

Drei Abweichungen vom Mockup, mit dem Nutzer geklärt:

| Mockup zeigt | Entscheidung | Grund |
|---|---|---|
| Theme-Schalter „Hell / Dunkel / System" (3-fach) | **Nur Hell/Dunkel** (`SegmentedControl`, 2 Optionen) | „System" bräuchte OS-Theme-Erkennung — neue Funktionalität, nicht Teil dieser Slice. |
| Schalter „Beim Schließen im Tray behalten" | **Weggelassen** | Verhalten ist fest verdrahtet (Fenster schließen ≠ Beenden, immer aktiv). Ein Schalter für eine nicht vorhandene Konfigurierbarkeit wäre irreführend — analog zu „Position neu wählen" in S-UI4. |
| Koordinatenmodus-Karten „Fensterrelativ" / „Absolut" | **„Bildschirmrelativ" (`SCREEN_RELATIVE`) / „Absolut (Bildschirm)" (`ABSOLUTE`)** | `WINDOW_RELATIVE` existiert nicht — laut §6 bewusst „Future, nicht im MVP". Karten sind auf die echten zwei Modi ummünzt. |

**Bewusste Korrektur gegenüber S9:** Der bisherige Klassenkommentar von `SettingsDialog`
begründete explizit, warum Theme *nicht* im Dialog steckt („zweites Steuerelement für
denselben Wert liefe auseinander"). Mit Mockup 1f wird das aufgehoben — Theme (und neu auch
Kompakt-Modus) bekommen hier einen Platz, synchron zum bestehenden „Dunkles Thema"/„Kompakter
Modus"-Menüpunkt in „Ansicht". `MainFrame.openSettingsDialog()` merkt sich `settings.theme`/
`settings.compactMode` vor dem Öffnen, ruft nach dem Schließen bei Änderung `applyTheme(...)`/
`applyCompactMode(...)` auf und setzt die beiden `JCheckBoxMenuItem`s (jetzt Instanzfelder
statt lokaler Variablen in `buildViewMenu()`) neu — beide Steuerelemente schreiben/lesen
exakt `settings.theme`/`settings.compactMode`, kein zweiter Zustand.

**Widget-Wiederverwendung:** `SegmentedControl` (Theme), `ToggleSwitch` (Kompakt-Modus,
Klick-Screenshots, Delay-Kappung — ersetzt die bisherigen `JCheckBox`en). Für die
auswählbaren Koordinatenmodus-Karten gibt es kein bestehendes Widget (`CardPanel` hat keinen
Selektionszustand, `fill`/`borderColor` sind `final`) — zwei dialog-lokale `JPanel`s mit
eigenem `paintComponent` (blauer Rahmen + Tönung wenn ausgewählt) übernehmen das, ebenso die
Kategorie-Navigation links (`NavRow`, dieselbe Technik). Kein neues Widget in `ui/widgets`,
da nur hier gebraucht.

**Layout-Falle beim Umsetzen:** Ein einfaches `JPanel` hat standardmäßig eine unbegrenzte
`maximumSize`. Da die Kategorie-Inhalte über `CardLayout` geschaltet werden und `CardLayout`
den sichtbaren Karteireiter immer auf die Größe der **größten** Karte streckt, verschluckte
ohne Gegenmaßnahme ausgerechnet die erste Zeile der kürzesten Kategorie („Allgemein") den
gesamten Höhenüberschuss zur längsten („Wiedergabe") — sichtbar als ein auf ein Vielfaches
aufgeblähtes Eingabefeld. Behoben, indem jede über die neue Hilfsmethode `addColumn(...)`
eingefügte Zeile ihre `maximumSize`-Höhe auf die eigene `preferredSize`-Höhe gedeckelt bekommt
(Breite bleibt `MAX_VALUE`, damit z. B. `switchRow`s Glue-Trick zum Rechtsbündigen weiter
funktioniert).

**Validierung beim Speichern, kleine Korrektur:** Bisher schloss der Dialog bei ungültiger
Hotkey-Eingabe trotz Warnung kommentarlos (`JOptionPane.showConfirmDialog` lieferte `false`,
Eingabe verloren). Als echter `JDialog` bleibt er jetzt bei ungültiger Eingabe offen (Warnung
zeigen, nicht schließen).

**Selbstprüfung:** Auf der Xorg-Entwicklungssitzung per Screenshot gegen Mockup 1f geprüft
(alle fünf Kategorien, Hell-Theme) — Layout, Kategorie-Navigation, Koordinatenmodus-Karten,
Toggles und Segmented-Control entsprechen dem Mockup. Ein automatisierter Dunkel-Theme-
Screenshot über einen Wegwerf-Testharness scheiterte an einem Rendering-Artefakt dieser
X11/GTK-Umgebung (reproduzierbar auch mit einem hartcodierten Testfenster ganz ohne Bezug zu
`SettingsDialog` — vermutlich ein Compositor-/Fenstermanager-Effekt bei dunkel dekorierten
Fenstern, nicht im Code begründet); die Dunkel-Darstellung ist deshalb wie gehabt nur manuell
zu bestätigen (`docs/plan.md` §18).

### S-UI6: Kompakt-Modus + Tray (umgesetzt 2026-09-15)

Mockup 1g (Artboard-Label „Kompakt-Modus (dunkel) · Tray-Menü") zeigt den Kompakt-Modus nicht
als geschrumpftes Hauptfenster, sondern als schwebende, abgerundete, undekorierte Karte —
optisch wie die Aufnahme-Leiste aus S-UI3 (`RecordingBar`), nur dauerhaft statt temporär.
Bisher schrumpfte `MainFrame` per `setVisible(false)` auf `splitPane`/`statusLabel`/
`extraControlsPanel` + `pack()`, blieb aber ein natives, dekoriertes Fenster mit Menüleiste.

**Mit dem Nutzer geklärt — vierte Ausnahme zu Punkt 1 oben:** Der Kompakt-Modus wird
mockup-treu als eigenes schwebendes `JWindow` (`CompactBar`) gebaut, nicht als Restyling des
geschrumpften Hauptfensters. Konsequenz: **Solange Kompakt-Modus aktiv ist, sind Menüleiste
und „Einstellungen" nicht erreichbar** — man muss erst über den Erweitern-Knopf („⤢") zurück
ins Vollfenster. Das ist eine echte Verhaltensänderung gegenüber vorher (die Menüleiste blieb
bisher im Kompakt-Modus sichtbar), aber bewusstes Ergebnis der gewählten Architektur — alle
drei Aktionen (Aufnahme/Wiedergabe/Stopp) und die globalen Hotkeys bleiben uneingeschränkt
nutzbar.

Vier Abweichungen vom Mockup, mit dem Nutzer geklärt:

| Mockup zeigt | Entscheidung | Grund |
|---|---|---|
| Dropdown „Rechnungen exportieren ⌄" (Makro wechseln) | **Statisches Label, kein Dropdown, kein Chevron** | Makro wechseln bräuchte den Baum, der im Kompakt-Modus nicht existiert — neue Funktion, nicht Teil dieser Slice. Chevron auf nicht-klickbarem Feld wäre irreführend (gleiche Begründung wie beim Aktionstyp-Feld in S-UI4). |
| Statuszeile „nächster Lauf 07:30" | **Weggelassen** | Bräuchte eine Scheduler-Abfrage nach dem nächsten Lauf für das aktuell geladene Makro — Gegenstand von S-UI7 (Zeitplan-Übersicht), wird dort einheitlich gebaut statt hier vorgezogen. |
| Nur „Abspielen"-Knopf + ein kleines Icon | **Alle drei bestehenden Aktionen** (Aufnahme/Wiedergabe/Stopp) bleiben als Knöpfe erhalten | Kompakt-Modus darf keine Funktion verlieren. |
| Nur dunkle Variante gezeigt | **Folgt dem aktuellen App-Theme (hell/dunkel)** statt der fixen `RepeatoTheme.OVERLAY_*`-Palette | Anders als die S-UI3-Overlays (schweben über fremden Programmen, deshalb bewusst theme-unabhängig dunkel) **ersetzt** der Kompakt-Modus die primäre App-Oberfläche — er folgt deshalb `RepeatoTheme.surface()`/`textPrimary()`/`divider()`. |

**Wiederverwendung statt Neubau:** Die Aktionsreihe in `CompactBar` sind die echten
`recordButton`/`playButton`/`stopButton`-Instanzen aus `MainFrame`, per Swing-Reparenting
(`Container.add(vorhandeneKomponente)`) aus dem `mainToolBar` ausgehängt und in die Karte
gehängt — keine neuen Button-Instanzen, keine doppelte Enable/Disable-Buchführung (die ist an
über zehn Stellen in `MainFrame` verteilt). Beim Verlassen des Kompakt-Modus wandern sie in
derselben Reihenfolge zurück in `mainToolBar` (Feldname bewusst nicht `toolBar` — verdeckte
sonst die gleichnamige lokale Variable in `buildStepEditorToolBar()`). Die
Wiederholungs-Statuszeile („N× Wiederholungen"/
„endlos") nutzt eine neue, TDD-gebaute Hilfsklasse `CompactStatusText` (Pendant zu
`DurationText`/`ScheduleText`) — automatisiert getestet, da reine Formatierung.

**Vereinfachung als Nebeneffekt:** Da `MainFrame` im Kompakt-Modus jetzt komplett versteckt
wird statt zu schrumpfen, entfällt der bisherige `expandedSize`/`pack()`/`setSize()`-Mechanismus
ersatzlos. Eine neue öffentliche Methode `MainFrame.openPrimaryWindow()` bündelt die
Entscheidung „Kompakt-Karte oder Vollfenster zeigen" für die beiden Aufrufer, die das
brauchen: den Programmstart (`Main.java`, ersetzt das bisherige `frame.setVisible(true)`) und
den Tray-„Öffnen"-Menüpunkt (`TrayIconController.install` bekommt dafür einen `Runnable
onOpen`-Parameter statt direkt eine `Frame`-Referenz zu halten).

**Tray-Grenze weiterhin dokumentiert, keine Änderung nötig:** `TrayIconController` bleibt
natives AWT-Chrome (`SystemTray`/`TrayIcon`/`PopupMenu`) und lässt sich nicht restylen (siehe
„Bekannte Grenze" oben) — für S-UI6 wurde hier nur die Callback-Verdrahtung angepasst, keine
Optik geändert.

**Nachtrag (noch am 2026-09-15, nach Nutzer-Rückmeldung):** Ein undekoriertes Fenster hat
keine native Titelleiste zum Verschieben — ohne Gegenmaßnahme wäre die Karte für immer an
ihrer Anfangsposition festgenagelt, was besonders bei mehreren Monitoren oder wenn sie ein
anderes Fenster verdeckt, unbrauchbar wäre. `CompactBar.makeDraggable(Component)` fängt
`mousePressed`/`mouseDragged` auf der Kopfzeile (Titel-Label und der leere Rest der
Kopfzeile, nicht der Erweitern-Knopf) ab und verschiebt das Fenster per `setLocation(...)`
um die Differenz zur Ausgangsposition — das übliche Rezept für ziehbare undekorierte
Swing-Fenster. Per Robot-Harness verifiziert (synthetische Maus-Drag-Sequenz, mehrfach
wiederholt, Zielposition stimmte exakt mit der erwarteten Verschiebung überein).

**Selbstprüfung:** Auf der Xorg-Entwicklungssitzung per Wegwerf-Testharness (Robot-Screenshot,
X11 — auf der Wayland-Maschine laut Abschnitt „Entwicklungsumgebung" nicht verlässlich)
gegen Mockup 1g geprüft, Hell- und Dunkel-Theme — Kartenlayout, Kopfzeile mit
Erweitern-Symbol, Makro-Label, Aktionsreihe und Statuszeile entsprechen dem Mockup und passen
sich sichtbar dem Theme an. Fenster-Lebenszyklus (Verstecken/Zeigen des Hauptfensters, Tray-
„Öffnen" im Kompakt-Modus, Start mit `startMinimizedToTray` + `compactMode`) ist nur manuell
in einer echten Xorg-Sitzung abnehmbar (`docs/plan.md` §18) — dafür bräuchte es den vollen
App-Start mit JNativeHook/Tray, nicht nur die isolierte Komponente.

### S-UI7: Zeitplan-Übersicht (umgesetzt 2026-09-16)

Mockup 1e zeigt eine Zeitplan-Übersicht über alle Makros hinweg — die bewusste Korrektur von
§23 weiter oben in diesem Abschnitt (Punkt „Bewusste Korrektur von §23"). Neues
`ScheduleOverviewDialog`, erreichbar über einen neuen Eintrag „Zeitplan-Übersicht…" im
„Zeitplan"-Menü (oberhalb der bestehenden Autostart-/Tray-Checkboxen). Ergänzt, ersetzt aber
nicht, die bestehende Pro-Makro-Verwaltung `ScheduleDialog` (weiterhin über das
Baum-Kontextmenü) — ein Doppelklick auf eine Zeile der Übersicht öffnet genau diesen Dialog
für das jeweilige Makro; die Übersicht selbst hat bewusst keine eigene Bearbeiten/
Löschen-Logik, um `ScheduleDialog` als einzige Stelle für Voll-CRUD zu behalten.

**Datenmodell-Erweiterung:** `ScheduleEntry` bekommt zwei neue Felder mit Feldinitialisierer
(gleiches Migrations-Muster wie `Settings` in S9 — eine alte `schedule.json` ohne diese Felder
bekommt beim Lesen automatisch Defaults):
- `active` (Standard `true`) — vom `Scheduler` respektiert: `checkEntry` bricht ganz am Anfang
  ab, wenn `!entry.active`, löst also weder `onDue` noch `onMissed` noch `onOrphaned` aus. Ein
  pausierter Eintrag wird beim Reaktivieren nicht nachgeholt, es gilt einfach der nächste
  reguläre Termin.
- `lastRunAt` (`OffsetDateTime`, `null` = noch nie gelaufen) — vom `Scheduler` im `onDue`-Zweig
  auf den geplanten Zeitpunkt (`scheduledFor`, nicht den Erkennungszeitpunkt) gesetzt und sofort
  über `scheduleStore.save(entries)` persistiert, vor dem eigentlichen `listener.onDue(...)`.
  Bewusst `OffsetDateTime` statt `ZonedDateTime` — Letzteres rundläuft über `ScheduleCodec`
  ohne die IANA-Zone (nur der Offset bleibt erhalten), ein beim Testen aufgefallener
  Jackson-Rundlauf-Unterschied zu `OffsetDateTime`; für die reine Anzeige reicht der Offset,
  `Macro.createdAt` löst dasselbe Problem seit S1 genauso.

**Neue Formatierungshelfer in `ScheduleText`** (ergänzend zu den S-UI3-Methoden, TDD):
`repeatSummary(entry)` liefert „einmalig"/„täglich"/„wöchentlich · Mo., Mi." ohne Uhrzeit-Anteil
(die Übersicht zeigt Uhrzeit bereits in eigenen Spalten). `relativeDate(target, now)` liefert
„heute"/„gestern"/„morgen" bei Tagesdifferenz -1/0/+1, sonst „{Wochentag-Kürzel} dd.MM."
innerhalb der laufenden Kalenderwoche (Montag–Sonntag um `now`), sonst nur „dd.MM." — deckt die
drei Mockup-Beispiele ab.

**`ScheduleOverviewTableModel`** (neu, automatisiert testbar): fünf Spalten `Makro |
Wiederholung | Nächster Lauf | Letzter Lauf | Aktiv` über alle Einträge aller Makros, anders
als `ScheduleTableModel` (ein Makro je Dialog). Makro-Anzeigename kommt aus
`Store.baseName(...)` statt der Makro-Beschreibung — dieselbe Bezeichnung wie im Baum, ohne
jede Makrodatei nur für den Namen laden zu müssen. Spalte „Aktiv" ist editierbar
(`Boolean`-Spaltenklasse), `setValueAt` mutiert `entry.active` direkt; Persistenz übernimmt der
Dialog (Modell mutiert, Dialog speichert — gleiches Trennungsmuster wie `ScheduleTableModel`/
`ScheduleDialog`).

**`ScheduleOverviewDialog`** (neu, nur manuell abnehmbar): eigenständiger, nativ dekorierter
`JDialog` nach dem Strukturmuster von `SettingsDialog`/`ActionEditDialog`. Kopfzeile mit
Anzahl **eindeutiger** `macroPath`-Werte („N geplante Makros") und einem „Mit Windows
starten"-`ToggleSwitch`; Tabelle mit grau ausgeblendeten Zeilen für pausierte Einträge
(eigener `TableCellRenderer`, Vordergrundfarbe nach `entry.active`) und `ToggleSwitch` statt
Standard-Checkbox in der „Aktiv"-Spalte (eigener `TableCellRenderer`/`TableCellEditor`); unten
eine „Neuer Zeitplan"-Leiste (Makro-Auswahl, `SegmentedControl` einmalig/täglich/wöchentlich,
Stunde/Minute-Spinner, „Hinzufügen"-Knopf im Akzent-Stil).

Zwei Abweichungen vom Mockup, mit Begründung:

| Mockup zeigt | Entscheidung | Grund |
|---|---|---|
| Zusätzlicher „Makro planen"-Knopf oben rechts neben dem Toggle | **Weggelassen** | Die untere „Neuer Zeitplan"-Leiste deckt exakt dieselbe Aktion vollständig ab (Makro + Typ + Zeit + Hinzufügen) — ein zweiter Einstiegspunkt für dieselbe Aktion wäre reine Redundanz. |
| „Wöchentlich" in der unteren Leiste legt direkt mit Zeit aus der Leiste an | Bei „wöchentlich" öffnet „Hinzufügen" stattdessen den bestehenden `ScheduleEntryEditDialog` (mit vorbelegtem Makro) | Die kompakte Leiste hat keinen Platz für eine Wochentage-Auswahl; `ScheduleEntryEditDialog` deckt das schon vollständig ab (Uhrzeit + Wochentage) — kein Grund, das nachzubauen. Bei „einmalig"/„täglich" legt „Hinzufügen" den Eintrag direkt aus der Leiste an (bei „einmalig" mit dem heutigen Datum als Default, mangels Datumsfeld in der Leiste — nachträglich über Doppelklick → `ScheduleDialog` → „Bearbeiten…" änderbar). |

**„Mit Windows starten"-Toggle:** `MainFrame.onAutostartToggled` wurde in eine
wiederverwendbare Methode `applyAutostart(boolean enable): boolean` extrahiert
(Erfolg/Fehlschlag als Rückgabewert statt direkter `JCheckBoxMenuItem`-Kopplung), die sowohl
der bestehende Menüpunkt als auch der neue Schalter im Übersicht-Dialog aufrufen — beide
bleiben danach synchron (gleiches Sync-Muster wie Theme/Kompakt-Modus zwischen Menü und
`SettingsDialog`, S-UI5).

**Bewusst nicht Teil dieser Slice:** der volle Tray-Kontextmenü-Ausbau aus Mockup 1g
(„Zuletzt abspielen", „Zeitplan pausieren" als globaler Schalter, „Einstellungen" im Menü) —
das ist Mockup-1g/S-UI6-Scope, und ein globaler „alle Zeitpläne pausieren"-Schalter ist eine
andere Funktion als das neue Pro-Eintrag-`active`-Feld hier. Ebenfalls nicht enthalten: Live-
Aktualisierung der Tabelle während der Dialog offen bleibt, wenn der `Scheduler` im
Hintergrund tickt — der Dialog liest einmalig beim Öffnen (und nach jeder eigenen Änderung
neu), wie `ScheduleDialog` es für den Pro-Makro-Fall auch tut.

**Selbstprüfung:** Auf der Xorg-Entwicklungssitzung per Wegwerf-Testharness (Robot-Screenshot)
gegen Mockup 1e geprüft, Hell- und Dunkel-Theme — Kopfzeile, Tabellenlayout, graue
Inaktiv-Zeile, Toggle-Optik und „Neuer Zeitplan"-Leiste entsprechen dem Mockup und folgen dem
Theme. Dabei einen Anzeigefehler gefunden und behoben: „Letzter Lauf" zeigte anfangs volle
Sekunden-/Nanosekunden-Präzision (`ZonedDateTime.toLocalTime().toString()`) statt „HH:mm" —
jetzt über einen festen `DateTimeFormatter`, mit TDD-Testfall
(`ScheduleOverviewTableModelTest.letzterLaufRundetAufMinutenOhneSekundenAnzuzeigen`). Rest wie
alle bisherigen Swing-Slices **nur manuell verifizierbar** (`docs/plan.md` §18) —
Scheduler-Verhalten über einen Neustart hinweg, Toggle-Wirkung auf laufende Zeitplan-Ticks.

### S-UI8: Feinschliff — Abstände, Typografie, Dunkel-Theme, Zeitplan-Dialoge (umgesetzt 2026-09-17)

Letzter Punkt der S-UI-Reihe (`docs/PROGRESS.md`): „Abstände/Typografie/Dunkel-Theme über alle
Screens konsistent". Zwei Explore-Agenten haben `RepeatoTheme`, alle `ui.widgets`-Klassen und
alle in S-UI1–S-UI7 angefassten Screens gegen die Mockup-CSS-Werte
(`docs/design/repeato-mockups.dc.html`) und gegeneinander geprüft. Kein neues Feature — reine
Konsistenz- und Bugfixes an bereits vorhandener Darstellung, wie die gesamte §26-Reihe.

**Gemeinsames Abstands-/Typografie-Raster ergänzt** (`RepeatoTheme`): `dialogPadding()`/
`footerPadding()` als Border-Helfer (Muster wie `divider()`/`textPrimary()`) ersetzen die
bisher pro Dialog frei erfundenen Außen-/Fußzeilen-Paddings (`ActionEditDialog`,
`SettingsDialog`, `ScheduleOverviewDialog` glichen sich vorher in keiner der vier
Padding-Zahlen); `BUTTON_ROW_GAP=8` vereinheitlicht die Button-Reihen-Abstände (vorher 8 an
den meisten Stellen, 9 in der Zeitplan-Übersicht). Zwei benannte Überschriftgrößen
(`HEADING_SIZE=17f`, `SUBHEAD_SIZE=15f`) ersetzen die bisher drei unabhängigen Streuwerte
(`14.5f`/`15.5f`/`17f`) in `ActionEditDialog`, `ScheduledStartWindow`, `ScheduleOverviewDialog`.
**Bewusst nicht angefasst:** die vielen weiteren Caption-/Link-/Badge-Schriftgrößen
(10.5–13.5f) und die Innenpolsterung der drei schwebenden Overlay-Karten (`RecordingBar`,
`ScheduledStartWindow`, `CompactBar`) — letztere sind konzeptionell keine Dialoge, sondern
bewusst kompaktere Karten (v. a. `CompactBar`, deren ganzer Zweck Kompaktheit ist), eine
erzwungene Angleichung an `dialogPadding()` hätte sie unnötig vergrößert.

**Zwei echte Dunkel-Theme-Bugs behoben**, kein reines Stil-Drift: `SegmentedControl` (Rahmen
+ Auswahl-Füllung) und `Badge.counter()` (Standardhintergrund) nutzten fest verdrahtetes
`new Color(0,0,0,…)` statt eines theme-abhängigen Werts — auf dunklem Grund praktisch
unsichtbar bzw. falscher Kontrast. Neue `RepeatoTheme.fillSubtle()` (analog `divider()`,
schwarzer Alpha-Wert hell/weißer Alpha-Wert dunkel) an beiden Stellen eingesetzt, per
Screenshot im Dunkel-Theme als sichtbar bestätigt.

**Radius-Korrektur gegen die Mockup-Spezifikation:** `SettingsDialog.ModeCard`
(„Koordinatenmodus-Karte") malte mit `RADIUS_INPUT` (7px); das Mockup weist „category cards“
`8px` zu (= `RADIUS_BUTTON`) — korrigiert. `widgets/PillButton.java` (nutzt ebenfalls
`RADIUS_INPUT`) wurde geprüft und entspricht der Mockup-Einstufung für kleine Buttons — keine
Änderung, damit das nicht erneut aufploppt.

**Zustandsfarben konsolidiert:** Drei unabhängig erfundene Farben für „Aufnahme läuft“
(`RecordingBar` `#e2604a`, `MainFrame`-Aufnahmeknopf `#d2503c`, `TrayIconController` bisher
`#d93030`) sowie eine unbenannte Grün-Konstante für „Wiedergabe läuft“ im Tray. Neue
`RepeatoTheme.PLAYING` (Grün, theme-unabhängig wie `ACCENT`/`DANGER`) ergänzt;
`TrayIconController.State` nutzt jetzt `RepeatoTheme.RECORD_DOT`/`RepeatoTheme.PLAYING` statt
eigener Literale. `IDLE` bleibt eigenes neutrales Grau (kein Äquivalent anderswo).
`MainFrame`s `DANGER_HEX` am Aufnahmeknopf bleibt bewusst unverändert — anderes Semantikfeld
(App-weite Warnfarbe, nicht „Aufnahme läuft gerade“ der Overlays/des Trays).

**`ScheduleDialog` und `ScheduleEntryEditDialog` neu gebaut** — mit dem Nutzer geklärte
Erweiterung des ursprünglichen §26-Slice-Zuschnitts: Beide wurden in S-UI0–S-UI7 nie migriert
(reines `JOptionPane`/`GridBagLayout`, kein `RepeatoTheme`-Import) und standen dadurch direkt
neben dem neu gebauten `ScheduleOverviewDialog` (Doppelklick-Ziel bzw. „wöchentlich“-Pfad der
Übersicht) im alten Look — der auffälligste verbliebene Bruch im gesamten Redesign. Beide sind
jetzt eigenständige, nativ dekorierte `JDialog`s nach dem `ActionEditDialog`-Strukturmuster
(`RepeatoTheme`-Farben/-Abstände, `Esc` schließt wie „Abbrechen“). `ScheduleDialog` behält
seinen `ScheduleTableModel`/`JTable`-Kern unverändert und bekommt eine Fußzeile statt der
bisherigen `JToolBar` (Löschen als `DANGER`-Link wie in `ActionEditDialog`).
`ScheduleEntryEditDialog` verlässt die `JOptionPane.showConfirmDialog`-Hülle zugunsten eines
eigenständigen Dialogs mit `SegmentedControl` für die Typ-Auswahl (einmalig/täglich/
wöchentlich) statt dreier `JRadioButton`s. **Reine Chrome-Änderung:** Die statische
`ScheduleEntryEditDialog.edit(...)`-Methode liefert weiterhin exakt `Optional<ScheduleEntry>`
(Parametertyp `Component`→`Window` geändert, weil der neue Dialog einen echten Fenster-Owner
braucht — beide Aufrufer übergeben ohnehin schon ein `JDialog`, also unverändert am
Aufrufort), Erreichbarkeit (Baum-Kontextmenü, Übersicht-Doppelklick, „wöchentlich“-Pfad der
Übersicht-Leiste) und Feldverhalten (alle vier Abschnitte immer sichtbar, keine neue
bedingte Ein-/Ausblendung) bleiben identisch zum bisherigen Verhalten.

**Selbstprüfung:** Wegwerf-Testharness (`ManualUiScreenshotHarness`, nicht committet) auf der
Xorg-Entwicklungssitzung — öffnet `SettingsDialog`, `ActionEditDialog`, `ScheduleDialog` und
`ScheduleEntryEditDialog` jeweils gegen eine Temp-Store-Umgebung und schreibt einen
Robot-Screenshot. Damit erstmals in dieser Sitzung geprüft: `ActionEditDialog` (Hell **und**
Dunkel — in S-UI4 keine Bildschirmprüfung gelungen) und `SettingsDialog` im Dunkel-Theme (in
S-UI5 nur Hell geprüft, siehe dortige Notiz). Beide Lücken aus `docs/PROGRESS.md` sind damit
per Selbst-Check geschlossen; die **manuelle** Nutzer-Abnahme (`docs/plan.md` §18) bleibt
unverändert ausstehend. Tray-Icon-Farben direkt am gerenderten `BufferedImage` geprüft
(`RECORDING`/`PLAYING` liefern jetzt exakt `RepeatoTheme.RECORD_DOT`/`PLAYING`).

---

## 27. Makro-Aufruf `RUN_MACRO` (S12, ab 2026-12-14)

Erstes Feature nach dem abgeschlossenen MVP, aus §21 „Mittelfristig“ (Makro-Verkettung). Ein
Makro ruft ein anderes als Baustein auf, statt wiederkehrende Abläufe (z. B. „Login“) in jedes
Makro neu aufzunehmen. Die offene Aktions-Registry (Architekturregel 3) nimmt den neuen Typ
additiv auf.

### Mit dem Nutzer entschieden (2026-12-14)

- **Anlegen per UI:** „Makro-Aufruf einfügen…“ an der Schrittliste, Ziel aus einer Liste der
  vorhandenen Makros wählen; im Schritt-Editor ist das Ziel nachträglich änderbar. Bisher gab
  es in der UI kein „Schritt einfügen“ — dieser Knopf ist der erste.
- **Umbenennen/Verschieben zieht Verweise nicht mit.** Das Dateisystem ist die einzige Wahrheit
  (§12), es gibt keinen Index, und ungefragtes Umschreiben fremder Dateien kollidiert mit einem
  offenen Editor. Stattdessen prüft eine **Vorprüfung** vor dem Abspielen die ganze
  Aufrufkette; ist ein Verweis kaputt, startet die Wiedergabe gar nicht und nennt ihn.
- **Keine eigene Wiederholungszahl:** `RUN_MACRO` läuft immer genau einmal. Wer ein Untermakro
  mehrfach braucht, fügt den Schritt mehrfach ein.

### Dateiformat

```json
{ "type": "RUN_MACRO", "delay": 300, "macro": "Büro/Login.macro.json" }
```

`macro` ist der Pfad relativ zum Makroverzeichnis, immer mit `/` als Trenner und **mit**
Endung — exakt dieselbe Schreibweise wie `macroPath` in Zeitplänen, damit es im Projekt nur
eine Verweis-Form gibt. Kein `formatVersion`-Sprung (additiver Typ). Ältere Repeato-Versionen
kennen den Typ nicht und lehnen eine solche Datei beim Laden ab — hingenommen.

### Semantik

- Das Untermakro läuft mit **seinem eigenen** `coordinateMode` und `recordedScreens` (es wurde
  in seiner eigenen Umgebung aufgenommen), aber mit den **Wiedergabe-Optionen des Aufrufers**:
  Geschwindigkeit, Delay-Kappung, Dry-Run, Tippintervall. Wiederholungen und
  Wiederholungspause gelten nur für das Hauptmakro.
- Pause und Not-Aus greifen zwischen jeder einzelnen Aktion, auch im Untermakro. Das
  Modifier-Cleanup (§9) ist Player-weit und deckt Untermakros mit ab.
- Der Sprung zum Startpunkt vor einem Durchlauf (§9) gilt nur fürs Hauptmakro.
- Die Schrittzählung im Ergebnis zählt die Aktionen der Untermakros mit, zuzüglich des
  `RUN_MACRO`-Schritts selbst. Der Dry-Run protokolliert `RUN_MACRO <pfad>` und danach die
  Einträge des Untermakros.
- Das Hauptmakro wird im **Bearbeitungsstand** gespielt (inklusive ungespeicherter
  Änderungen), Untermakros dagegen **von der Platte** — eine ungespeicherte Änderung an einem
  anderen Makro gibt es in der UI ohnehin nicht, weil immer nur eines geöffnet ist.
  *Korrektur 2026-12-15:* Hier stand ursprünglich „wie bisher“ — tatsächlich spielte „Play“ bis
  dahin den zuletzt **gespeicherten** Stand (`currentLoaded.macro()`), ein eingefügter, nicht
  gespeicherter `RUN_MACRO`-Schritt lief also nicht mit (gefunden bei der S12-Abnahme). Mit dem
  Nutzer entschieden: „Play“ baut das Makro aus der Schrittliste, genau wie „Speichern“
  (`ActionTableModel.editedCopyOf`). Zeitplan-Läufe spielen weiterhin die Datei von der Platte.

### Vorprüfung

Vor der ersten Eingabe löst der Kern die Aufrufkette rekursiv auf und bricht mit einer klaren
Meldung ab bei: fehlendem oder unlesbarem Ziel, **Zyklus** (inklusive Selbstaufruf, Meldung mit
Kette „A → B → A“), Verschachtelungstiefe über 10, ungültigem Pfad (absolut, `..`, außerhalb des
Makroverzeichnisses, falsche Endung). Jedes Ziel wird pro Wiedergabe einmal geladen, auch bei
Wiederholungen. Scheitert die Vorprüfung, endet die Wiedergabe mit Status `ERROR` und null
Schritten, ohne dass eine einzige Eingabe gesendet wurde.

### Architektur

Der Player kennt den Store nicht (Regel 1/4): Er bekommt eine Schnittstelle `MacroResolver`
(Pfad → `Macro`), die der Store bedient. Die Vorprüfung (`MacroLinker`) ist reiner Kern und
vollständig ohne Bildschirm testbar. Die Pfadprüfung gegen Ausbruch aus dem Makroverzeichnis
sitzt im Store.

## 28. Stopp-Klick aus der Aufnahme verwerfen (S13, umgesetzt 2026-12-15)

Bugfix aus der Abnahme von S12. Wer eine Aufnahme per Mausklick beendet (Stopp in der
Aufnahme-Leiste, „■ Stopp Aufnahme“ in Werkzeugleiste oder Kompakt-Karte), bekommt diesen Klick
als letzte Aktion mitgespeichert: der globale Hook sieht das Drücken, Swing löst den Knopf aber
erst beim Loslassen aus — dann ist die Aufnahme schon beendet, das `MOUSE_UP` fehlt. Übrig
bleiben eine Mausbewegung zum Knopf und ein **`MOUSE_DOWN` ohne Gegenstück**. Beobachtet bei
allen vier Testaufnahmen am 2026-12-15 (`MOUSE_DOWN` bei y ≈ 0,09, also auf der Leiste).

Bisher als „bekannte Grenze“ hingenommen (§26, S-UI3), weil der Fehler nur am Makroende auftrat.
Seit `RUN_MACRO` (§27) steht er mitten im Ablauf: Die linke Maustaste bleibt nach dem Untermakro
gedrückt, alle folgenden Bewegungen des Hauptmakros werden zu Drags. Auch einzeln abgespielt
endet das Makro mit einem Klick auf die Stelle, an der bei der Aufnahme die Leiste lag.

### Entscheidung

Der Recorder-Kern **verwirft rückwirkend die Klick-Geste, die die Aufnahme beendet hat** —
analog zur Selbstfilterung der Steuertasten (§8, `Recorder.removeKeyDownEvents`). Verworfen
wird nur, wenn die Aufnahme **nicht per Hotkey** beendet wurde: Beim Stopp-Hotkey und beim
Not-Aus ist das letzte Mausereignis ein echtes und muss bleiben.

Verworfen wurde die Alternative, die UI dem Kern die Fensterflächen der App zu melden und Klicks
darin zu ignorieren (allgemeiner, aber mehr Kopplung UI → Kern, und Fenster bewegen sich).

### Algorithmus (`Recorder.removeTrailingClick()`, reiner Kern)

Rückwärts vom Ende der Ereignisliste:

1. `MOUSE_MOVE` überspringen (Bewegungen, die nach dem Klick noch eintrafen).
2. Ist das nächste Ereignis ein `MOUSE_UP`: merken und überspringen, danach wieder
   `MOUSE_MOVE` überspringen. Damit ist auch der Fall abgedeckt, dass das Loslassen den
   Recorder noch vor dem Abklemmen erreicht hat (Wettlauf Hook-Thread ↔ EDT).
3. Das nächste Ereignis muss ein `MOUSE_DOWN` sein (bei vorhandenem `MOUSE_UP` mit derselben
   Taste), **und es darf höchstens 2 s alt sein** (`Clock` des Recorders). Sonst wird
   **nichts** entfernt — lieber ein überzähliger Klick als ein fehlender echter Schritt.
4. Entfernt werden: dieses `MOUSE_DOWN`, alles danach, und die unmittelbar davorliegende
   Folge von `MOUSE_MOVE`s (der Weg zum Knopf). Die parallele Screenshot-Liste wird synchron
   gekürzt.

Ein reiner Mausbewegungs-Makro, das per Klick gestoppt wird, verliert so seine letzte
Bewegungsstrecke — hingenommen, der Stopp-Hotkey nimmt alles auf.

*Geändert durch §41 (S27):* Schritt 4 streicht nur noch die Bewegung nach dem letzten Stillstand
der Maus von mindestens 500 ms.

### Verdrahtung (UI, nur Übersetzung)

`MainFrame.stopRecording` bekommt die Quelle des Stopps mit. Hotkey (`toggleRecording` über
den `HotkeyDispatcher`) und Not-Aus filtern nicht; alle übrigen Wege — Stopp in der
Aufnahme-Leiste, Aufnahme-Knopf in Werkzeugleiste/Kompakt-Karte, Beenden über Tray-Menü oder
Fensterschließen — rufen nach `controlCenter.setRecorder(null)` und vor dem Auslesen der
Ereignisse `recorder.removeTrailingClick()` auf. Ein per Tastatur (Leertaste) ausgelöster
Knopf ist dadurch abgesichert, dass dann zuletzt ein Tastenereignis steht (Schritt 3 greift
nicht).

### Tests (TDD, `RecorderTest`)

Einzelnes `MOUSE_DOWN` am Ende samt Anfahrt wird entfernt; `MOUSE_DOWN` + `MOUSE_UP` am Ende
ebenso; nachlaufende Bewegungen nach dem Klick; verschiedene Tasten Down/Up → nichts entfernt;
letztes Nicht-Bewegungs-Ereignis ist eine Taste oder ein Scroll → nichts; Klick älter als 2 s →
nichts; leere Aufnahme; Screenshot-Liste bleibt index-gleich zu den Ereignissen; ein früherer
echter Klick vor der Anfahrt bleibt unangetastet. Dazu: Stummschaltung zeichnet nichts auf und lässt sich
aufheben; `MOUSE_UP` ohne aufgezeichnetes `MOUSE_DOWN` wird verworfen, auch nach
`removeTrailingClick()`.

### Bewusst nicht enthalten

- **Bereits gespeicherte Makros werden nicht repariert.** Betroffene Makros (endend auf ein
  `MOUSE_DOWN` ohne Gegenstück) lassen sich im Schritt-Editor bereinigen: die letzten beiden
  Schritte löschen.
- **Kein Player-seitiges Aufräumen nach Untermakros.** Gedrückte Tasten nach einem
  Untermakro loszulassen würde absichtlich über Makrogrenzen gehaltene Tasten zerstören; die
  Ursache sitzt in der Aufnahme, nicht im Player.

### Abgebrochenes Verwerfen (mit dem Nutzer entschieden 2026-12-15: in S13 enthalten)

Klick auf „Verwerfen“ in der Aufnahme-Leiste und danach „Weiter aufnehmen“ in der Rückfrage
hinterließen bisher Klicks **mitten** in der Aufnahme, die bei der Wiedergabe in der
Zielanwendung landen. Ablauf neu:

1. Beim Klick auf „Verwerfen“ ruft die UI sofort `removeTrailingClick()` auf (der
   Verwerfen-Klick ist dann höchstens Sekundenbruchteile alt) und schaltet den Recorder mit
   `setSuspended(true)` stumm: Während die Rückfrage offen ist, wird **nichts** aufgezeichnet.
2. „Verwerfen“ bestätigt → Aufnahme endet wie bisher.
3. „Weiter aufnehmen“ → `setSuspended(false)`, die Aufnahme läuft weiter.

Damit das Loslassen eines verworfenen oder während der Stummschaltung gedrückten Knopfs nicht
nachträglich als einzelnes `MOUSE_UP` hineinrutscht, gilt im Recorder neu: **Ein `MOUSE_UP`
wird nur aufgezeichnet, wenn das zugehörige `MOUSE_DOWN` aufgezeichnet wurde.** Der Recorder
führt dafür Buch über gedrückte Maustasten; `removeTrailingClick()` streicht eine entfernte,
noch gedrückte Taste aus dieser Buchführung. Nebeneffekt: Auch eine beim Aufnahmestart schon
gedrückte Taste erzeugt kein verwaistes `MOUSE_UP` mehr.

Tastenereignisse der Rückfrage (Enter/Esc) fallen in die Stummschaltung; ein nachlaufendes
`KEY_UP` kann übrig bleiben — hingenommen, ein Loslassen ohne Drücken bewirkt bei der
Wiedergabe nichts.

### Nebenläufigkeit

Der Hook-Thread schreibt in die Ereignisliste, während die UI beim Verwerfen auf dem EDT darin
entfernt. Die listenverändernden und -lesenden Methoden des Recorders werden deshalb
`synchronized` (betrifft auch das bestehende `events()`/`thumbnails()`, die bisher ungeschützt
vom EDT gelesen wurden).

## 29. Makros und Kategorien löschen (S14, umgesetzt 2026-12-15)

Nutzerwunsch: Im Makrobaum lassen sich Makros per Rechtsklick löschen. Bisher gab es dort nur
Umbenennen, Verschieben und Zeitplan, also keine Möglichkeit, ein Makro aus der App heraus
loszuwerden. §19 führt Löschen nicht als bewusste Auslassung, es fehlte einfach.

### Mit dem Nutzer entschieden (2026-12-15)

- **Papierkorb statt endgültig.** Gelöscht wird über den Papierkorb des Systems
  (`java.awt.Desktop.moveToTrash`), damit ein Fehlklick rückgängig zu machen ist. Bietet die
  Plattform keinen Papierkorb an, gibt es eine zweite, ausdrückliche Rückfrage („Kein
  Papierkorb verfügbar, endgültig löschen?“), erst dann wird endgültig gelöscht.
- **Zeitpläne werden mitgelöscht.** Einträge, deren `macroPath` auf ein gelöschtes Makro zeigt,
  werden entfernt. Die Rückfrage nennt ihre Anzahl. Wer das Makro aus dem Papierkorb
  zurückholt, muss die Zeitpläne neu anlegen; das wird hingenommen.
- **`RUN_MACRO`-Verweise: warnen, aber erlauben.** Die Rückfrage listet die Makros auf, die ein
  zu löschendes Makro aufrufen. Wie beim Umbenennen (§27) werden die Aufrufer **nicht**
  umgeschrieben; den kaputten Verweis meldet später die Vorprüfung vor dem Abspielen.
- **Auch Kategorien mit Inhalt.** Der Menüpunkt „Löschen…“ erscheint an Makros und an
  Kategorien. Eine Kategorie wird mit allem darin gelöscht: Unterkategorien, Makros und deren
  `.thumbs`-Ordner.

### Detailentscheidungen (vom Nutzer freigegeben 2026-12-15)

- **Eine Kategorie wandert als ganzer Ordner in den Papierkorb**, also ein einziger Eintrag dort,
  der sich als Ganzes zurückholen lässt. Das schließt auch Fremddateien ein, die von Hand in den
  Ordner gelegt wurden. Die Rückfrage sagt das. Beim endgültigen Löschen (kein Papierkorb) wird
  der Ordner ebenso vollständig entfernt.
- **Ein Makro sind zwei Einträge im Papierkorb:** die `.macro.json` und, falls vorhanden, der
  `.thumbs`-Nebenordner. Erst die Datei, dann der Ordner. Scheitert die Datei, bleibt alles
  unverändert. Scheitert danach der Ordner, ist das Makro trotzdem weg und die Statuszeile
  nennt den liegengebliebenen Ordner. Ein verwaister `.thumbs`-Ordner stört nicht, weil der
  Baum ihn ausblendet.
- **Reihenfolge Dateien → Zeitpläne.** Erst wird gelöscht, dann werden die Zeitpläne bereinigt
  (`ScheduleStore.save` + `Scheduler.reload`, wie in `ScheduleDialog`). Scheitert das Löschen,
  bleiben die Zeitpläne unberührt. Scheitert danach das Bereinigen, bleiben verwaiste Einträge
  übrig, die der Scheduler schon heute erkennt (`onOrphaned`). Die Statuszeile meldet das.
- **Verweis-Suche nur von außen.** Als Aufrufer zählen nur Makros, die **nicht** selbst
  mitgelöscht werden. Verweise innerhalb einer gelöschten Kategorie sind egal. Gesucht wird in
  allen Makros des Baums (alle Dateien werden geladen, wie schon für die Schritt-Zähler im
  Baum). Unlesbare Makros werden dabei übersprungen, das Löschen scheitert nicht daran.
- **Rückfrage, ein Dialog.** Inhalt je nach Lage: Name des Makros bzw. der Kategorie samt Anzahl
  der enthaltenen Makros, Anzahl der Zeitpläne, die Liste der Aufrufer (gekürzt nach 10), und
  der Hinweis auf ungespeicherte Änderungen, falls das geöffnete Makro betroffen ist. Knöpfe:
  „In den Papierkorb“ (`DANGER`) / „Abbrechen“, Voreinstellung „Abbrechen“.
- **Geöffnetes Makro betroffen:** Nach dem Löschen wird der Editor geleert (wie ohne
  Auswahl), das Sternchen verschwindet, ungespeicherte Änderungen sind verloren (die Rückfrage
  hat das gesagt). Ist ein **anderes** Makro geöffnet und ungeändert oder geändert, bleibt es
  geöffnet und ausgewählt.
- **Gesperrt während Aufnahme und Wiedergabe.** „Löschen…“ ist dann ausgegraut. Das gilt für jede
  Wiedergabe, weil auch ein Untermakro betroffen sein könnte. Ein Zeitplan-Lauf, der zwischen
  Rückfrage und Löschen startet, spielt von der Platte und scheitert sauber an der Vorprüfung.
- **Das Makroverzeichnis selbst** ist kein Baumknoten und lässt sich nicht löschen.
- **Kein Tastenkürzel `Entf` im Baum.** Nur das Kontextmenü, wie gewünscht. `Entf` ist in der
  Schrittliste schon mit „Schritt löschen“ belegt, und eine zweite Belegung im Baum wäre eine
  Verwechslungsfalle.

### Architektur

- **`store.Trash`** (Schnittstelle): `isAvailable()`, `moveToTrash(Path absolute)`. Die
  Implementierung **`backend.DesktopTrash`** ist ein reiner Adapter um `java.awt.Desktop`
  (Regel 4) und nur manuell abnehmbar.
- **`Store.moveToTrash(Path relative, Trash)`** und **`Store.deletePermanently(Path relative)`**,
  je für Makro oder Kategorie. Bleibt nur der `.thumbs`-Ordner liegen, wirft der Store
  `Store.ThumbsLeftBehindException`. Abgewiesen wird alles, was aus dem Makroverzeichnis
  herausführt (absolut, `..`), und das Verzeichnis selbst.
- **`deletion.DeletionImpact`** (reiner Kern): ermittelt zu einem Baumknoten die betroffenen
  Makros, die zu entfernenden Zeitplan-Einträge und die Aufrufer von außen. Eigenes Paket statt
  `store`, weil es Baum und Zeitpläne verbindet und `schedule` schon von `store` abhängt. Der
  Text der Rückfrage entsteht in **`ui.DeletionPromptText`**, ebenfalls ohne Bildschirm testbar.
- **`MainFrame`** verdrahtet nur Kontextmenü, Rückfrage und Aktualisierung von Baum, Editor und
  Zeitplänen. Ein Rechtsklick auf eine Kategorie ändert die Baumauswahl nicht, damit das
  geöffnete Makro geöffnet bleibt.

### Tests (TDD)

- `StoreTest`: Makro mit und ohne `.thumbs`-Ordner, Kategorie mit Unterkategorien, Papierkorb
  über eine protokollierende `Trash`-Attrappe, endgültiges Löschen gegen ein temporäres
  Verzeichnis, Ausbruch über `..` und das Wurzelverzeichnis abgewiesen, Fehlschlag der Datei
  lässt den Thumbs-Ordner unberührt.
- `DeletionImpactTest`: betroffene Makros einer verschachtelten Kategorie; Zeitpläne per
  `macroPath`, auch mit `\` geschriebenen; Aufrufer von außen gefunden, Aufrufer von innen
  ignoriert, Selbstaufruf ignoriert; unlesbares Makro übersprungen.
- `DeletionPromptTextTest`: Makro, Kategorie mit einem und mehreren Makros, leere Kategorie,
  Einzahl/Mehrzahl der Zeitpläne, Aufruferliste mit Kürzung nach 10, Hinweis auf ungespeicherte
  Änderungen.

### Bewusst nicht enthalten

- Mehrfachauswahl im Baum: ein Knoten pro Löschvorgang, mehrere Makros auf einmal über eine Kategorie.
- Rückgängig innerhalb der App; dafür gibt es den Papierkorb.
- Wiederherstellen der Zeitpläne beim Zurückholen aus dem Papierkorb.
- Umschreiben oder Entfernen der `RUN_MACRO`-Schritte in den Aufrufern.

---

## 30. Hilfe-Tooltips an Schaltflächen und Einstellungen (S15, umgesetzt 2026-12-15)

Nutzerwunsch: Bleibt die Maus über einer Schaltfläche oder Einstellung stehen, erscheint nach
kurzer Zeit ein kleines Popup mit einer Erklärung. Bisher hat genau ein Bedienelement einen
Tooltip (das „⤢" der Kompaktleiste).

### Ansatz

- **Swing-Bordmittel statt Eigenbau.** `setToolTipText` + `ToolTipManager`; FlatLaf zeichnet
  die Tooltips bereits passend zu Hell/Dunkel. Kein eigenes Popup-Fenster.
- **Timing global in `Main`:** Verzögerung bis zum Erscheinen ca. **600 ms** (Swing-Standard
  750 ms), Anzeigedauer auf **20 s** angehoben (Standard 4 s reicht für zwei Sätze nicht).
- **Alle Texte zentral in einer Klasse `ui/HelpTexts`** (Konstanten, nach Fenster gruppiert),
  nicht verstreut im Layout-Code. So lassen sich Ton und Länge an einer Stelle pflegen.
- **Zeilenumbruch:** Swing-Tooltips brechen nicht um. Ein reiner Text-Helfer
  `TooltipText.wrap(String)` (Muster wie `DurationText`/`DeletionPromptText`) erzeugt
  `<html>` mit fester Breite (~300 px), escaped `<`, `>`, `&` und lässt kurze Texte unverändert.
  Dieser Helfer ist der automatisiert testbare Teil (TDD); alles andere ist UI und wird manuell
  abgenommen.
- **Fallstricke beim Anbringen** (deshalb ein Helfer `Tooltips.attach(text, components…)`):
  - `JSpinner`: Der Tooltip am Spinner erscheint nicht über dem Eingabefeld — er muss auch an
    `((DefaultEditor) spinner.getEditor()).getTextField()` und die Pfeilknöpfe.
  - `SegmentedControl` ist ein Panel mit Kind-Buttons — Tooltip an jedes Segment.
  - In Einstellungszeilen kommt der Tooltip an **Beschriftung und Bedienelement**, damit das
    Verweilen auf dem Text genauso hilft. `fieldColumn`/`switchRow` bekommen dafür einen
    optionalen Hilfetext-Parameter.
- **Architektur:** Rein UI-Schicht, kein Kern-Code betroffen, kein Dateiformat-/Settings-Feld.

### Umfang (welche Elemente einen Tooltip bekommen)

1. **Hauptfenster:** Aufnahme, Wiedergabe, Stopp, Pause, Trockenlauf, Screenshots,
   Geschwindigkeit (Spinner + Presets), Wiederholungen, Endlos, Schritt-Werkzeuge
   (Bearbeiten, Löschen, ▲/▼, Speichern, Makro-Aufruf einfügen).
2. **Menüs:** Dunkles Thema, Kompakter Modus, Zeitplan-Übersicht, Autostart, Minimiert starten,
   Kontextmenü im Makrobaum (Umbenennen, Verschieben, Zeitplan, Löschen).
3. **Einstellungsdialog:** jede Einstellung (Arbeitsverzeichnis, drei Hotkeys,
   Koordinatenmodus, Wiederholungspause, Delay-Kappung, Countdowns, Tippintervall, Theme,
   Kompaktmodus, Screenshots + Größe, Maus-Abtastschwellen).
4. **Schritt-Bearbeiten-Dialog, Zeitplan-Dialoge:** Felder, deren Bedeutung nicht offensichtlich
   ist (Verzögerung, Ziel/Koordinaten, Zeitplantyp, Autostart-Schalter).
5. **Kompaktleiste:** alle Knöpfe.

Nicht: „Abbrechen"/„Speichern"/„OK" in Dialogen (selbsterklärend), Overlays über fremden
Anwendungen (Aufnahme-Leiste, Countdown — dort stört ein Popup eher), Tabellenzeilen.

### Mit dem Nutzer entschieden (2026-12-15)

- **Hotkey im Tooltip: ja.** Aufnahme, Wiedergabe und Stopp nennen ihr Tastenkürzel in einer
  zweiten Zeile („Tastenkürzel: Strg+Umschalt+R"), gelesen aus den Einstellungen und nach dem
  Speichern des Einstellungsdialogs aktualisiert. Ist kein Kürzel belegt, entfällt die Zeile.
- **Grund für ausgegraute Knöpfe: nicht in S15** (zustandsabhängige Logik, siehe unten).
- **Kein Ein-/Ausschalter** für Tooltips (YAGNI).

### Bewusst nicht in S15

- Eigenes Hilfefenster, F1-Hilfe, „Was ist das?"-Modus.
- Tooltips auf Tabellenzeilen/Makrobaum-Einträgen.
- Mehrsprachigkeit (alle Texte deutsch).
- Tooltips, die den Grund für einen deaktivierten Knopf nennen.
- Ein Schalter, um Tooltips abzuschalten.

---

## 31. App-Logo (umgesetzt, 2026-10-26)

Bisher hatte die App kein eigenes Icon: Fenster und Taskleiste zeigten das Java-Standardicon,
das Tray einen einfarbigen Punkt, der Installer das `jpackage`-Standardicon (§24). Auf
Nutzerwunsch ein modernes, schlichtes Logo ergänzt und überall eingesetzt.

**Motiv:** abgerundetes Quadrat im Akzentblau (`RepeatoTheme.ACCENT`, leichter Verlauf), darauf
ein weißer Wiederholungs-Ring mit Pfeilspitze und ein Play-Dreieck — „einmal aufnehmen,
beliebig oft abspielen".

**Umsetzung:**
- `ui.theme.RepeatoLogo` zeichnet das Logo zur Laufzeit per Java2D (kein PNG im JAR, keine
  SVG-Bibliothek als Abhängigkeit). Grund: scharf in jeder Größe, und der Tray kann die
  Grundfarbe je Zustand tauschen. Unter 32 px gilt ein kräftigerer Zuschnitt (dickerer Ring,
  größeres Dreieck), sonst ist das Motiv bei 16 px nicht lesbar.
- `MainFrame` setzt `setIconImages(RepeatoLogo.iconImages())` (16–256 px). Alle Dialoge haben
  das Hauptfenster als Owner und erben das Icon; `JWindow`-Overlays erscheinen nicht in der
  Taskleiste und brauchen keines.
- `TrayIconController`: statt des Punkts das Logo, eingefärbt nach Zustand — Ruhe = Akzentblau
  (ersetzt das bisherige neutrale Grau), Aufnahme = `RECORD_DOT`, Wiedergabe = `PLAYING`.
- `docs/brand/repeato-logo.svg` (Master, im README eingebunden) und `repeato-logo-256.png`;
  `packaging/repeato.ico` (16–256 px, PNG-komprimiert) für `jpackage --icon`. Die SVG ist
  deckungsgleich mit dem Java2D-Zuschnitt für große Größen — Geometrieänderungen an beiden
  Stellen nachziehen und `.ico`/PNG neu exportieren.

**Tests:** keine — reine Präsentation in der UI-Schicht, wie der Rest von `ui.theme`.

---

## 32. Makro löschen, erste Fassung (S16, 2026-10-26, ersetzt durch §29)

Auf einem parallelen Entwicklungsstand (auf GitHub als „S12: Makro löschen" committet) entstand
eine erste Löschfunktion: nur einzelne Makros, `Store.delete` mit Ergebnis `TRASHED`/`DELETED`,
`backend.AwtTrash`, `ScheduleStore.entriesForMacro`/`removeForMacro`, Rückfragetext in
`DeleteMacroText`. Beim Zusammenführen mit dem lokalen Stand (2026-12-15) **ersetzt durch S14
(§29)**, weil §29 dasselbe abdeckt und zusätzlich Kategorien, Aufrufer-Warnung (`RUN_MACRO`) und
eine zweite Rückfrage vor endgültigem Löschen bietet. Entfernt wurden `Store.delete`,
`AwtTrash`, `DeleteMacroText` und `ScheduleStore.entriesForMacro`/`removeForMacro` samt Tests.

**Übernommen** aus der ersten Fassung:
- **Entf-Taste** im Makrobaum löst das Löschen aus — jetzt über den §29-Weg, damit auch für
  Kategorien; gesperrt während Aufnahme oder Wiedergabe wie der Menüpunkt.
- Der folgende Nachtrag zum Umbenennen/Verschieben.

### Nachtrag: Zeitplan-Einträge bei Umbenennen/Verschieben (2026-10-26)

Beim Refactoring von S16 aufgefallen: `Store.rename`/`Store.move` ändern den Pfad eines Makros,
die Zeitplan-Einträge behielten aber den alten `macroPath` und lösten danach nie mehr aus.
`ScheduleStore.retarget(alt, neu)` lenkt sie jetzt mit um (gleiche Pfad-Vergleichsregel wie
beim Löschen, geschrieben wird immer mit `/` wie in `ScheduleDialog`). Ein Fehler beim
Nachziehen erscheint in der Statuszeile als eigener Fehler, nicht als „Umbenennen
fehlgeschlagen" — das Makro ist zu dem Zeitpunkt bereits umbenannt.


## 33. Makro-Beschreibung bearbeiten (umgesetzt, S17, 2026-10-26)

Ausgangslage: `Macro.description` existiert im Dateiformat und wird im Editor-Kopf, im Player-Log
und bei Zeitplan-Läufen angezeigt — die UI bietet aber **nirgends** eine Eingabe dafür an, auch
nicht beim Speichern einer Aufnahme. Ohne Handbearbeitung der JSON-Datei steht also immer
„(ohne Beschreibung)" da.

### Vorschlag

| Frage | Vorschlag | Grund |
|---|---|---|
| Wo nachträglich bearbeiten? | Baum-Kontextmenü: „Umbenennen…" wird zu **„Name und Beschreibung…"** — ein Dialog mit beiden Feldern | Vom Nutzer gewünscht; ein Dialog statt zwei Menüpunkten, Umbenennen bleibt am gewohnten Ort. |
| Auch beim Speichern einer Aufnahme? | **Ja**, drittes Feld „Beschreibung (optional)" im Dialog „Aufnahme speichern" | Sonst bleibt das Nachtragen der einzige Weg. |
| Leere Eingabe? | Getrimmt; leer → `null` (Feld fehlt im JSON) | Hält die Datei für Handbearbeitung sauber; Anzeige bleibt „(ohne Beschreibung)". |
| Mehrzeilig? | **Nein**, einzeiliges Feld | Die Beschreibung ist eine Überschrift im Editor-Kopf, kein Notizfeld. |

### Umsetzung

**Kern (TDD):**
- `MacroDescription.normalize(String)` — trimmt, leer/`null` → `null`.
- `Store.updateDescription(Path relativePath, String description)` — lädt, setzt, speichert über
  den vorhandenen `save`-Pfad (Konflikterkennung bleibt erhalten); fehlende Datei →
  `NoSuchFileException`.
- `Store.updateDescription(LoadedMacro basis, String description)` für das im Editor offene
  Makro: schreibt den Stand **von der Platte** mit neuer Beschreibung, prüft aber gegen den
  Zeitstempel von `basis`. Grund (bei der Umsetzung aufgefallen): Der Schritt-Editor ändert
  `Action`-Objekte in-place, und `currentLoaded.macro()` teilt sie — ein Speichern über
  `saveCurrent` hätte ungespeicherte Schritt-Änderungen still mitgeschrieben.

**UI (`MainFrame`, manuell abzunehmen):**
- Dialog mit „Name" und „Beschreibung", vorbelegt mit den aktuellen Werten. Reihenfolge beim
  Bestätigen: erst umbenennen (falls geändert, inkl. `retargetSchedules`), dann Beschreibung
  (falls geändert). Schlägt das Umbenennen fehl, wird die Beschreibung nicht angefasst.
- **Ist das Makro gerade im Editor offen**, wird die Beschreibung über
  `Store.updateDescription(LoadedMacro, …)` auf den *gespeicherten* Stand geschrieben — ungespeicherte Schritt-Änderungen bleiben ungespeichert und
  das `*` im Titel bleibt stehen. `currentLoaded` bekommt dadurch den neuen Zeitstempel, ein
  späteres „Speichern" der Schritte meldet also keinen falschen externen Konflikt. Editor-Kopf
  wird sofort aktualisiert.
- Nebenbei behoben: `headerText` setzt die Beschreibung ungeschützt in HTML ein — ein `<` oder `&`
  in der Beschreibung würde die Anzeige zerschießen. Wird HTML-escaped.

### Bewusst nicht enthalten

| Weggelassen | Grund |
|---|---|
| Direktes Bearbeiten per Klick auf den Editor-Kopf | Zweiter Bedienweg für dasselbe; Kontextmenü reicht vorerst. |
| Beschreibung im Baum anzeigen (Tooltip o. Ä.) | Nicht gewünscht; später leicht ergänzbar. |

### Offener Fund: Umbenennen eines offenen, geänderten Makros (2026-10-26, behoben in S19, 2026-12-18)

Beim Refactoring von S17 aufgefallen, besteht schon seit S4: Nach `store.rename` wählt
`showRelocated` den neuen Pfad im Baum aus. Das löst den normalen Auswahl-Listener aus — ist
genau dieses Makro offen und hat ungespeicherte Schritt-Änderungen, fragt er „Ungespeicherte
Änderungen verwerfen?". Lehnt der Nutzer ab, bleibt `currentLoaded` auf dem **alten, nicht mehr
existierenden** Pfad: „Speichern" läuft dann in eine `ExternalChangeException` (Datei fehlt), und
der anschließende Überschreiben-Versuch scheitert mit `NoSuchFileException`. Gleiches gilt für
„Verschieben".

Lösungsvorschlag: Ist das umbenannte/verschobene Makro im Editor offen, `currentLoaded` direkt
auf den neuen Pfad umhängen (Zeitstempel bleibt — `Files.move` erhält ihn), Thumbnail-Ordner
im `ActionTableModel` nachziehen und den neuen Pfad **ohne** Auswahl-Listener markieren
(`selectMacroSilently`). Ungespeicherte Änderungen bleiben dann einfach erhalten, die Rückfrage
entfällt. Vor Umsetzung mit dem Nutzer abstimmen.

**Umgesetzt (S19, 2026-12-18, vom Nutzer freigegeben):** wie vorgeschlagen. Kern:
`LoadedMacro.relocatedTo(Path)` hängt den Stand um, ohne Makro-Objekt oder Zeitstempel zu
ändern (in `StoreTest` getestet: nach `rename`/`move` speichert er ohne Konflikt). UI:
`MainFrame.showRelocated` liest den Baum ohne Auswahl-Listener neu. Ist das Makro offen, hängt
es `currentLoaded` um, zieht Screenshot-Ordner und Fenstertitel nach und markiert den neuen
Eintrag still. Ist ein **anderes** Makro offen, bleibt es beim bisherigen Verhalten: Das
umbenannte Makro wird ausgewählt, bei ungespeicherten Änderungen kommt die Rückfrage.

---

## 34. Native Linux-Paketierung als `.deb` (S18, umgesetzt 2026-12-16)

Nutzerwunsch vom 2026-12-16: der erste Punkt aus §21 „Nahe dran". Ziel: Repeato unter
Ubuntu/Debian über ein `.deb` installieren, mit gebündelter Java-Runtime, Eintrag im
Anwendungsmenü und Deinstallation über `apt remove` – das Gegenstück zum Windows-Installer
aus §24.

### Format: nur `.deb`, kein AppImage, kein `.rpm`

| Format | Entscheidung | Grund |
|---|---|---|
| **`.deb`** | **ja** | `jpackage --type deb` kann das direkt. Gebraucht werden `dpkg-deb` und `fakeroot`, beide sind auf der Entwicklungsmaschine vorhanden (geprüft 2026-12-16). Zielsystem ist Ubuntu. |
| AppImage | nein | `jpackage` kann es nicht. Dafür bräuchte es `appimagetool` als zusätzliche Werkzeugkette, ein selbst gebautes AppDir und auf dem Zielsystem FUSE. Das ist mehr Aufwand, als ein portables Format für ein Ein-Personen-Tool bringt. |
| `.rpm` | nein | Es gibt kein Fedora- oder openSUSE-Ziel, und `rpmbuild` ist nicht installiert. Mit `--type rpm` wäre es später additiv möglich. |

**Vorteil gegenüber Windows:** Das Paket lässt sich **auf der Entwicklungsmaschine selbst
bauen** und dort statisch prüfen (Inhalt, Abhängigkeiten, `.desktop`-Datei). Installation
und Start bleiben trotzdem manuell abzunehmen, Aufnahme und Wiedergabe nur in einer
Xorg-Sitzung (§2).

### Build

Ein Skript `packaging/build-deb.sh` statt eines Befehls in der README. Anders als bei
Windows (§24) läuft der Build hier auf derselben Maschine, auf der entwickelt wird. Ein
Skript ist dann reproduzierbar und liest die Version aus der `pom.xml`, statt sie wie im
Windows-Befehl an drei Stellen von Hand nachzuziehen. Ablauf:

1. `mvn -DskipTests package`, Version per `mvn help:evaluate` aus der `pom.xml`
2. Fat-JAR allein nach `target/jpackage-input/` kopieren (wie beim Windows-Weg, damit
   nicht `original-*.jar` und Co. mit ins Paket wandern)
3. `jpackage --type deb --name Repeato --linux-package-name repeato
   --main-class org.repeato.Main --app-version <version>
   --icon packaging/repeato.png --linux-shortcut --linux-menu-group Utility
   --linux-app-category utils --linux-package-deps "<siehe unten>"
   --license-file LICENSE --dest target/installer`

Ergebnis: `target/installer/repeato_<version>_amd64.deb`. Installiert wird nach
`/opt/repeato/`, Starter ist `/opt/repeato/bin/Repeato`. Kein Maven-Profil, kein Plugin:
`mvn test`/`mvn package` bleiben unberührt (gleiche Begründung wie §24).

**Icon:** `packaging/repeato.png` (256 px) als Kopie von `docs/brand/repeato-logo-256.png`.
`jpackage` erwartet unter Linux ein PNG, das `.ico` aus §31 taugt dafür nicht.

**Abhängigkeiten:** `jpackage` ermittelt die Paketabhängigkeiten nur aus der gebündelten
Java-Runtime. Die native Bibliothek von JNativeHook packt es erst zur Laufzeit aus und
übersieht sie daher. Laut `ldd` (geprüft 2026-12-16) braucht `libJNativeHook.so` unter
anderem `libX11`, `libXtst`, `libXt`, `libXinerama`, `libxkbcommon-x11` und `libX11-xcb`.
Die fehlenden Pakete werden über `--linux-package-deps` ausdrücklich angegeben
(`libxtst6, libxt6, libxinerama1, libxkbcommon-x11-0, libx11-xcb1`). Sonst startet die App auf
einem schlanken System, und erst die Aufnahme scheitert.
**Bei der Umsetzung:** `libx11-6` und `libxtst6` ermittelt `jpackage` schon selbst aus der
Runtime. Ergänzt werden nur `libx11-xcb1, libxt6t64 | libxt6, libxinerama1, libxkbcommon-x11-0`.
Unter Ubuntu 24.04 heißt das Paket wegen der t64-Umstellung `libxt6t64`, die Alternative
`libxt6` deckt ältere Systeme und Debian ab.

**Dock-Icon:** GNOME ordnet ein Fenster über `StartupWMClass` seiner `.desktop`-Datei zu.
Swing meldet als WM-Klasse den Klassennamen (`org-repeato-Main`). Fehlt der Eintrag, zeigt
das Dock ein generisches Icon. Lösung: eine eigene `.desktop`-Vorlage über
`--resource-dir packaging/linux/`. **Umgesetzt:** `packaging/linux/Repeato.desktop` ist eine Kopie
der `jpackage`-Vorlage plus `StartupWMClass=org-repeato-Main`. Der Dateiname muss
`<Starter-Name>.desktop` lauten, das hat `jpackage --verbose` gezeigt. Die WM-Klasse wurde per
`xprop` am laufenden Fenster bestätigt.

**Vertrieb:** Wie bei Windows als Anhang an ein GitHub-Release (`gh release upload`), nicht
ins Repo committet.

### Fehler gefunden: Autostart im installierten Paket (betrifft auch Windows)

Bei der Recherche aufgefallen: `AutostartInstallers.runningJarPath()` schreibt
`java -jar <jar>` (Linux) bzw. `javaw -jar <jar>` (Windows) in den Autostart-Eintrag. In
einer `jpackage`-Installation gibt es aber **kein `java` im `PATH`**, denn die Runtime liegt
gebündelt im Installationsordner. Damit startet der Autostart nichts. Unter Windows ist das
vermutlich nur deshalb nicht aufgefallen, weil auf dem Testrechner ein JDK systemweit
installiert ist. Das ist dieselbe offene Lücke wie bei Abnahmepunkt #32 aus §24.

**Fix (Kernlogik, per TDD):** `jpackage`-Starter setzen die System-Property
`jpackage.app-path` auf den Pfad des nativen Starters. Ist sie gesetzt, startet der
Autostart-Eintrag direkt diesen Starter (`Exec=/opt/repeato/bin/Repeato` bzw.
`start "" "C:\…\Repeato.exe"`). Ohne die Property bleibt es beim bisherigen
`java -jar`/`javaw -jar`, also für Entwickler und für `java -jar`-Starts. Die Auswahl des
Befehls wandert in eine reine, testbare Funktion. `AutostartInstallers` liest nur noch die
Property, das bleibt Adapter-Code ohne Logik (Invariante 4).
**Umgesetzt** als Record `org.repeato.autostart.AutostartCommand`, den beide Installer
übergeben bekommen. Pfade stehen jetzt immer in Anführungszeichen, auch im `java -jar`-Fall,
der bisher an Leerzeichen im Pfad scheiterte. Am gebauten Paket geprüft: Der mitgelieferte Starter
setzt `jpackage.app-path` auf `/opt/repeato/bin/Repeato` und nutzt die gebündelte Runtime.

### Offene Entscheidung: Hinweis unter Wayland

Ein `.deb` lädt geradezu ein, Repeato auf einem Standard-Ubuntu zu installieren, und das
läuft heute mit Wayland. Dort öffnet sich das Fenster zwar, aber Aufnahme und Wiedergabe tun
stillschweigend nichts (§2).
**Vorschlag:** Beim Start einmalig ein Hinweisdialog, wenn `XDG_SESSION_TYPE=wayland` ist
(„Repeato braucht eine Xorg-Sitzung: am Anmeldebildschirm ‚Ubuntu on Xorg' wählen"), mit
„nicht mehr anzeigen". Die Erkennung (Umgebungsvariable → ja/nein) gehört in den Kern und
wird getestet, der Dialog ist UI.
**Entschieden (2026-12-16): kommt mit in S18.** Umgesetzt in `org.repeato.platform.WaylandHint`
(Kern, getestet) und `Main.showWaylandHintIfNeeded` (Dialog mit „OK" / „Nicht mehr anzeigen",
gespeichert als `Settings.waylandHintDismissed`). Der Hinweis nennt die Sitzung mit ihrem
deutschen Namen „Ubuntu unter Xorg" und zusätzlich mit dem englischen.

### Bewusst nicht enthalten

| Weggelassen | Grund |
|---|---|
| AppImage, `.rpm`, Snap, Flatpak | Siehe Formatentscheidung oben. Flatpak und Snap sandboxen zusätzlich die Eingabe, das verträgt sich nicht mit globalen Hooks. |
| Eigenes APT-Repository | Ein einzelnes `.deb` aus dem GitHub-Release reicht für den Eigenbedarf. Updates bedeuten: neues `.deb` herunterladen und installieren. |
| Paket-Signatur | Wie Code-Signing in §24: kein Vertriebsprodukt. |
| `.deb`-Build in CI (**seit S32 umgesetzt, §46**) | Wäre auf `ubuntu-latest` anders als bei Windows günstig möglich. Releases sind aber selten, und der Build ist ein einziger Skriptaufruf. Kann später additiv kommen. |
| arm64-Paket | `jpackage` baut nur für die eigene Architektur. Es gibt kein arm64-Zielgerät. |

### Umsetzungsschritte (S18)

1. **Autostart-Fix per TDD:** Tests für die Befehlsauswahl (mit und ohne `jpackage.app-path`,
   Linux und Windows, Pfade mit Leerzeichen), failing bestätigen, implementieren,
   Branch-Coverage prüfen.
2. *(falls freigegeben)* Wayland-Erkennung per TDD, danach der Hinweisdialog.
3. `packaging/repeato.png`, `packaging/build-deb.sh`, ggf. `packaging/linux/`-Vorlagen.
4. `.deb` hier bauen und statisch prüfen: `dpkg-deb -I` (Abhängigkeiten, Metadaten),
   `dpkg-deb -c` (Inhalt, `.desktop`, Icon).
5. README (Installation unter Linux, eigener Build) sowie §2, §19 und §21 nachziehen,
   `PROGRESS.md` um Slice S18 und Abnahmepunkte ergänzen.

### Bei der Umsetzung festgestellt

- Paketgröße: zunächst `.deb` ~47 MB, installiert ~176 MB, weil `jpackage` ohne
  `--add-modules` die komplette Runtime bündelt (inkl. Compiler, JShell). **Auf Wunsch des
  Nutzers (2026-12-16) noch in S18 behoben**, siehe „Schlanke Runtime" unten.
- `Maintainer: Repeato <Unknown>` im Paket: Ohne `--linux-deb-maintainer` setzt `jpackage`
  das so. Für ein Paket aus dem GitHub-Release unschädlich, und es steht keine
  E-Mail-Adresse im Paket.

### Fehler aus der ersten Abnahme: native Bibliothek in `/opt` (2026-12-16)

Beim ersten Start aus dem installierten Paket kam ein `UnsatisfiedLinkError … (Keine Berechtigung)`.
Aus dem Menü gestartet passierte gar nichts. Zwei Ursachen:

1. **JNativeHook entpackt `libJNativeHook.so` neben das JAR** (`DefaultLibraryLocator`: Property
   `jnativehook.lib.path`, Standard ist der Ordner des JARs). `/opt/repeato/lib/app` gehört
   root. Bei der statischen Prüfung lag das entpackte Paket in einem beschreibbaren Ordner,
   deshalb ist es dort nicht aufgefallen. Unter Windows tritt es wegen
   `--win-per-user-install` nicht auf.
   **Fix:** `org.repeato.platform.NativeLibraryDir` (Kern, getestet) wählt in installierten
   Apps (`jpackage.app-version` gesetzt) `~/.repeato/native/<version>`. `Main` setzt die
   Property vor dem ersten Zugriff auf `GlobalScreen`. Ein schon gesetzter Wert hat Vorrang,
   im Entwicklerbetrieb bleibt alles beim Alten. Der Versionsordner ist nötig, weil JNativeHook
   eine vorhandene Datei nie überschreibt: Nach einem Update würde sonst die alte Bibliothek
   geladen.
2. **Ein `LinkageError` hat das Öffnen des Fensters verhindert.** `installGlobalHook` fängt nur
   `IllegalStateException`, der `Error` brach den EDT-Auftrag vor `openPrimaryWindow` ab.
   **Fix:** `JNativeHookInputSource.start` übersetzt `LinkageError` in `IllegalStateException`.
   Damit geht das Fenster auf, und die Statuszeile meldet „Globale Hotkeys/Aufnahme nicht
   verfügbar".

Nachgestellt mit schreibgeschütztem `lib/app`: Die Bibliothek landet unter
`~/.repeato/native/0.3.0/`, das Fenster geht auf. Dann mit schreibgeschütztem Zielordner:
Das Fenster geht trotzdem auf, die Warnung steht im Log.

### Schlanke Runtime (Nachtrag 2026-12-16, noch in S18)

Der Nutzer wollte das vor dem ersten Commit von S18 umgesetzt haben. Es gilt für **beide**
Pakete, `.deb` und Windows-`.exe`.

- **`packaging/runtime-modules.txt`** ist die einzige Quelle der Modulliste: ein Modul je
  Zeile, `#`-Kommentare mit Begründung. `build-deb.sh` und der Windows-Befehl in der README
  lesen sie beide.
- Statisch per `jdeps` auf das Fat-JAR ermittelt: `java.base, java.desktop, java.naming,
  java.sql`. `java.naming` braucht Logback (JNDI); die rekursive Analyse über die Klassen
  übersieht es, die Analyse des Fat-JARs nicht, deshalb läuft die Prüfung gegen das JAR.
- **Von `jdeps` nicht erkennbar: `jdk.localedata`.** Die Zeitplan-UI formatiert Wochentage mit
  `Locale.GERMAN`. `java.base` enthält nur englische Locale-Daten, ohne das Modul stünde dort
  „Mon" statt „Mo.". Per Probe gegen eine `jlink`-Runtime mit und ohne das Modul bestätigt.
  `--include-locales=de,en` beschränkt es auf die zwei Sprachen.
- `--jlink-options` ersetzt die `jpackage`-Vorgaben, deshalb stehen `--strip-native-commands
  --strip-debug --no-man-pages --no-header-files` noch einmal mit drin.
- **Schutz gegen Drift:** `packaging/check-modules.sh <jar>` vergleicht `jdeps` mit der Liste
  und bricht ab, wenn ein Modul fehlt. Es läuft in `build-deb.sh` vor `jpackage` und in der CI
  nach `mvn package` (§25). Ein Unit-Test wäre der falsche Ort: Das Fat-JAR entsteht erst nach
  der Testphase, und auf dem Test-Classpath liegen JUnit und Co. Laufzeit-Module wie
  `jdk.localedata` fängt die Prüfung prinzipbedingt nicht ab; sie stehen kommentiert in der
  Liste.
- Ergebnis: `.deb` 47 → 30 MB, installiert 176 → 100 MB. Der Rest ist vor allem
  `java.desktop` (Swing/AWT). Die App startet aus dem schlanken Paket ohne Fehler im Log, und
  das Fenster geht auf (per `xprop` geprüft).

### Manuelle Abnahme (vom Nutzer)

- `sudo apt install ./repeato_<version>_amd64.deb` installiert ohne Fehler. Repeato steht im
  Anwendungsmenü mit Logo, startet und zeigt das Logo im Dock.
- Ohne systemweites Java (z. B. `PATH` ohne SDKMAN, oder ein frischer Rechner bzw. eine VM)
  startet Repeato trotzdem.
- In der Xorg-Sitzung funktionieren Aufnahme, Wiedergabe und Klick-Screenshots aus dem
  installierten Paket.
- Autostart aktivieren, ab- und wieder anmelden: Repeato startet. `~/.config/autostart/repeato.desktop`
  zeigt auf `/opt/repeato/bin/Repeato`.
- Windows: Autostart aus dem installierten `.exe` heraus startet Repeato (Fix gilt auch dort).
- `sudo apt remove repeato` entfernt Programm und Menüeintrag. `~/.repeato/` mit den Makros
  bleibt erhalten.
- Schlanke Runtime: Zeitplan-Dialoge zeigen deutsche Wochentage („Mo.", „Di."). Der mit der
  Modulliste neu gebaute Windows-Installer startet und funktioniert wie bisher.

---

## 35. UI-Erkennung über AT-SPI (S20: Spike, abgeschlossen 2026-12-18)

Erste Stufe der Roadmap „Bedienelemente erkennen“ (§21). Unter Linux stellen Programme ihre
Bedienelemente über **AT-SPI** bereit, die Barrierefreiheits-Schnittstelle, über die auch
Screenreader wie Orca arbeiten: ein Baum aus Elementen mit Rolle („push button“, „entry“),
Name, Zuständen und Aktionen. Firefox, Chromium, GTK, Qt, LibreOffice und Electron-Apps sind
dort vertreten. AT-SPI läuft über einen eigenen D-Bus, unabhängig von X11 oder Wayland.

### Ziel des Spikes

Klären, ob sich aus Java heraus **in Firefox** Elemente zuverlässig finden und auslösen
lassen — bevor darauf ein Aktionstyp, ein Dateiformat-Feld oder eine Oberfläche entsteht.
Der Spike war Wegwerf-Code: eigenes Maven-Projekt unter `spike/atspi/`, nicht Teil des
Produkt-Builds, nach dem Spike gelöscht. Was bleibt, sind die Befunde unten.

### Fragen, die der Spike beantwortet

1. Lässt sich der Accessibility-Bus aus Java ohne native Bibliotheken ansprechen?
   Kandidat: `dbus-java` 5.2.2 (aktiv gepflegt, letzte Version 2026-09-26) mit dem
   Transport über die Unix-Domain-Sockets des JDK.
2. Wie bildet Firefox Browser-Oberfläche und Webseite im Baum ab? Wie groß ist der Baum, wie
   schnell lässt er sich durchlaufen?
3. Lässt sich ein Element per einfachem Selektor (Rollen-/Namenspfad) wiederfinden?
4. Lässt sich ein Button auslösen (`Action.DoAction`) und ein Textfeld füllen
   (`EditableText`), ohne Maus und Tastatur?
5. Lässt sich das Element unter einem Bildschirmpunkt ermitteln
   (`Component.GetAccessibleAtPoint`)? Grundlage für Element-Picker und Aufnahme.
6. Was passiert bei ausgeschalteter Barrierefreiheit (`toolkit-accessibility = false`, der
   Standard auf der Entwicklungsmaschine)?
7. Was ändert sich unter Wayland (v. a. Bildschirmkoordinaten)?

### Befunde (2026-12-18, GNOME 46, Xorg- und Wayland-Sitzung)

Getestet mit gnome-text-editor (GTK4, Deb-Paket) und Firefox 162 (Snap) mit einer kleinen
Testseite (Textfeld, Button, Ausgabe-Absatz). **Ergebnis: Durchstich gelungen.** Repeato
kann aus Java heraus in Firefox ein Textfeld per Selektor finden, füllen, einen Button
auslösen und das Ergebnis auf der Seite lesen — ohne Maus, ohne Tastatur, ohne Koordinaten.

1. **Bus aus Java: ja, ohne native Bibliotheken.** `dbus-java` 5.2.2 (MIT-Lizenz) mit dem
   Transport `dbus-java-transport-native-unixsocket` nutzt die Unix-Domain-Sockets des JDK.
   Adresse des Accessibility-Busses über `org.a11y.Bus.GetAddress` am Session-Bus,
   Verbindungsaufbau 6–10 ms. Die AT-SPI-Schnittstellen sind als kleine Java-Interfaces mit
   `@DBusInterfaceName` abbildbar; `(so)`-Verweise und `(iiii)`-Rechtecke als `Struct`.
2. **Firefox: vollständig sichtbar, Webseiten eingeschlossen.** Browser-Oberfläche (Tabs,
   Adressleiste, Werkzeugleisten) und Seiteninhalt liegen im selben Baum; die Webseite hängt
   als `document web "<Seitentitel>"` darunter. 348 Knoten in 601 ms (≈ 1,7 ms pro Knoten),
   die meisten davon Browser-Oberfläche und Hintergrund-Tabs. **Firefox liefert die
   HTML-Attribute** `id`, `class` und `tag` mit (z. B. `entry "Name"` → `{id=n, tag=input}`) —
   Webseiten haben damit stabile Merkmale, die GTK-Programme nicht bieten.
   *Stolpersteine:* (a) Der Snap-Firefox lehnt AT-SPI-Anfragen per **AppArmor** ab, wenn sie
   aus VS Code kommen (Kennung `vscode` statt `unconfined`); aus einem normalen Terminal geht
   alles. Für Repeato als normal gestartetes Programm kein Problem, beim Entwickeln aber
   schon — der Test lief deshalb über `spike/atspi/firefox-test.sh` aus dem GNOME-Terminal.
   (b) Firefox füllt seinen Barrierefreiheits-Zwischenspeicher verzögert: Die **erste** Abfrage
   des Buttons lieferte leere Attribute und Koordinaten `-1,-1`, eine spätere `id=b` und echte
   Werte. Repeato muss beim Suchen also kurz warten und erneut fragen können. (c) Per
   Kommandozeile übergebene `data:`-Adressen lädt Firefox nicht (Sicherheitssperre).
   *GTK4 zum Vergleich:* 65 Knoten in 235 ms (≈ 3,6 ms pro Knoten). Der Baum enthält viele
   namenlose Zwischenknoten (36 × „generic“, 10 × „group“).
3. **Selektor: ja.** Tiefensuche nach Rolle + Name fand `button "Ansicht"` nach 51 Knoten in
   152 ms. Der vollständige Pfad ist 16 Ebenen tief, davon tragen nur 3 einen Namen — ein
   Selektor sollte daher **nur benannte Ebenen** enthalten (Anwendung → Fenster → Ziel), nicht
   jeden Zwischenknoten. In Firefox: `push button "Klick mich"` nach 76 Knoten in 158 ms,
   Selektor `application["Firefox"] > frame[…] > document web["Spike-Testseite"] >
   push button["Klick mich"]`. Dort kommt die HTML-`id` als zusätzliches, stabileres Merkmal
   hinzu. GTK liefert außer `toolkit=GTK` keine Attribute (keine stabile ID); Rolle + Name
   sind dort das einzige Merkmal. Die Objektpfade sind zufällige UUIDs und
   ändern sich bei jedem Programmstart — als Selektor unbrauchbar.
4. **Auslösen und Text: ja.** `Action.DoAction(0)` („click“) öffnete das Menü „Ansicht“ in
   0–3 ms, ganz ohne Maus. `Text.GetText` las den Dateiinhalt, `EditableText.SetTextContents`
   ersetzte ihn. In Firefox genauso: `SetTextContents("Hallo aus Java")` füllte das
   Eingabefeld, `DoAction(0)` („press“) löste den Button aus, das JavaScript der Seite lief,
   und der Absatz las sich danach als „Geklickt: Hallo aus Java“. Damit lassen sich Schritte ausführen, ohne Maus und Tastatur zu bewegen —
   unabhängig davon, ob X11 oder Wayland läuft.
5. **Element unter einem Punkt: nur eingeschränkt.** GTK4 meldet Koordinaten **relativ zum
   Fenster**, nicht zum Bildschirm (`button "Ansicht"` liegt laut AT-SPI bei `0,0`). Für
   Element-Picker und Aufnahme braucht Repeato also zusätzlich die Fensterposition, die unter
   X11 über das Fenstersystem zu haben ist, unter Wayland aber nicht. **Firefox liefert echte
   Bildschirmkoordinaten** (`entry "Name"` bei `107,257 180x22`), aber
   `GetAccessibleAtPoint` fand an der Bildschirmmitte des Buttons nichts. Ein Picker kann
   stattdessen selbst den Baum durchgehen und die Rechtecke vergleichen — langsamer, aber
   unabhängig von dieser Methode. Vor Stufe 3 genauer untersuchen.
6. **Barrierefreiheit aus (`toolkit-accessibility = false`):** GTK4-Programme sind trotzdem
   am Bus — GTK4 spricht AT-SPI immer. **Firefox dagegen erscheint gar nicht**; erst mit
   `GNOME_ACCESSIBILITY=1` beim Start meldet er sich an. Repeato wird die Barrierefreiheit
   also einschalten müssen (systemweit über `org.a11y.Status.IsEnabled`, wie es Orca tut),
   und Programme, die vorher schon liefen, erst nach einem Neustart sehen. Das muss die
   Oberfläche erklären.
7. **Wayland: funktioniert genauso.** Derselbe Firefox-Test in der Wayland-Sitzung, Firefox
   nativ unter Wayland (`GDK_BACKEND=wayland`, nicht über XWayland): Baum (340 Knoten in
   641 ms), Selektor, Text setzen, Button auslösen und Ergebnis lesen liefen ohne
   Unterschied. Damit ist AT-SPI der erste Baustein, mit dem Repeato unter Wayland echte
   Schritte ausführen kann — Aufnahme per Hook und Wiedergabe per `Robot` gehen dort nach
   wie vor nicht (§2). Einziger sichtbarer Unterschied: Das Textfeld meldete `83,198` statt
   `107,257` unter Xorg. Unter Wayland kennt ein Programm seine Bildschirmposition nicht;
   die Werte sind daher vermutlich fensterrelativ und für Mausklicks nicht verwendbar.
   Das bestätigt: Unter Wayland wird ausgelöst, nicht geklickt.


### Folgerungen für Stufe 2 (`CLICK_ELEMENT`)

- **Technik trägt.** `dbus-java` über die JDK-Unix-Sockets ist eine saubere Grundlage ohne
  native Abhängigkeiten. Die AT-SPI-Anbindung wird ein Adapter hinter einer schmalen
  Schnittstelle; Suchen, Vergleichen und Rückfall-Entscheidung gehören in den Kern und
  lassen sich gegen einen nachgebauten Elementbaum testen.
- **Selektor = benannte Ebenen + optionale Attribute.** Anwendung → Fenster → (Dokument) →
  Ziel, je Ebene Rolle + Name, wo vorhanden ergänzt um `id`. Keine Objektpfade, keine
  namenlosen Zwischenknoten.
- **Auslösen über Aktion statt Mausklick** ist der Normalfall; die Koordinaten bleiben
  Rückfall (Kette aus §21). Unter Wayland ist das der einzige Weg (Befund 7).
- **Barrierefreiheit muss eingeschaltet sein**, sonst fehlt Firefox. Repeato muss das
  erkennen, anbieten und erklären, dass bereits laufende Programme neu gestartet werden
  müssen.
- **Warten und erneut fragen** ist Pflicht, weil Firefox seinen Zwischenspeicher verzögert
  füllt.


## 36. `CLICK_ELEMENT`: Klick auf ein erkanntes Bedienelement (Roadmap-Stufe 2, S21 ab 2026-12-18)

Zweite Stufe der Roadmap „Bedienelemente erkennen“ (§21), aufbauend auf den Befunden des
AT-SPI-Spikes (§35). **Status: S21 umgesetzt und abgenommen 2026-12-18, S22 am 2026-12-21.**

### Ziel

Ein Klickschritt merkt sich, *welches* Element er trifft (Rolle, Name, ggf. HTML-`id`), und
löst es bei der Wiedergabe über AT-SPI aus. Wird das Element nicht gefunden, klickt Repeato
wie bisher auf die gespeicherten Koordinaten. Bestehende Makros laufen unverändert.

### Schnitt in zwei Slices

- **S21 — Wiedergabe:** Aktionstyp, Dateiformat, Suche und Auslösen, Rückfall, Anzeige,
  Barrierefreiheit einschalten. Benutzbar mit von Hand geschriebenem Selektor — wie S2
  („handgeschriebenes JSON steuert die echte Maus“).
- **S22 — Aufnahme:** Der Recorder ermittelt beim Klick das Element unter dem Mauszeiger und
  speichert den Selektor automatisch mit.

Grund für die Trennung: Wiedergabe ist durch den Spike abgesichert, die Element-Ermittlung am
Punkt nicht (§35, Befund 5). S22 bekommt so eine eigene Abnahme, und scheitert sie, bleibt
S21 trotzdem nutzbar.

### Dateiformat (Vorschlag)

Neuer Typ `CLICK_ELEMENT`, erbt alle Felder von `CLICK` (`x`, `y`, `screen`, `button`,
`count`) — das sind die Rückfall-Koordinaten. Dazu der Selektor als Liste von Ebenen, je ein
kleines Objekt statt eines Selektor-Strings, damit Namen mit `>` oder `"` beim Editieren von
Hand nicht maskiert werden müssen:

```json
{ "type": "CLICK_ELEMENT", "delay": 400, "x": 0.41, "y": 0.33, "screen": 0, "button": "LEFT",
  "element": [
    { "role": "application", "name": "Firefox" },
    { "role": "document web", "name": "Spike-Testseite" },
    { "role": "push button", "name": "Klick mich", "id": "b" }
  ],
  "timeout": 3000 }
```

- **Ebenen sind Vorfahren, keine direkten Kinder:** Jede Ebene wird irgendwo unterhalb der
  vorigen gesucht. So stehen nur benannte Ebenen im Selektor (§35, Befund 3), und man kann
  Ebenen von Hand löschen, um den Selektor toleranter zu machen.
- **Kein Fenstertitel** (`frame`) im aufgenommenen Selektor — er enthält Dokument- oder
  Seitennamen und ändert sich ständig. Erste Ebene ist immer die Anwendung.
- Vergleich: Rolle exakt, Name exakt, `id` exakt (nur wenn angegeben). Nur Elemente mit
  Zustand `showing`.
- **Mehrere Treffer:** gewählt wird der, dessen Mittelpunkt den gespeicherten Koordinaten am
  nächsten liegt (sofern AT-SPI Bildschirmkoordinaten liefert), sonst der erste in Baumreihenfolge.
- `timeout` optional, Standard 3000 ms: so lange wird gesucht und erneut gefragt (Firefox
  füllt seinen Zwischenspeicher verzögert, §35 Befund 2b).
- `formatVersion` bleibt — der Typ ist additiv (Invariante 3).

### Wiedergabe: Entscheidungskette (Kern, `ElementClickPlanner` o. ä.)

1. **Auslösen per AT-SPI-Aktion** (`click`/`press`/`activate`/`jump`, sonst Aktion 0), wenn:
   Element gefunden, linke Taste, `count == 1`, **keine Taste gedrückt gehalten**.
2. **Sonst Rückfall auf die gespeicherten Koordinaten** — mit Eintrag in
   `PlaybackResult.warnings` („Element … nicht gefunden, Koordinaten verwendet“).
   Gründe: nicht gefunden nach `timeout`, Barrierefreiheit aus, Windows, Rechtsklick,
   Doppelklick, Modifier gehalten (Strg+Klick ginge per Aktion verloren).

Korrektheitsfallen: Modifier-Cleanup und Echo-Unterdrückung bleiben unberührt — ein
AT-SPI-Auslösen erzeugt keine Eingabeereignisse. Wartezeit beim Suchen über die
einspeisbare `TimeSource`, Not-Aus bricht die Suche ab. Dry-Run sucht das Element, löst
aber nicht aus, und protokolliert das Ergebnis.

### Architektur

- **Port im Kern:** `ElementTree` (Paket `org.repeato.element`), schmal: Anwendungen am Bus,
  Kinder eines Knotens, Rolle/Name/Attribute/Zustände/Rechteck/Aktionen eines Knotens,
  `doAction`, `isAccessibilityEnabled`/`enableAccessibility`. `ElementTree.NONE` für
  Windows und für Tests ohne Bus.
- **Kern:** `ElementSelector` (Modell + JSON), `SelectorMatcher` (Suche im Baum, Auswahl bei
  mehreren Treffern), `ElementLocator` (Suchen mit Wiederholung bis `timeout`),
  Entscheidungskette im `Player`. Alles gegen einen nachgebauten Baum (`FakeElementTree`)
  per TDD testbar.
- **Adapter:** `backend/atspi/AtSpiElementTree` über `dbus-java` 5.2.2
  (`dbus-java-core` + `dbus-java-transport-native-unixsocket`, MIT, keine nativen
  Bibliotheken). Nur Übersetzung (Invariante 4). Verbindungsfehler → verhält sich wie `NONE`.
- **Build:** Shade-Plugin braucht den `ServicesResourceTransformer` (dbus-java lädt den
  Transport per `ServiceLoader`); Modulliste der schlanken `.deb`-Runtime (§34) prüfen.

### Oberfläche (S21)

- Schrittliste: `CLICK_ELEMENT` zeigt Rolle und Name des Ziels, z. B.
  `Klick → push button „Klick mich“ (Firefox)`.
- Schritt-Editor: Selektor **nur anzeigen** (Bearbeiten ist Stufe 3), Koordinaten wie bei
  `CLICK` editierbar, Knopf „In normalen Klick umwandeln“.
- Einstellungen (nur Linux): Schalter „Bedienelemente erkennen“, zeigt den Zustand von
  `org.a11y.Status.IsEnabled` und schaltet ihn ein — mit dem Hinweis, dass bereits laufende
  Programme (v. a. Firefox) neu gestartet werden müssen (§35 Befund 6).

### Aufnahme (S22)

- Neue Recorder-Schnittstelle `ElementProbe.at(x, y)` → Selektor oder `null`, aufgerufen in
  `onMouseDown` neben dem Screenshot, außerhalb der Sperre, mit Zeitbudget (Vorschlag 300 ms).
- Ermittlung im Kern: aktives Fenster (Zustand `active`) suchen, Baum nur dort absteigen, wo
  das Rechteck den Punkt enthält, tiefstes Element mit Aktion wählen, daraus den Selektor
  bauen (Anwendung + benannte Vorfahren ab `document web` bzw. unterhalb des Fensters + Ziel).
  `GetAccessibleAtPoint` wird nicht verwendet (§35 Befund 5).
- **Nur bei Bildschirmkoordinaten:** Meldet das aktive Fenster seine Position als `0,0`
  (GTK4 meldet fensterrelativ), wird kein Selektor gespeichert — der Schritt bleibt `CLICK`.
- Der `Compactor` macht aus einem Links-Einfachklick mit Selektor ein `CLICK_ELEMENT`;
  Drags, Rechts- und Doppelklicks bleiben unverändert.
- Aufnahme läuft ohnehin nur unter Xorg (JNativeHook).

**Präzisierungen vor der Umsetzung (vom Nutzer freigegeben 2026-12-21)** — sie gehen den
Punkten oben vor:

- **Suche im Hintergrund statt im Hook-Callback**, Budget 1 s je Klick ab dem Klick. 300 ms im
  Callback verfälschten die Zeitstempel aller folgenden Ereignisse und damit Pausen und
  Doppelklick-Erkennung. Beim Stoppen wird höchstens so lange auf offene Suchen gewartet.
- **Textfelder bleiben `CLICK`:** Ob ein Auslösen per AT-SPI den Tastaturfokus setzt, ist nicht
  gesichert — folgender Text könnte im falschen Fenster landen.
- **Klicks mit gehaltener Taste bleiben `CLICK`** — die Wiedergabe fiele sonst jedes Mal mit
  Warnung auf die Koordinaten zurück.
- **Kein Selektor bei Skalierung ≠ 100 %:** Umrechnung AT-SPI ↔ physische Pixel ungeklärt.
- **Gegenprobe:** Der fertige Selektor wird mit dem `SelectorMatcher` gesucht; findet er nicht
  dasselbe Element, wird er verworfen. Ebenso, wenn das Fenster danach nicht mehr aktiv ist —
  dann galt der Klick vermutlich einem anderen Fenster, das das aktive überdeckt.
- **Überlappen sich Elemente**, gewinnt das letzte in Baumreihenfolge: Nachfahren stehen dort
  nach ihren Vorfahren, und später Gezeichnetes (Dialoge) liegt oben.
- **Der Seitentitel bleibt im Selektor.** Er schützt vor gleichnamigen Buttons auf der falschen
  Seite; bei wechselnden Titeln („(3) Posteingang“) greift nach dem `timeout` der Rückfall.

### Bewusst nicht in Stufe 2

- Text per `EditableText` setzen (`TYPE_TEXT` ins Element) — eigener Schritt später.
- GTK4-Aufnahme (bräuchte die Fensterposition über X11).
- Klick auf die Element-Mitte als Zwischenstufe zwischen Aktion und Koordinaten
  (DPI-Umrechnung AT-SPI ↔ physische Pixel ungeklärt).
- Windows UI Automation.
- Selektor bearbeiten, Element-Picker (Stufe 3), unscharfe Namensvergleiche.

### Risiken

- Element-Ermittlung am Punkt (S22) ist ungetestet; Firefox lieferte bei der ersten Abfrage
  `-1,-1` (§35 Befund 2b). Deshalb zuerst S21, dann früh in S22 manuell prüfen.
- Dauer der Suche: ganzer Firefox-Baum ≈ 600 ms; mit Abstieg nur unter der Anwendung aus der
  ersten Ebene sollte es deutlich schneller gehen.
- Snap-Firefox + AppArmor beim Entwickeln aus VS Code (§35 Befund 2a): manuelle Tests aus
  dem GNOME-Terminal starten.

### Mit dem Nutzer entschieden (2026-12-18)

1. Eigener Typ `CLICK_ELEMENT` (nicht ein Feld `element` am bestehenden `CLICK`).
2. Selektor als Liste von Objekten `{role, name, id}`, nicht als String.
3. Rückfall auf die Koordinaten immer, mit Warnung im Wiedergabe-Ergebnis. Eine Option
   „Abbrechen, wenn Element fehlt“ gibt es in S21 nicht.
4. Barrierefreiheit wird nur in den Einstellungen eingeschaltet, keine Rückfrage beim Start.

### Umsetzung S21 (2026-12-18)

- Port heißt `ElementTree` (Anwendungen, Barrierefreiheit lesen/setzen) mit Knoten
  `Element`; `ElementTree.NONE` unter Windows. Ausgewählt in `Main` über `os.name`.
- `TimeSource` hat eine Default-Methode `millis()` bekommen, damit der Such-Timeout die Dauer
  der Suche selbst mitzählt; die Test-Uhr zählt nur die Pausen.
- Suche alle 250 ms; `timeout: 0` heißt genau ein Suchlauf. Obergrenze 5000 Knoten pro Suche.
- Warnungen haben die Form „Element push button „OK“ (App): <Grund> — Klick auf die
  gespeicherten Koordinaten“. Ist die Barrierefreiheit aus, steht das im Grund.
- Die Rückfall-Koordinaten dienen auch als Bezugspunkt bei mehreren Treffern. Sie sind
  physische Pixel, AT-SPI liefert vermutlich logische — bei Skalierung ≠ 100 % ist der
  Abstandsvergleich nur ungefähr, reicht zum Unterscheiden aber aus.
- **Gefunden:** gnome-shell meldet für ausgeblendete Elemente `INT_MIN` als Rechteck;
  `Bounds.isValid()` verwirft das. dbus-java braucht in der gebündelten Runtime zusätzlich
  `jdk.net` und `jdk.security.auth` (`packaging/runtime-modules.txt`).
- Der Schalter „Bedienelemente erkennen“ ist kein Repeato-Einstellungswert, sondern zeigt
  und setzt `org.a11y.Status.IsEnabled`; er erscheint nur, wenn der Accessibility-Bus
  erreichbar ist.
- **Aus der Abnahme:** „In normalen Klick umwandeln“ übernimmt die gespeicherten
  Rückfall-Koordinaten, nicht die aktuelle Position des Elements. Bei von Hand
  geschriebenen Selektoren sind das Platzhalter (in der Abnahme (5, 5) → GNOME-Aktivitäten-Ecke);
  ab S22 stammen sie aus der Aufnahme und treffen das Element. Die Position beim Umwandeln
  neu abzufragen gehört zu Stufe 3 (Element-Picker).

### Befunde S22

- **`Action.GetActions` liefert übersetzte Namen** („Klicken“ statt `click`), Firefox dort sogar
  nur das Tastenkürzel (`;;`). Technische Namen gibt es nur über `Action.GetName(i)`. In S21
  blieb das unbemerkt, weil die Wiedergabe ersatzweise Aktion 0 auslöst.
- **Chromium/Electron** nennt die Aktion `doDefault` und meldet sie auch am Fenster selbst. Sie
  taugt nicht als Merkmal für ein Klickziel; Klicks dort bleiben `CLICK`.
- **Verdecktes Zielfenster bei der Wiedergabe** (aus der Abnahme): Element-Klicks treffen auch
  dann, gewöhnliche Klicks und Tastatureingaben desselben Makros landen aber im Fenster, das
  darüber liegt. Das Zielfenster vorher nach vorn zu holen, wäre ein eigener Slice.

---

## 37. Bugfix: Dateirechte und Zeitplaner (S23, umgesetzt 2026-12-21)

Behebt KI-1 und KI-2 aus der Bestandsaufnahme (`docs/PROGRESS.md`, „Known Issues“).

### KI-1: `~/.repeato/` nur für den Besitzer

**Ursache:** Logback legt `~/.repeato/logs/` beim Laden von `Main` an, also vor dem `Store`. Der
hielt das Verzeichnis dann für vorhanden und setzte die Rechte aus §12 nie.

**Entscheidung:** `Store.ensureInitialized` prüft `~/.repeato/` bei jedem Start und setzt `700`,
sobald Gruppe oder andere irgendein Recht haben. Das hängt nicht von der Startreihenfolge ab und
repariert auch bestehende Installationen (vom Nutzer freigegeben 2026-12-21).

- Ein eigenes Makroverzeichnis (§15) wird weiterhin nur beim Anlegen eingeschränkt — es kann
  absichtlich geteilt sein.
- **Windows unverändert:** Das Benutzerprofil ist dort üblicherweise schon geschützt, und eine
  ACL bei jedem Start wäre auf der Entwicklungsmaschine nicht testbar.

### KI-2: Zeitplaner überlebt Laufzeitfehler

**Ursache:** `scheduleWithFixedDelay` beendet eine Aufgabe nach einer Exception ohne Meldung. Ein
Wochenplan ohne Wochentag in einer von Hand bearbeiteten `schedule.json` genügte.

- `ScheduleCalculator` liefert ohne Wochentag „kein nächster Lauf“ statt einer Exception. Davon
  profitieren auch die beiden Zeitplan-Tabellen.
- `Scheduler.tick` fängt `RuntimeException` je Eintrag, loggt sie mit Stacktrace und prüft die
  übrigen weiter. Gemeldet wird über `Listener.onFailed` (Statuszeile), je Eintrag nur einmal
  bis zum nächsten `reload` — sonst käme alle 20 s eine Meldung.

### Bewusst nicht enthalten

- KI-3 bis KI-10, auch der globale `UncaughtExceptionHandler`.
- Ein Wochenplan ohne Wochentag erscheint in den Tabellen als „abgelaufen“, ohne eigenen Hinweis
  (seit S24 „unvollständig“, §38).

---

## 38. Bugfix: Unvollständige, von Hand bearbeitete Dateien (S24, umgesetzt 2026-12-21)

Behebt KI-11 und KI-12. Die Editierbarkeit von Hand ist Kernanforderung (§5), also darf eine
unvollständige Datei weder den Start noch einen Dialog verhindern.

### Entscheidung: ergänzen beim Lesen

Die Codecs liefern nie `null`-Listen. Das ist eine Stelle statt einer Prüfung an jeder
Verwendung. Zurückgeschrieben wird erst beim Speichern.

- **Makro:** fehlende `actions` und `recordedScreens` werden leere Listen, ein fehlender
  `coordinateMode` wird `SCREEN_RELATIVE` (§6). Eine leere Datei oder ein leerer Schritt ergibt
  eine `IOException` mit klarer Meldung — einen Schritt stillschweigend zu verwerfen, würde ihn
  beim nächsten Speichern löschen.
- **Zeitplan:** Eine leere `schedule.json` ergibt eine `IOException`, die `Main` und die Dialoge
  schon behandeln; vorher verhinderte sie den Start. Fehlende `entries` werden eine leere Liste,
  leere Einträge (`null`) werden übergangen, sie enthalten nichts.

### Zeitplan-Dialoge

- `ScheduleCalculator.isComplete` prüft, was die Wiederholungsart braucht: Uhrzeit, Datum
  („einmalig“) oder mindestens ein Tag („wöchentlich“).
- Die Tabellen zeigen sonst „unvollständig“ als nächsten Lauf. Der Bearbeiten-Dialog öffnet sich
  mit den Vorgaben eines neuen Eintrags, dort lässt sich der Eintrag reparieren.
- Der Zeitplaner meldet solche Einträge weiterhin wie in §37.

### Bewusst nicht enthalten

- Einträge ohne `macroPath` oder `id` (KI-13): betreffen auch Umbenennen und Löschen.

---

## 39. Bugfix: „Wiedergabe“ spielt immer das angezeigte Makro (S25, umgesetzt 2026-12-21)

Behebt KI-14 und zwei verwandte Fehler, die beim Planen und Prüfen auffielen.

- **Ladefehler:** Lässt sich ein angeklicktes Makro nicht laden, wird der Editor geleert
  (`MainFrame.unloadMacro`), die Markierung im Baum bleibt. Vorher blieb das zuvor geladene Makro
  aktiv: Wiedergabe-Knopf und Hotkey spielten es ab, „Speichern“ schrieb hinein.
- **Makrowechsel im Countdown:** Makro samt ungespeicherten Änderungen, Pfad und Optionen werden
  beim Start des Countdowns festgehalten, nicht erst nach Ablauf gelesen.
- **Zweiter Start im Countdown** wird ignoriert. Vorher liefen dann zwei Wiedergaben parallel.
- Der Wiedergabe-Knopf wird nach Aufnahme oder Wiedergabe nur aktiv, wenn ein Makro geladen ist.

**Prüfung:** `MainFrame` ist UI und in der CI ohne Bildschirm nicht testbar. Die Fehler wurden vor
der Änderung mit einem Prüfskript im Dry-Run belegt, danach lief es ohne Abweichung.

### Bewusst nicht enthalten

- Ist eine Kategorie markiert, zeigt der Editor weiter das geladene Makro, und der Hotkey spielt es
  ab — Anzeige und Wiedergabe stimmen überein.
- Geplanter Lauf während einer laufenden Wiedergabe (KI-15).

---

## 40. Bugfix: Geplanter Lauf nur, wenn Repeato frei ist (S26, umgesetzt 2026-12-21)

Behebt KI-15. Vorher prüfte `MainFrame.triggerScheduledRun` nur auf ein offenes Vorwarnfenster: Ein
fälliger Lauf startete auch während einer Wiedergabe (zwei Läufe über denselben `Player`) oder
mitten in eine Aufnahme hinein.

### Entscheidungen (vom Nutzer freigegeben 2026-12-21)

- **Überspringen, nicht nachholen**, wenn bei Fälligkeit eine Aufnahme, eine Wiedergabe (auch
  pausiert) oder ein Countdown läuft. Gleicher Grund wie bei verpassten Läufen (§13): Ein Makro
  soll nicht unerwartet später loslaufen.
- **Sichtbar:** Log `info` und Statuszeile mit Grund. Das gilt auch für den zweiten von zwei
  gleichzeitig fälligen Einträgen, der vorher ohne Meldung entfiel.
- **Das Vorwarnfenster hat Vorrang:** Solange es offen ist, starten Aufnahme und Wiedergabe von
  Hand nicht; die Statuszeile verweist auf das Abbrechen dort.
- **Knöpfe ausgegraut** (Wunsch aus der Abnahme): „Aufnahme“ und „Wiedergabe“ sind gesperrt, solange
  nichts starten darf, auch bei geplanten Läufen und nach einem Makrowechsel währenddessen.
  `MainFrame.updateStartButtons` leitet das aus derselben Regel ab. Während einer Aufnahme bleibt
  der Aufnahme-Knopf aktiv, er ist dann der Stopp-Knopf.
- **Aufnahme-Hotkey im Countdown** wird ignoriert, wie der zweite Wiedergabe-Start seit §39.

Die Regel steht in `control/StartGuard`, ohne Swing und damit automatisiert testbar. `MainFrame`
fragt sie an allen drei Startstellen auf dem EDT ab. Stoppen einer Aufnahme bleibt immer möglich.

### Bewusst nicht enthalten

- „Letzter Lauf“ in der Zeitplan-Übersicht zählt auch übersprungene Läufe, wie schon abgebrochene:
  Der `Scheduler` setzt `lastRunAt` vor dem Start.
- Offene modale Dialoge halten einen geplanten Lauf nicht auf (KI-18).

---

## 41. Bugfix: Aufnahme behält Pausen am Anfang und Ende (S27, umgesetzt 2026-12-22)

Behebt KI-19. Bisher kennt `Compactor.assignDelaysAndCollect` nur Zeiten zwischen zwei Schritten:
Der erste Schritt bekommt immer `delay: 0`, die Zeit nach dem letzten Schritt bis zum Stopp fehlt
ganz. Wer bewusst wartet, bevor er loslegt oder bevor er stoppt (etwa bis eine Anwendung geladen
hat), bekommt ein Makro, das diese Wartezeit nicht mehr kennt. Bei `RUN_MACRO` (§27) fehlt sie dann
mitten im Ablauf. Dazu streicht `Recorder.removeTrailingClick` (§28) beim Stopp per Klick die
gesamte Mausbewegung seit der letzten anderen Eingabe, also auch echte Bewegungen.

### Entscheidungen (mit dem Nutzer entschieden 2026-12-22)

- **Pause am Anfang:** Zeit vom Start der Aufnahme (Ende des Countdowns) bis zum ersten Schritt
  wird zum `delay` des ersten Schritts. Kein neues Feld, der Player wartet dieses `delay` schon ab.
- **Pause am Ende:** Zeit vom Ende des letzten Schritts bis zum Stopp wird ein `WAIT`-Schritt am
  Makroende, **immer**, sobald sie größer als 0 ms ist. Kein Schwellwert: Delay-Kappung und
  Geschwindigkeitsfaktor greifen beim Abspielen auch hier, und der Schritt lässt sich im Editor
  löschen. Ein Feld auf Makro-Ebene wäre eine Formatänderung (§5) und weniger sichtbar.
- **Ende der Aufnahme** ist
  - beim Stopp per Hotkey oder Not-Aus der Zeitpunkt des Stopps,
  - beim Stopp per Klick der Zeitpunkt des ersten gestrichenen Ereignisses, also der Beginn der
    Anfahrt zum Stopp-Knopf. Die Anfahrt selbst ist keine Wartezeit des Makros.
- **Anfahrt zum Stopp-Knopf (ändert §28, Schritt 4):** Gestrichen wird nur die Bewegung nach dem
  letzten **Stillstand der Maus von mindestens 500 ms** (`Recorder.APPROACH_STANDSTILL_MS`).
  Maßgeblich sind die Abstände zwischen aufeinanderfolgenden Ereignissen vor der Anfahrt; der
  Abstand zwischen letzter Bewegung und dem Stopp-Klick zählt nicht (wer kurz auf dem Knopf
  verharrt, behält sonst die Anfahrt im Makro). Geht eine echte Bewegung ohne Halt in die Anfahrt
  über, fällt sie wie bisher ganz weg.
- **Leere Aufnahme bleibt leer:** Ohne Ereignisse wird wie bisher nichts gespeichert, auch nicht
  ein einzelnes `WAIT`.

### Umsetzung

- `Recorder` merkt sich den Startzeitpunkt (`Clock` beim Anlegen und bei `reset()`) und bekommt
  `stop()`, das den Stopp-Zeitpunkt festhält. `removeTrailingClick()` merkt sich den Zeitpunkt des
  ersten gestrichenen Ereignisses; jedes später aufgezeichnete Ereignis hebt diese Marke wieder auf
  (Fall „Verwerfen“ → „Weiter aufnehmen“, §28). `startedAt()` und `endedAt()` liefern die Grenzen.
- `Compactor.compactRecording` bekommt Start und Ende mit. Die erste Aktion erhält
  `start − startedAt` als `delay`, am Ende folgt bei `endedAt − Ende des letzten Schritts > 0` ein
  `WAIT`. `Compactor.compact` (ohne Grenzen) bleibt wie bisher.
- `MainFrame.endRecording` ruft `recorder.stop()` auf, `stopRecording` reicht die Grenzen an den
  Compactor weiter. Nur Übersetzung, keine Logik.

### Tests (TDD)

`CompactorTest`: Pause am Anfang wird `delay` des ersten Schritts; Pause am Ende wird `WAIT` mit
richtigem `delay`; Ende gleich letztem Schritt erzeugt kein `WAIT`; Ende einer `MOVE`-Bewegung
zählt ab dem letzten Pfadpunkt. `RecorderTest`: `startedAt`/`endedAt` bei Stopp per Hotkey; Stopp
per Klick nach Stillstand behält die Bewegung davor; ohne Stillstand wie bisher alles gestrichen;
Verharren auf dem Knopf streicht trotzdem die Anfahrt; `endedAt` ist der Beginn der Anfahrt;
nach „Weiter aufnehmen“ gilt wieder der Stopp-Zeitpunkt.

### Bewusst nicht enthalten

- **Bereits gespeicherte Makros** bekommen keine Pausen nachträglich.
- **Hotkey-Stopp:** Die Zeit, in der die Tasten des Stopp-Hotkeys gedrückt werden, zählt mit zur
  Pause am Ende (wenige hundert Millisekunden).
- **Offene Verwerfen-Rückfrage:** Die Zeit, in der sie offen war, bleibt bei „Weiter aufnehmen“
  wie bisher als Wartezeit vor dem nächsten Schritt im Makro.

---

## 42. Bugfix: Rechtsklick wird als Rechtsklick aufgenommen (S28, umgesetzt 2026-12-22)

Behebt KI-20. `JNativeHookMouseMapping.canonicalButton` ordnet `NativeMouseEvent.BUTTON2` der
mittleren und `BUTTON3` der rechten Taste zu, so wie AWT (`InputEvent.BUTTON2/3`) und X11 zählen.
JNativeHook (libuiohook) zählt aber auf allen Plattformen nach Windows-Art: `BUTTON2` ist die
rechte, `BUTTON3` die mittlere Taste. Unter X11 tauscht libuiohook die X-Tasten 2 und 3 dafür
selbst. Folge: Ein Rechtsklick wird als `"button": "MIDDLE"` gespeichert, ein Mittelklick als
`"RIGHT"`. Beleg aus der S27-Abnahme: Im Testmakro mit Rechtsklick steht `MIDDLE`, in keinem Makro
kommt `RIGHT` vor. Der bestehende Test `JNativeHookMouseMappingTest` hat die falsche Zuordnung
festgeschrieben, deshalb fiel der Fehler bei `mvn test` nicht auf. Die Abnahme von Punkt 1 (§18)
hat nur geprüft, dass Klicks aufgezeichnet werden, nicht mit welcher Taste.

Die Wiedergabe ist nicht betroffen: `RobotInputSink` übersetzt `RIGHT` richtig in
`InputEvent.BUTTON3_DOWN_MASK` (AWT-Zählung). Falsch ist nur die Aufnahme.

### Entscheidungen

- **Fix im Adapter:** `BUTTON2 → RIGHT`, `BUTTON3 → MIDDLE`. Ein Kommentar an der Methode nennt
  die abweichende Zählung von JNativeHook gegenüber AWT, damit niemand sie „angleicht“.
- **Keine Migration gespeicherter Makros.** Ob ein gespeichertes `MIDDLE` ein vertauschter
  Rechtsklick ist oder von Hand eingetragen wurde, lässt sich aus der Datei nicht erkennen. Eine
  automatische Umschreibung würde von Hand bearbeitete Dateien verfälschen (Editierbarkeit, §5).
  Betroffene Makros nimmt der Nutzer neu auf oder ändert `"button"` von Hand.
- Kein neues Feld, keine Formatänderung.

### Tests (TDD)

`JNativeHookMouseMappingTest.uebersetztDieDreiUnterstuetztenTasten` erwartet `BUTTON2 → RIGHT`
und `BUTTON3 → MIDDLE`. Erst den Test ändern und das Fehlschlagen bestätigen, dann den Adapter.

### Manuelle Abnahme

In einer Xorg-Sitzung (und wenn möglich unter Windows): Rechtsklick aufnehmen, im JSON steht
`"RIGHT"`; Mittelklick aufnehmen, im JSON steht `"MIDDLE"`; Wiedergabe des Rechtsklicks öffnet das
Kontextmenü. Punkt 1 der Abnahmeliste gilt damit als nachgeprüft.

### Bewusst nicht enthalten

- **Bereits gespeicherte Makros** werden nicht umgeschrieben (siehe oben).
- **Maustasten 4 und 5** bleiben wie bisher unberücksichtigt.

---

## 43. Fehler & Logging nachziehen, Teil Kern (S29, ab 2026-12-22)

Behebt KI-6 bis KI-9: Abweichungen des Kerns vom Fehler- und Logging-Konzept in
`docs/VISION.md`. Teil UI (KI-3 bis KI-5, Meldungen in `MainFrame`, `Main` und den Dialogen)
folgt als eigener Slice S30 mit eigenem Plan. Grund für die Teilung: Der Kern-Teil ist vollständig
automatisiert testbar, der UI-Teil hat rund 20 Meldestellen und braucht eine lange manuelle
Abnahme. Getrennt bleiben beide PRs klein und für sich revertierbar (mit dem Nutzer entschieden
2026-12-22).

Bestandsaufnahme neu auf `ede4277` gemacht, die Zeilennummern in den Known Issues stammen von
`dc0fcbf`. Pfade relativ zu `src/main/java/org/repeato/`.

### KI-6 · Stacktrace im Player

- `Player.play`, `catch (RuntimeException e)`: Die Exception wird behalten und im abschließenden
  `log.error("Wiedergabe beendet mit Fehler: …")` als letztes Argument übergeben. Eine Zeile mit
  Stacktrace, kein zweiter Log-Eintrag.
- `errorMessage` ist nie `null`: Hat die Exception keine Nachricht, steht dort ihr einfacher
  Klassenname (etwa `NullPointerException`). Das `PlaybackResult` geht in die Statuszeile, und
  „Fehler: null“ hilft dort niemandem.
- Vorprüfung `MacroLinkException`: `log.error("Wiedergabe nicht gestartet: {}", macroLabel, e)`
  statt nur `e.getMessage()`. Mit KI-7 enthält der Stacktrace dann auch die Ursache, etwa die
  `IOException` beim Lesen des aufgerufenen Makros.

### KI-7 · Ursache in `MacroLinkException`

- Zusätzlicher Konstruktor `MacroLinkException(String message, Throwable cause)`.
- `MacroLinker.load` gibt in allen drei `catch`-Zweigen (`NoSuchFileException`, `IOException`,
  `IllegalArgumentException`) das Original als `cause` mit. Die Nachrichten bleiben gleich.
- Zyklen und fehlende Ziele ohne Exception als Auslöser bleiben beim Konstruktor ohne `cause`.

### KI-8 · Verschluckte Fehler begründen

| Stelle | Änderung |
|---|---|
| `backend/robot/RobotInputSink.getClipboardText` | Kommentar: Inhalt ist kein Text → wie leer behandeln, Sichern der Zwischenablage ist best-effort (§17). Kein Log, der Inhalt darf ohnehin nicht hinein. |
| `autostart/AutostartInstallers.runningJarPath` | Das ist ein Rückfall, also `log.warn` mit Exception (VISION: „Rückfall genutzt“) plus Kommentar. Die Klasse bekommt dafür einen Logger. |
| `player/Player.play`, `addShutdownHook` | Kommentar: JVM fährt bereits herunter, das Aufräumen läuft ohnehin im `finally`. |
| `ui/ActionTableModel.loadScaledIcon` | Neu gefunden. Kommentar: Vorschaubild ist entbehrlich (§11), die Zeile bleibt ohne Bild. |

Geprüft und schon konform, weil der Grund im Javadoc der Methode oder Klasse steht:
`Player.readClipboard`, `SelectorMatcher`, `DeletionImpact.referencePath`. Die Parser-Rückfälle in
`HotkeyText` und `ControlCenter` verschlucken keinen Fehler. Sie übersetzen eine ungültige Eingabe
in einen dokumentierten Rückgabewert.

### KI-9 · Globaler `UncaughtExceptionHandler`

- Neue Klasse `platform/UncaughtExceptionLogger implements Thread.UncaughtExceptionHandler`:
  `log.error("Unbehandelter Fehler im Thread {}", thread.getName(), e)`. Ohne Swing, damit testbar.
  Eine eigene Klasse statt eines Lambdas in `Main`, weil `Main` nicht unter Test steht.
- `Main.main` setzt sie als erste Anweisung per `Thread.setDefaultUncaughtExceptionHandler`. Das
  deckt auch den EDT ab: Seit Java 7 landen dort unbehandelte Exceptions beim Handler des Threads.
- **Nur loggen, keine Meldung an den Nutzer.** Ein Dialog aus dem Handler heraus kann bei einem
  Fehler im Zeichnen eine Dialogflut auslösen. Meldungen sind Sache der Stellen, die fangen (S30).

### Tests (TDD)

Hilfsklasse `LogCapture` im Testcode: hängt einen Logback-`ListAppender` an einen Logger und
entfernt ihn wieder (`AutoCloseable`). Logback ist schon Abhängigkeit, es kommt nichts Neues dazu.

- `PlayerTest`: Wirft die Senke eine `RuntimeException`, enthält der `error`-Eintrag die Exception
  (Stacktrace). Wirft sie eine Exception ohne Nachricht, ist `errorMessage` deren Klassenname. Bei
  gescheiterter Vorprüfung enthält der Log-Eintrag die `MacroLinkException`.
- `MacroLinkerTest`: Bei nicht lesbarem Ziel (`IOException`), fehlendem Ziel
  (`NoSuchFileException`) und ungültigem Verweis ist die Original-Exception die `cause`.
- `UncaughtExceptionLoggerTest`: Ein Aufruf erzeugt einen `error`-Eintrag mit Threadname und
  Exception.

`AutostartInstallers.runningJarPath` und die Kommentare sind nicht sinnvoll automatisiert testbar,
weil der Rückfall nur bei einer fehlenden `CodeSource` greift.

### Manuelle Abnahme

Kurz, weil keine Oberfläche betroffen ist: Ein Makro mit `RUN_MACRO` auf ein nicht vorhandenes Ziel
starten. In der Statuszeile steht die gewohnte Meldung, im Log
(`~/.repeato/logs/repeato.log`) steht der Eintrag mit Stacktrace. Der Start der App bleibt unverändert.

### Bewusst nicht enthalten

- **KI-3 bis KI-5** (Meldungen in der UI und beim Start): S30.
- **Keine Meldung an den Nutzer aus dem `UncaughtExceptionHandler`** (siehe oben).
- Exceptions, die ein `SwingWorker` oder ein `ScheduledExecutorService` im `Future` festhält,
  erreichen den Handler nicht. Der Scheduler fängt seit S23 selbst. Die Wiedergabe-`SwingWorker`
  in `MainFrame` gehört zu S30.

## 44. Fehler & Logging nachziehen, Teil UI (S30, ab 2026-12-23)

Behebt KI-3 bis KI-5: In der UI und beim Start gefangene Fehler, die nicht geloggt oder dem
Nutzer nicht gemeldet werden (`docs/VISION.md`, „Dem Nutzer melden“). Fortsetzung von §43.
Bestandsaufnahme auf `04635a8`, Pfade relativ zu `src/main/java/org/repeato/`.

### Zwei zentrale Meldewege in `MainFrame`

- `reportFailure(String was, Exception e)`: `log.warn` mit Exception, dann Fehlerdialog
  (Titel „Fehler“, `ERROR_MESSAGE`, wie schon beim Autostart). Für Änderungen, die nicht
  gespeichert oder ausgeführt wurden.
- `reportStatusFailure(String was, Exception e)`: `log.warn` mit Exception, dann Statuszeile. Für
  Laden und Anzeigen, nicht verfügbare Funktionen und gescheiterte Nebenschritte.
- Beide ersetzen `setStatus(String prefix, IOException e)`. Dieser Helfer entfällt, damit es
  keinen Meldeweg ohne Log-Eintrag mehr gibt.
- Entscheidung: zwei private Methoden statt einer eigenen Melder-Klasse. Eine Klasse würde nur
  `JOptionPane` und `statusLabel` umhüllen, also Swing-Verdrahtung, die sich ohnehin nicht
  automatisiert testen lässt. Das löst kein konkretes Problem (CLAUDE.md: im Zweifel einfacher).
- Nachgezogen im Refactoring (2026-12-25): Der Weg „Log und Dialog“ stand danach sechsmal da, weil
  auch `ScheduleDialog` und `ScheduleOverviewDialog` ihn brauchen. Er liegt jetzt in der statischen
  Methode `ui/ErrorDialog.show(parent, log, prefix, e)`, die auch `reportFailure` nutzt. Der Logger
  kommt vom Aufrufer, damit im Log die richtige Klasse steht. Die Statuszeile bleibt privat in `MainFrame`.
- Neue reine Textklasse `ui/ErrorText` (ohne Swing, wie `HtmlText`):
  `ErrorText.describe(String prefix, Throwable e)`. Ist `e` eine `ExecutionException` mit Ursache,
  wird die Ursache beschrieben. Hat die Exception keine oder nur eine leere Nachricht, steht ihr
  einfacher Klassenname da. „Fehler: null“ verschwindet so auch aus der UI (wie §43 für den Player).

### KI-3 und KI-4 · Dialog, weil eine Änderung nicht gespeichert oder ausgeführt wurde

- `deleteEntry`: Vorprüfung („Löschen nicht möglich“) und Ausführung („Löschen fehlgeschlagen“).
- `editNameAndDescription`: Umbenennen fehlgeschlagen, Beschreibung nicht gespeichert.
  Bricht schon das Lesen der alten Beschreibung ab, öffnet sich der Bearbeiten-Dialog nicht: auch
  das wird per Dialog gemeldet, weil der Nutzer eine Änderung angestoßen hat.
- Verschieben fehlgeschlagen; Zeitplan-Einträge nach Umbenennen oder Verschieben nicht
  nachgezogen. Hier ist ein Dialog nötig, weil sonst verwaiste Einträge unbemerkt zurückbleiben.
- Aufnahme speichern, Speichern, Überschreiben nach externer Änderung.
- `trySaveSettings` (Theme, Kompaktmodus, Autostart-Schalter, Einstellungen-Dialog): Bisher nur
  Log, künftig Dialog. Liefert `true`/`false`, und „Einstellungen gespeichert“ erscheint nur bei Erfolg.

### KI-3 · Statuszeile, jetzt mit Log-Eintrag

- Makrobaum lesen, Makro laden, Makroliste für `RUN_MACRO` lesen.
- Wiedergabe ohne grafische Sitzung (`AWTException` beim Anlegen des `Player`).
- Wiedergabe-`SwingWorker.done()`: `get()` wirft eine `ExecutionException`. Sie wird mit
  `log.error` geloggt (VISION: Wiedergabe gescheitert), die Statuszeile zeigt die Ursache.
- Gelöscht, aber Screenshot-Ordner oder Zeitpläne nicht bereinigt: bleibt beim Warnungs-Zusatz
  in der Statuszeile, der Log-Eintrag existiert schon (Hauptaktion gelungen, Nebenschritt gescheitert).
- Klick-Screenshots nicht verfügbar: Das Log gibt es schon. Neu ist der Statustext „Aufnahme läuft …
  (ohne Klick-Screenshots)“, damit der Nutzer nicht erst nach der Aufnahme merkt, dass Bilder fehlen.
- `SettingsDialog.applyAccessibilitySwitch`: Der Dialog bleibt, dazu kommt `log.warn` mit Exception.
  Die Klasse bekommt dafür einen Logger.

- Bei der Umsetzung mitgenommen, weil es dieselbe Regel ist: Theme nicht setzbar (bisher nur Log)
  geht jetzt auch in die Statuszeile. Die schon gemeldeten Stellen (globaler Hook, Zeitpläne nach
  dem Löschen, Fehlerdialoge in `ScheduleDialog` und `ScheduleOverviewDialog`) bauen ihren Text
  über `ErrorText`, damit dort ebenfalls nie „null“ steht.

### KI-5 · Startfehler sichtbar machen

- `Main`: Makroverzeichnis nicht angelegt, Zeitplan nicht geladen, Einstellungen nicht lesbar
  (Standardwerte genutzt). `Main` loggt wie bisher und sammelt je einen kurzen Hinweis in einer
  Liste. `MainFrame.reportStartupNotices(List<String>)` zeigt sie nach dem Aufbau in der
  Statuszeile, mehrere mit „ · “ verbunden. Entscheidung Statuszeile statt Dialog: Die App läuft
  weiter, keine Änderung des Nutzers ist verloren gegangen, und ein Dialog vor dem ersten Fenster
  stört den Start aus dem Tray (VISION: „Laden gescheitert“ → Statuszeile).
- `Main.saveSettings` (Status „Hinweis gezeigt“ nicht gespeichert): ebenfalls Hinweis in der
  Statuszeile. Der Hinweis wurde gezeigt, nur der Nebenschritt ist gescheitert, er erscheint beim
  nächsten Start erneut.
- `ScheduleOverviewDialog.populateMacroCombo`: Dialog, weil die Übersicht keine Statuszeile hat.

### Tests (TDD)

- `ErrorTextTest`: Präfix plus Nachricht; `null`-Nachricht und leere Nachricht ergeben den
  Klassennamen; `ExecutionException` mit Ursache beschreibt die Ursache, ohne Ursache sich selbst.
- Alles andere ist Swing-Verdrahtung (Architekturregel 4) und wird manuell abgenommen. Die
  Branch-Coverage im testbaren Kern betrifft nur `ErrorText`.

### Manuelle Abnahme

In der Xorg-Sitzung oder unter Windows (dort statt `chmod` Eigenschaften → „Schreibgeschützt“ bzw.
Sicherheit). Repeato bauen und starten: `mvn package`, dann `java -jar target/repeato-*.jar`. Ein
zweites Terminal zeigt das Log mit: `tail -f ~/.repeato/logs/repeato.log`. Bei jedem Fehlerfall steht
dort eine `WARN`- oder `ERROR`-Zeile mit derselben Meldung, darunter der Stacktrace (`at …`-Zeilen).

**Vorbereitung (einmal):** Einstellungen sichern und ein Testmakro in eine eigene Kategorie legen.

```bash
cp ~/.repeato/settings.json ~/settings.json.bak
test -f ~/.repeato/schedule.json && cp ~/.repeato/schedule.json ~/schedule.json.bak
mkdir -p ~/.repeato/macros/Abnahme ~/.repeato/macros/Ziel
```

In Repeato ein kurzes Makro aufnehmen (zwei Klicks genügen), als `test` speichern und, falls es nicht schon in `Abnahme` liegt, per Rechtsklick → „Verschieben…“ dorthin legen.

**1 · Speichern scheitert → Dialog**
1. `chmod a-w ~/.repeato/macros/Abnahme/test.macro.json`
2. `test` im Baum wählen, im Schritt-Editor einen Wert ändern (etwa eine Wartezeit), „Speichern“.
3. Erwartet: Dialog „Fehler“ mit „Speichern fehlgeschlagen: … (Keine Berechtigung)“.
4. Im selben Zustand „Name und Beschreibung…“ (Rechtsklick auf `test`), nur die Beschreibung
   ändern, OK. Erwartet: Dialog „Beschreibung konnte nicht gespeichert werden: …“.
5. Zurücksetzen: `chmod u+w ~/.repeato/macros/Abnahme/test.macro.json`

**2 · Umbenennen, Verschieben, Löschen scheitern → Dialog**
1. `chmod a-w ~/.repeato/macros/Abnahme` (sperrt den Ordner, nicht die Datei)
2. Rechtsklick auf `test` → „Name und Beschreibung…“, neuen Namen eingeben, OK.
   Erwartet: Dialog „Umbenennen fehlgeschlagen: …“, im Baum heißt das Makro weiter `test`.
3. Rechtsklick → „Verschieben…“, Ziel `Ziel`. Erwartet: Dialog „Verschieben fehlgeschlagen: …“.
4. Rechtsklick → „Löschen…“, bestätigen. Erwartet: Dialog „Löschen von Abnahme/test.macro.json
   fehlgeschlagen: …“, das Makro bleibt im Baum.
5. Zurücksetzen: `chmod u+w ~/.repeato/macros/Abnahme`

**3 · Einstellungen nicht speicherbar → Dialog, kein falscher Erfolg**
1. `chmod a-w ~/.repeato/settings.json`
2. Menü „Ansicht“ → „Dunkles Thema“ umschalten. Erwartet: Das Theme wechselt, danach Dialog
   „Einstellungen konnten nicht gespeichert werden: …“.
3. Menü „Einstellungen“ → „Einstellungen…“, einen Wert ändern, „Speichern“. Erwartet: derselbe
   Dialog, und die Statuszeile zeigt **nicht** „Einstellungen gespeichert“.
4. Repeato beenden, `chmod u+w ~/.repeato/settings.json`

**4 · Kaputte Einstellungen beim Start → Statuszeile**
1. `echo '{ kaputt' > ~/.repeato/settings.json`, Repeato starten.
2. Erwartet: Die App startet mit Standardwerten. Der Erststart-Hinweis kann erscheinen, weil dessen
   Merker auch zurückgesetzt ist. Danach steht in der Statuszeile „Einstellungen nicht lesbar,
   Standardwerte genutzt: …“.
3. Repeato beenden, `cp ~/settings.json.bak ~/.repeato/settings.json`

**5 · Kaputter Zeitplan beim Start → Statuszeile**
1. `echo '{ kaputt' > ~/.repeato/schedule.json`, Repeato starten.
2. Erwartet: Statuszeile „Zeitplan konnte nicht geladen werden: …“. Öffnet man „Zeitplan“ →
   „Zeitplan-Übersicht…“, kommt wie bisher der Fehlerdialog, jetzt ohne „null“.
3. Repeato beenden. Gibt es `~/schedule.json.bak`: `cp ~/schedule.json.bak ~/.repeato/schedule.json`,
   sonst (vorher kein Zeitplan) `rm ~/.repeato/schedule.json`.

**6 · Normalbetrieb ohne neue Meldungen**
1. Repeato normal starten: Statuszeile ohne Fehlerhinweis, kein zusätzlicher Dialog.
2. `test` ändern und speichern, umbenennen, nach `Ziel` verschieben, abspielen, Theme umschalten:
   jeweils die gewohnte Erfolgsmeldung, kein Fehlerdialog, im Log keine neue `WARN`-Zeile.
3. Aufräumen: `test` in Repeato löschen (nimmt den Screenshot-Ordner `test.thumbs` mit), dann
   `rmdir ~/.repeato/macros/Abnahme ~/.repeato/macros/Ziel` und `rm -f ~/settings.json.bak ~/schedule.json.bak`.

### Bewusst nicht enthalten

- KI-10 (`.env` in `.gitignore`), KI-13, KI-16 bis KI-18.
- Kein Meldungsverlauf: Die Statuszeile zeigt weiter nur den letzten Stand, ältere Meldungen stehen im Log.
- Keine Meldung aus dem `UncaughtExceptionHandler` (§43).

## 45. Echter Linter statt reiner Kompilierprüfung (S31, ab 2026-12-25)

`CLAUDE.md` verlangte „Linter ohne Fehler“, der Hook führte aber nur `mvn compile` aus, und die CI
prüfte keinen Linter. Ziel: ein kleiner, fester Regelsatz, der den Build rot macht. Das Verhalten der
App ändert sich nicht.

### Entscheidungen

- **PMD** über das `maven-pmd-plugin` (3.28.0, bringt PMD 7.17.0 mit). Es findet toten Code und leere
  `catch`-Blöcke, passt also zu `docs/VISION.md` („kein stilles Verschlucken“). Nur ein Build-Plugin,
  nichts davon landet im JAR.
- Nicht gewählt: Checkstyle (vor allem Stil), SpotBugs (prüft Bytecode, langsamer; später möglich).
- **Regelsatz `config/pmd.xml`:** ungenutzte Importe, lokale Variablen, private Felder und Methoden;
  leere `catch`-Blöcke (ein begründender Kommentar genügt); `System.out`; `printStackTrace`.
  PMD übergeht Variablen, deren Name mit `unused` oder `ignored` beginnt.
- **PMD läuft in `mvn verify` und in der CI, nicht im Hook.** Vereinbart war: höchstens 20 Sekunden je
  Edit. Gemessen (zehn Läufe, Rechner B): 20 bis 59 Sekunden mit vollständigem Kompilieren, auch mit
  `-o` nie darunter. Der Hook bricht nach 60 Sekunden ab.
- **Hook** prüft weiter nur das Kompilieren, jetzt aber zuverlässig: Das `maven-compiler-plugin`
  übersah eine neu angelegte Datei („Nothing to compile“), ein Fehler darin blieb unbemerkt. Der Hook
  löscht deshalb vorher dessen Merkdatei und erzwingt so vollständiges Kompilieren. Bei Dateien
  außer `.java` und `pom.xml` läuft er nicht mehr.

### Bewusst nicht enthalten

- Formatierungsregeln, Coverage-Mindestwert in der CI, Linter für den Testcode.

### Manuelle Abnahme

`mvn verify`, dann `java -jar target/repeato-*.jar` in der Xorg-Sitzung: ein Makro aufnehmen und
abspielen. Erwartet: alles wie bisher.

---

## 46. CD, Teil Linux: Release-Entwurf mit `.deb` per Tag (S32, ab 2026-12-30)

Ein gepushter Tag `v<version>` erzeugt auf GitHub einen Release-Entwurf mit fertigem `.deb`.
Veröffentlicht wird weiter von Hand. Am Verhalten der App ändert sich nichts.

### Ablauf (`.github/workflows/release.yml`)

1. Auslöser sind nur Tags `v*`. Schreibrecht (`contents: write`) hat nur dieser Workflow, ein
   eigenes Secret braucht er nicht. `test.yml` ist ausdrücklich auf Leserechte beschränkt, weil das
   Repo öffentlich ist.
2. `packaging/check-tag.sh` vergleicht den Tag mit der Version in der `pom.xml`.
3. `mvn -B verify`, danach `packaging/build-deb.sh`. Das Skript ruft am Ende
   `packaging/check-deb.sh` auf, die Prüfung gilt damit auch für lokale Builds.
4. `gh release create --draft --verify-tag --generate-notes` mit dem `.deb` als Anhang.

### Entscheidungen

- **Fest `ubuntu-24.04` statt `ubuntu-latest`:** `latest` ist inzwischen 26.04. `jpackage` leitet die
  Paketabhängigkeiten vom Build-System ab, das Paket soll auch auf Rechner A (24.04) installierbar sein.
- **Abhängigkeiten absichern:** `jpackage` übergeht Bibliotheken, die auf dem Build-System fehlen. Der
  Workflow installiert sie deshalb vor dem Build, und `check-deb.sh` bricht ab, wenn eine im Paket
  fehlt. Die Liste stammt aus `objdump` über die gebündelte Runtime und `libJNativeHook.so`.
- **Prüfungen als Skripte**, damit sie lokal testbar sind. `packaging/test-checks.sh` testet beide mit
  passenden und falschen Eingaben und läuft auch in der CI (`test.yml`).
- **Entwurf statt Veröffentlichung:** Das Paket lässt sich vorher testen und die Windows-`.exe` von
  Hand anhängen.
- **Version 0.4.0:** `v0.3.0` ist vergeben, seitdem kamen `CLICK_ELEMENT` und viele Bugfixes dazu.
- Keine fremde Release-Action: `gh` ist auf dem Runner vorhanden.
- **`master` ist per Branch-Ruleset geschützt** (vom Nutzer angelegt 2026-12-30): Merge nur per PR
  mit grünem Check `test`. Wird der Job in `test.yml` umbenannt, muss das Ruleset mitziehen.
  Der Release-Workflow prüft nicht, ob ein Tag auf `master` liegt, sonst ginge kein Test-Tag auf
  dem Slice-Branch.

### Bewusst nicht enthalten

- Windows-Installer per CD (eigener Slice), Paket-Signatur, APT-Repository, automatische
  Versionserhöhung.

### Manuelle Abnahme

- Test-Tag `v0.4.0` auf dem Slice-Branch: Der Entwurf erscheint mit `repeato_0.4.0_amd64.deb`.
- Dieses `.deb` auf 24.04 und 26.04 installieren, in der Xorg-Sitzung ein Makro aufnehmen und abspielen.
- Falscher Tag `v9.9.9`: Der Workflow bricht ab, es entsteht kein Entwurf.
- Danach Test-Tags und Entwurf löschen. Der echte Tag `v0.4.0` kommt nach dem Merge auf `master`.
