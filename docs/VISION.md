# VISION.md — Projektweite Konventionen

Regeln, die für alle Slices gelten. Fachliche Spezifikation und Architektur stehen in
`docs/plan.md` (Zweck §1, Architektur §4). Bekannte Abweichungen des Codes von diesen Regeln
stehen in `docs/PROGRESS.md`, Abschnitt „Known Issues".

---

## Fehler & Logging

Festgelegt am 2026-12-21 auf Grundlage einer Bestandsaufnahme des Codes. Neuer Code hält sich
daran; bestehende Abweichungen werden gezielt nachgezogen, nicht nebenbei.

### Fehler weitergeben

- **Ablage und Codecs** reichen `IOException` durch. Fachliche Fälle, die der Aufrufer
  unterscheiden muss, sind eigene Unterklassen (Beispiel: `ExternalChangeException`).
- **Ungültige Argumente** lösen `IllegalArgumentException` aus.
- **Adapter** übersetzen geprüfte Bibliotheksfehler in `IllegalStateException`. Der Kern kennt
  keine Exception-Typen von JNativeHook oder D-Bus.
- **Die Ursache bleibt erhalten:** Wer eine Exception übersetzt, gibt das Original als `cause` mit.
- **Der Player wirft nicht**, sondern liefert ein `PlaybackResult`. Das Aufräumen gedrückter
  Tasten läuft immer im `finally`.

### Fehler abfangen

- Gefangen wird dort, wo jemand reagieren kann: in der UI, beim Programmstart, im Scheduler
  oder an einem bewusst vorgesehenen Rückfall.
- **Kein stilles Verschlucken.** Ist ein Fehler wirklich entbehrlich, steht der Grund als
  Kommentar am `catch` oder im Javadoc der Methode oder Klasse.
- **Periodische Aufgaben fangen auch `RuntimeException`**, loggen sie und laufen weiter. Ein
  `ScheduledExecutorService` beendet die Aufgabe sonst ohne Meldung.
- Ein globaler `UncaughtExceptionHandler` loggt alles, was sonst niemand fängt.

### Dem Nutzer melden

Jeder in der UI gefangene technische Fehler wird **geloggt und gemeldet**:

| Fall | Meldung |
|---|---|
| Eine Änderung wurde nicht gespeichert oder ausgeführt (Speichern, Umbenennen, Verschieben, Löschen, Einstellungen) | Dialog |
| Fehler in einem Dialogfenster ohne Statuszeile | Dialog |
| Laden/Anzeigen gescheitert, Funktion nicht verfügbar, Wiedergabe- oder Zeitplanfehler | Statuszeile |
| Hauptaktion gelungen, nur ein Nebenschritt gescheitert | Statuszeile |

Fachliche Rückfragen, etwa bei extern geänderter Datei, sind kein Fehler und brauchen keinen
Log-Eintrag.

### Logging

- **SLF4J mit Logback**, je Klasse `private static final Logger log`. Kein `System.out`, kein
  `printStackTrace`.
- Nachrichten auf Deutsch, Werte über `{}`-Platzhalter.
- Exceptions als letztes Argument übergeben, damit der Stacktrace erhalten bleibt, nicht nur
  `getMessage()`.
- Ziel, Format und Rotation: `src/main/resources/logback.xml`, Begründung in `docs/plan.md` §16.

| Level | Bedeutung |
|---|---|
| `error` | Kernfunktion ausgefallen oder Wiedergabe gescheitert |
| `warn` | Aktion gescheitert oder Rückfall genutzt, die App läuft weiter |
| `info` | Normale Ereignisse: Wiedergabe gestartet/beendet, Zeitplan-Lauf übersprungen |
| `debug` | Diagnose, im Normalbetrieb aus |

**Nie ins Log:** getippter Text, Inhalt der Zwischenablage und Makro-Inhalte. Sie können
Passwörter enthalten. Makro-Beschreibung und Dateipfad sind erlaubt.

---

## Secrets

### Secrets des Projekts

Repeato braucht derzeit keine eigenen Secrets und liest keine `.env`. Falls sich das ändert:

- Keine Secrets in Code, Commits oder Logs.
- Echte Werte stehen nur in `.env` (gitignored), die Struktur ohne Werte in `.env.example`.
  Diese Datei entsteht mit dem ersten Secret, nicht auf Vorrat.
- CI-Secrets liegen in GitHub Secrets.
- Ist doch eines committet worden, gilt es als kompromittiert und wird sofort ersetzt. Aus der
  Historie löschen allein genügt nicht.

### Sensible Daten des Nutzers

- Makros können Passwörter im Klartext enthalten. Das ist eine bewusste Entscheidung
  (`docs/plan.md` §17): kein Masking, keine Verschlüsselung.
- Schutz sind die Ordnerrechte: `~/.repeato` und ein abweichendes Makroverzeichnis sind beim
  ersten Anlegen nur für den Besitzer zugänglich (`docs/plan.md` §12).
- Echte Aufnahmen, Klick-Screenshots und Logs gehören nicht ins Repository. Testdaten
  enthalten nur erfundene Werte.
