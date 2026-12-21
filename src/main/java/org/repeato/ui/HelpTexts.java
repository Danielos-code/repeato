package org.repeato.ui;

/**
 * Alle Hilfe-Tooltips an einer Stelle (S15, `docs/plan.md` §30), nach Fenster gruppiert —
 * damit Ton und Länge einheitlich gepflegt werden können, statt im Layout-Code verstreut.
 * Zeilenumbruch übernimmt {@link TooltipText#wrap}; {@code \n} erzwingt eine neue Zeile.
 */
final class HelpTexts {

    private HelpTexts() {
    }

    // --- Hauptfenster: Werkzeugleiste -------------------------------------------------------

    static final String RECORD = "Startet eine neue Aufnahme bzw. beendet die laufende. "
            + "Aufgezeichnet werden Mausbewegungen, Klicks und Tastatureingaben in allen Programmen.";
    static final String PLAY = "Spielt das ausgewählte Makro ab, mit der eingestellten Geschwindigkeit "
            + "und Anzahl an Wiederholungen. Ungespeicherte Änderungen an den Schritten werden mit abgespielt.";
    static final String STOP = "Bricht die laufende Wiedergabe oder den Countdown davor sofort ab. "
            + "Noch gedrückte Tasten und Maustasten werden dabei losgelassen.";
    static final String PAUSE = "Hält die laufende Wiedergabe an bzw. setzt sie an derselben Stelle fort.";
    static final String SPEED = "Abspielgeschwindigkeit: 2× halbiert alle Wartezeiten zwischen den Schritten, "
            + "0,5× verdoppelt sie. Die Schnellwahl setzt gängige Werte, im Feld sind Zwischenwerte möglich.";
    static final String REPEAT = "Wie oft das Makro hintereinander abgespielt wird. "
            + "Zwischen zwei Durchläufen liegt die Pause aus den Einstellungen.";
    static final String INFINITE = "Wiederholt das Makro ohne Ende, bis du es mit Stopp oder dem Stopp-Hotkey abbrichst.";
    static final String DRY_RUN = "Probelauf: Das Makro läuft mit allen Wartezeiten durch, "
            + "sendet aber keine echten Maus- und Tastatureingaben, sondern schreibt sie nur ins Protokoll.";
    static final String SCREENSHOTS = "Nimmt bei jedem Klick während der Aufnahme einen kleinen Bildausschnitt "
            + "um den Mauszeiger auf. Er zeigt im Editor, wohin geklickt wurde.";

    // --- Hauptfenster: Schritt-Werkzeuge ----------------------------------------------------

    static final String EDIT_STEP = "Öffnet den ausgewählten Schritt zum Bearbeiten, z. B. Text, Position oder Pause. "
            + "Doppelklick auf die Zeile geht auch.";
    static final String DELETE_STEP = "Entfernt den ausgewählten Schritt. Wirksam wird das erst mit „Speichern“.";
    static final String MOVE_STEP_UP = "Verschiebt den ausgewählten Schritt eine Position nach oben.";
    static final String MOVE_STEP_DOWN = "Verschiebt den ausgewählten Schritt eine Position nach unten.";
    static final String INSERT_MACRO_CALL = "Fügt einen Schritt ein, der ein anderes Makro aufruft. "
            + "So lassen sich wiederkehrende Abläufe als Bausteine wiederverwenden.";
    static final String SAVE_STEPS = "Schreibt die geänderten Schritte in die Makrodatei.";

    // --- Menüs -----------------------------------------------------------------------------

    static final String MENU_DARK_THEME = "Schaltet zwischen hellem und dunklem Erscheinungsbild um.";
    static final String MENU_COMPACT_MODE = "Ersetzt das Hauptfenster durch eine kleine, schwebende Leiste "
            + "mit Aufnahme, Wiedergabe und Stopp.";
    static final String MENU_SETTINGS = "Speicherort, Hotkeys, Wiedergabe-Optionen und mehr.";
    static final String MENU_SCHEDULE_OVERVIEW = "Zeigt alle Zeitpläne aller Makros und legt neue an.";
    static final String MENU_AUTOSTART = "Startet Repeato bei der Anmeldung automatisch, "
            + "damit Zeitpläne auch ohne manuellen Start ausgeführt werden.";
    static final String MENU_START_MINIMIZED = "Beim Start nur das Tray-Symbol anzeigen, ohne Hauptfenster.";
    static final String MENU_RENAME = "Ändert den Namen (und damit den Dateinamen) und die optionale Beschreibung des Makros.";
    static final String MENU_MOVE = "Verschiebt das Makro in eine andere Kategorie (anderen Unterordner).";
    static final String MENU_SCHEDULE = "Legt fest, wann dieses Makro automatisch abgespielt wird.";
    static final String MENU_DELETE = "Verschiebt den Eintrag in den Papierkorb des Systems. Zugehörige Zeitpläne werden mitgelöscht.";

    // --- Kompaktleiste ---------------------------------------------------------------------

    static final String COMPACT_EXPAND = "Zurück zur Vollansicht mit Makrobaum und Schrittliste.";

    // --- Einstellungen ---------------------------------------------------------------------

    static final String SETTINGS_MACROS_DIRECTORY = "Ordner, in dem die Makros als JSON-Dateien liegen; "
            + "Unterordner sind Kategorien. Leer lassen für den Standard (.repeato/macros im Benutzerordner). "
            + "Eine Änderung wirkt erst nach einem Neustart.";
    static final String SETTINGS_COORDINATES_SCREEN_RELATIVE = "Positionen werden als Anteil der Bildschirmgröße gespeichert. "
            + "Das Makro trifft auch nach einer Änderung der Auflösung noch dieselbe Stelle.";
    static final String SETTINGS_COORDINATES_ABSOLUTE = "Positionen werden als exakte Pixel gespeichert. "
            + "Trifft nur bei gleicher Auflösung und Bildschirmanordnung zuverlässig.";
    static final String SETTINGS_HOTKEY_RECORD = "Tastenkombination, die überall eine Aufnahme startet oder beendet. "
            + "Tastennamen kommagetrennt, z. B. CTRL,ALT,R.";
    static final String SETTINGS_HOTKEY_PLAY = "Tastenkombination, die überall das ausgewählte Makro abspielt. "
            + "Tastennamen kommagetrennt, z. B. CTRL,ALT,P.";
    static final String SETTINGS_HOTKEY_STOP = "Not-Aus: Tastenkombination, die jede Wiedergabe sofort abbricht. "
            + "Tastennamen kommagetrennt.";
    static final String SETTINGS_REPEAT_PAUSE = "Wartezeit zwischen zwei Durchläufen bei Wiederholungen, "
            + "damit die gesteuerte Anwendung hinterherkommt.";
    static final String SETTINGS_DELAY_CAP = "Begrenzt jede aufgezeichnete Wartezeit auf den Maximalwert. "
            + "Lange Denkpausen aus der Aufnahme werden so beim Abspielen übersprungen.";
    static final String SETTINGS_DELAY_CAP_MAX = "Längste Wartezeit zwischen zwei Schritten, wenn die Delay-Kappung aktiv ist.";
    static final String SETTINGS_COUNTDOWN_MANUAL = "Sekunden Vorlauf, bevor eine von Hand gestartete Wiedergabe beginnt. "
            + "Zeit, um zum Zielprogramm zu wechseln. 0 = sofort.";
    static final String SETTINGS_COUNTDOWN_SCHEDULED = "Sekunden Vorwarnung, bevor ein Zeitplan ein Makro startet. "
            + "In dieser Zeit lässt sich der Start noch abbrechen.";
    static final String SETTINGS_TYPE_TEXT_INTERVAL = "Pause zwischen zwei Zeichen, wenn ein Text-Schritt getippt wird. "
            + "Erhöhen, wenn die Zielanwendung Zeichen verschluckt.";
    static final String SETTINGS_ACCESSIBILITY = "Schaltet die Barrierefreiheits-Schnittstelle des Systems ein. "
            + "Erst damit melden Programme wie Firefox ihre Bedienelemente, und Repeato kann sich "
            + "bei der Aufnahme das angeklickte Element merken und es bei der Wiedergabe wiederfinden, "
            + "statt auf Koordinaten zurückzufallen.";
    static final String ACCESSIBILITY_RESTART_HINT = "Die Barrierefreiheit ist jetzt eingeschaltet.\n\n"
            + "Programme, die schon laufen (vor allem Firefox), melden ihre Bedienelemente erst nach einem "
            + "Neustart des Programms.";
    static final String SETTINGS_THEME = "Helles oder dunkles Erscheinungsbild.";
    static final String SETTINGS_COMPACT_MODE = "Startet Repeato gleich als kleine, schwebende Leiste statt mit dem Hauptfenster.";
    static final String SETTINGS_SCREENSHOTS = "Nimmt bei jedem Klick einen kleinen Bildausschnitt um den Mauszeiger auf. "
            + "Achtung: Dabei kann Bildschirminhalt auf der Platte landen.";
    static final String SETTINGS_SCREENSHOT_WIDTH = "Breite des Bildausschnitts um den Klickpunkt.";
    static final String SETTINGS_SCREENSHOT_HEIGHT = "Höhe des Bildausschnitts um den Klickpunkt.";
    static final String SETTINGS_MOUSE_SAMPLE_INTERVAL = "Mindestabstand in Millisekunden, ab dem bei der Aufnahme "
            + "ein neuer Punkt der Mausbewegung gespeichert wird. Kleiner = genauer, aber größere Dateien.";
    static final String SETTINGS_MOUSE_SAMPLE_DISTANCE = "Mindeststrecke in Pixeln, ab der bei der Aufnahme "
            + "ein neuer Punkt der Mausbewegung gespeichert wird. Kleiner = genauer, aber größere Dateien.";

    // --- Schritt bearbeiten ----------------------------------------------------------------

    static final String STEP_DELAY = "Wartezeit vor diesem Schritt. Wird von Geschwindigkeit und Delay-Kappung beeinflusst.";
    static final String STEP_TEXT = "Text, der beim Abspielen Zeichen für Zeichen getippt wird, unabhängig vom Tastaturlayout.";
    static final String STEP_TARGET_MACRO = "Makro, das an dieser Stelle vollständig abgespielt wird, bevor es weitergeht.";
    static final String STEP_COORDINATE = "Position des Mauszeigers. Bei bildschirmrelativen Makros ein Anteil "
            + "zwischen 0 und 1 der Bildschirmbreite bzw. -höhe, bei absoluten eine Pixelposition.";
    static final String STEP_SELECTOR = "Das Bedienelement, das dieser Schritt auslöst: Programm, dann umgebende "
            + "Elemente, zuletzt das Ziel. Wird es nicht gefunden, klickt Repeato auf die Koordinaten darunter.";
    static final String STEP_CONVERT_TO_CLICK = "Ersetzt den Schritt durch einen gewöhnlichen Klick auf die "
            + "Koordinaten. Das Bedienelement wird dann nicht mehr gesucht.";

    // --- Zeitpläne -------------------------------------------------------------------------

    static final String SCHEDULE_AUTOSTART = "Startet Repeato bei der Anmeldung automatisch. "
            + "Sonst laufen Zeitpläne nur, solange Repeato geöffnet ist.";
    static final String SCHEDULE_ACTIVE = "Schaltet den Zeitplan an oder aus, ohne ihn zu löschen.";
    static final String SCHEDULE_MACRO = "Makro, das zur angegebenen Zeit abgespielt wird.";
    static final String SCHEDULE_TYPE = "Einmalig an einem Datum, täglich oder an ausgewählten Wochentagen.";
    static final String SCHEDULE_TIME = "Uhrzeit, zu der das Makro startet (Stunde : Minute).";
    static final String SCHEDULE_ADD = "Legt den Zeitplan mit den Angaben links an.";
    static final String SCHEDULE_DATE = "Tag der Ausführung; gilt nur für einmalige Zeitpläne.";
    static final String SCHEDULE_WEEKDAYS = "Tage, an denen das Makro läuft; gilt nur für wöchentliche Zeitpläne.";
    static final String SCHEDULE_EDIT = "Bearbeitet den ausgewählten Zeitplan.";
    static final String SCHEDULE_NEW = "Legt einen weiteren Zeitplan für dieses Makro an.";
    static final String MACRO_PICKER_INSERT = "Fügt einen Aufruf des ausgewählten Makros hinter dem markierten Schritt ein.";
}
