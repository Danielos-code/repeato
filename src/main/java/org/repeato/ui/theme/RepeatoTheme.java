package org.repeato.ui.theme;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/**
 * Farb-/Radius-Konstanten für das UI-Redesign (`docs/plan.md` §26), aus dem Mockup-CSS
 * (`Repeato Mockups.dc.html`) destilliert. Reine Präsentation, keine Fachlogik — analog zum
 * Rest der UI nur manuell abnehmbar.
 *
 * <p>{@link #apply(boolean)} bündelt die globalen FlatLaf-{@code UIManager}-Overrides für
 * Hell/Dunkel, damit Boot ({@code Main}) und Laufzeit-Umschalter ({@code MainFrame#applyTheme})
 * nicht getrennt gepflegt werden müssen — und merkt sich, welches Theme aktiv ist, damit die
 * theme-abhängigen Textstufen/Flächen unten ({@link #textPrimary()} etc.) sowohl beim Boot als
 * auch beim Laufzeit-Umschalten den richtigen Wert liefern, ohne dass jeder Aufrufer den
 * `dark`-Zustand selbst mitführen muss.
 */
public final class RepeatoTheme {

    private RepeatoTheme() {
    }

    private static volatile boolean dark = false;

    // --- Kernfarben (aus dem Mockup, Hex-Strings für FlatLaf-Style-Properties) -----------
    // Gesättigte Akzent-/Signalfarben — bewusst nicht theme-abhängig, weil sie auf hellem wie
    // dunklem Grund ausreichend Kontrast behalten (anders als die neutralen Text-/Flächentöne
    // unten, die für Dunkel eigens invertiert werden müssen).
    public static final String ACCENT_HEX = "#2a66d9";
    public static final String ACCENT_HOVER_HEX = "#1c4ba3";
    public static final String DANGER_HEX = "#d2503c";
    public static final String DANGER_DARK_HEX = "#b2422f";
    public static final String DANGER_BG_HEX = "#fdf2f0";

    public static final Color ACCENT = Color.decode(ACCENT_HEX);
    public static final Color ACCENT_HOVER = Color.decode(ACCENT_HOVER_HEX);
    public static final Color DANGER = Color.decode(DANGER_HEX);
    public static final Color DANGER_DARK = Color.decode(DANGER_DARK_HEX);
    public static final Color DANGER_BG = Color.decode(DANGER_BG_HEX);

    /** Zustandsfarbe „Wiedergabe läuft" — Pendant zu {@link #RECORD_DOT}, u. a. für den Tray. */
    public static final Color PLAYING = new Color(46, 160, 90);

    // --- Schwebende Overlays (Aufnahme-Leiste, Countdown-Karte; Mockups 1c/1d) -----------
    // Bewusst nicht theme-abhängig: Die Overlays liegen über fremden Anwendungen, nicht über
    // der eigenen Oberfläche — sie sollen sich in beiden Themes gleich deutlich von dem
    // abheben, was zufällig darunter liegt.
    public static final Color OVERLAY_BG = Color.decode("#16181c");
    public static final Color RECORD_DOT = Color.decode("#e2604a");
    public static final Color OVERLAY_TEXT = Color.WHITE;
    public static final Color OVERLAY_TEXT_SECONDARY = new Color(255, 255, 255, 179);
    public static final Color OVERLAY_TEXT_FAINT = new Color(255, 255, 255, 115);
    public static final Color OVERLAY_FILL_SUBTLE = new Color(255, 255, 255, 31);

    // --- Text-Stufen (Hell/Dunkel) ------------------------------------------------------
    private static final String TEXT_PRIMARY_LIGHT_HEX = "#16181c";
    private static final String TEXT_PRIMARY_DARK_HEX = "#e8eaed";
    private static final String TEXT_SECONDARY_LIGHT_HEX = "#31353b";
    private static final String TEXT_SECONDARY_DARK_HEX = "#c4c7cb";
    private static final String TEXT_TERTIARY_LIGHT_HEX = "#6b7076";
    private static final String TEXT_TERTIARY_DARK_HEX = "#9aa0a6";
    private static final String TEXT_MUTED_LIGHT_HEX = "#8b9099";
    private static final String TEXT_MUTED_DARK_HEX = "#7d8288";
    private static final String TEXT_FAINT_LIGHT_HEX = "#9a9ea3";
    private static final String TEXT_FAINT_DARK_HEX = "#6a6f75";

    // --- Neutrale Flächen (Hell/Dunkel) --------------------------------------------------
    private static final String SURFACE_LIGHT_HEX = "#ffffff";
    private static final String SURFACE_DARK_HEX = "#2b2b2b";
    private static final String SURFACE_SUBTLE_LIGHT_HEX = "#fcfcfb";
    private static final String SURFACE_SUBTLE_DARK_HEX = "#313335";
    private static final String TOGGLE_TRACK_OFF_LIGHT_HEX = "#dfe0e2";
    private static final String TOGGLE_TRACK_OFF_DARK_HEX = "#4b4f54";
    private static final String SELECTION_TINT_LIGHT_HEX = "#eef3fd";
    private static final String SELECTION_TINT_DARK_HEX = "#26344d";

    // --- Radien (px) ---------------------------------------------------------------------
    public static final int RADIUS_INPUT = 7;
    public static final int RADIUS_BUTTON = 8;
    public static final int RADIUS_CARD = 12;
    public static final int RADIUS_BADGE = 5;
    public static final int RADIUS_PILL = 999;

    // --- Abstände (px, S-UI8) -------------------------------------------------------------
    // Vorher erfand jeder Dialog sein eigenes Außen-/Fußzeilen-Padding (16/18 vs. 20/22 vs.
    // 14/18 …) ohne erkennbaren Grund — dialogPadding()/footerPadding() sind der gemeinsame
    // Nenner für alle nativ dekorierten Dialoge (ActionEditDialog, SettingsDialog,
    // ScheduleOverviewDialog, ScheduleDialog, ScheduleEntryEditDialog).
    public static final int BUTTON_ROW_GAP = 8;

    /** Außenpadding für den Inhalt eines nativ dekorierten Dialogs. */
    public static javax.swing.border.Border dialogPadding() {
        return javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18);
    }

    /** Padding einer Dialog-Fußzeile — horizontal am Außenpadding ausgerichtet. */
    public static javax.swing.border.Border footerPadding() {
        return javax.swing.BorderFactory.createEmptyBorder(10, 18, 14, 18);
    }

    // --- Typografie-Stufen (px, S-UI8) ----------------------------------------------------
    // Ersetzt die bisher drei voneinander unabhängigen Überschriftgrößen (14.5f/15.5f/17f).
    /** Großer Dialog-/Fenstertitel (z. B. Zeitplan-Übersicht-Kopfzeile). */
    public static final float HEADING_SIZE = 17f;
    /** Abschnittstitel innerhalb eines Dialogs (z. B. Schritt-Editor-Kopf, Vorwarnfenster-Name). */
    public static final float SUBHEAD_SIZE = 15f;

    /** Windows-Äquivalent zu `ui-monospace`/Menlo im Mockup, für Koordinaten/Dauern/Hotkeys. */
    public static final String MONOSPACE_FONT = "Consolas";

    /** Monospace-Schrift in der gewünschten Größe — für Koordinaten, Dauern und Hotkey-Hinweise. */
    public static Font monospace(int size) {
        return new Font(MONOSPACE_FONT, Font.PLAIN, size);
    }

    /**
     * Globale FlatLaf-Overrides für Hell/Dunkel — nach {@code UIManager.setLookAndFeel(...)}
     * aufzurufen (Boot: {@code Main.main}; Laufzeit-Wechsel: {@code MainFrame#applyTheme}).
     * Segoe UI bleibt die Schriftart (FlatLaf-Windows-Standard); hier werden nur Radien,
     * Fokus-Breite und die Akzentfarbe gesetzt.
     */
    public static void apply(boolean dark) {
        RepeatoTheme.dark = dark;
        UIManager.put("Button.arc", RADIUS_BUTTON);
        UIManager.put("Component.arc", RADIUS_INPUT);
        UIManager.put("TextComponent.arc", RADIUS_INPUT);
        UIManager.put("CheckBox.arc", 4);
        UIManager.put("ProgressBar.arc", RADIUS_PILL);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("ScrollBar.thumbArc", RADIUS_PILL);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Component.accentColor", dark ? Color.decode("#5b8def") : ACCENT);
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Tree.selectionBackground", selectionTint());
        UIManager.put("Tree.selectionForeground", textPrimary());
        UIManager.put("Tree.selectionInactiveBackground", selectionTint());
    }

    /**
     * Trennlinie auf einer Fläche — bewusst halbtransparent statt als eigener Hex-Wert, damit
     * sie auf Karten und auf dem Fensterhintergrund gleich dezent bleibt.
     */
    public static Color divider() {
        return dark ? new Color(255, 255, 255, 28) : new Color(0, 0, 0, 26);
    }

    /**
     * Dezente Flächenfüllung auf einer Fläche (Badge-Standardhintergrund, ausgewähltes Segment
     * einer {@code SegmentedControl}) — bewusst wie {@link #divider()} halbtransparent statt als
     * eigener Hex-Wert, damit sie auf hellem wie dunklem Grund sichtbar bleibt. Vorher fest
     * verdrahtetes {@code new Color(0,0,0,20)} an beiden Stellen war auf dunklem Grund praktisch
     * unsichtbar (S-UI8-Fund).
     */
    public static Color fillSubtle() {
        return dark ? new Color(255, 255, 255, 30) : new Color(0, 0, 0, 20);
    }

    /** Ob gerade das dunkle Theme aktiv ist — von {@link #apply(boolean)} gesetzt. */
    public static boolean isDark() {
        return dark;
    }

    public static Color textPrimary() {
        return Color.decode(dark ? TEXT_PRIMARY_DARK_HEX : TEXT_PRIMARY_LIGHT_HEX);
    }

    public static String textPrimaryHex() {
        return dark ? TEXT_PRIMARY_DARK_HEX : TEXT_PRIMARY_LIGHT_HEX;
    }

    public static Color textSecondary() {
        return Color.decode(dark ? TEXT_SECONDARY_DARK_HEX : TEXT_SECONDARY_LIGHT_HEX);
    }

    public static Color textTertiary() {
        return Color.decode(dark ? TEXT_TERTIARY_DARK_HEX : TEXT_TERTIARY_LIGHT_HEX);
    }

    public static Color textMuted() {
        return Color.decode(dark ? TEXT_MUTED_DARK_HEX : TEXT_MUTED_LIGHT_HEX);
    }

    public static String textMutedHex() {
        return dark ? TEXT_MUTED_DARK_HEX : TEXT_MUTED_LIGHT_HEX;
    }

    public static Color textFaint() {
        return Color.decode(dark ? TEXT_FAINT_DARK_HEX : TEXT_FAINT_LIGHT_HEX);
    }

    public static Color surface() {
        return Color.decode(dark ? SURFACE_DARK_HEX : SURFACE_LIGHT_HEX);
    }

    public static Color surfaceSubtle() {
        return Color.decode(dark ? SURFACE_SUBTLE_DARK_HEX : SURFACE_SUBTLE_LIGHT_HEX);
    }

    public static Color toggleTrackOff() {
        return Color.decode(dark ? TOGGLE_TRACK_OFF_DARK_HEX : TOGGLE_TRACK_OFF_LIGHT_HEX);
    }

    public static Color selectionTint() {
        return Color.decode(dark ? SELECTION_TINT_DARK_HEX : SELECTION_TINT_LIGHT_HEX);
    }
}
