package org.repeato.settings;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.repeato.control.ControlAction;
import org.repeato.model.CoordinateMode;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * `~/.repeato/settings.json` (`docs/plan.md` §15) — enthält alle dort genannten Felder.
 * Plain-POJO mit Feldinitialisierern statt statischer {@code defaults()}-Fabrik, damit
 * Jackson (`new Settings()` als Grundlage vor dem Überschreiben mit dem JSON) automatisch
 * sinnvolle Werte für Felder liefert, die eine ältere Datei noch nicht kennt (siehe S8:
 * {@code autostartEnabled}/{@code startMinimizedToTray} existierten schon vor diesem Slice).
 */
public class Settings {

    public boolean autostartEnabled;
    public boolean startMinimizedToTray;

    /** {@code null}/leer = Standard {@code ~/.repeato/macros}. Wirkt erst nach Neustart. */
    public String macrosDirectory;

    public List<String> hotkeyToggleRecording = List.of("CTRL", "ALT", "R");
    public List<String> hotkeyStartPlayback = List.of("CTRL", "ALT", "P");
    public List<String> hotkeyStop = List.of("PAUSE");

    public CoordinateMode defaultCoordinateMode = CoordinateMode.SCREEN_RELATIVE;

    public boolean screenshotsEnabled = true;
    public int screenshotWidth = 120;
    public int screenshotHeight = 80;

    public int typeTextIntervalMs = 15;

    public long mouseSampleIntervalMs = 15;
    public int mouseSampleDistancePx = 5;

    public int repeatPauseMs = 500;

    public boolean delayCapEnabled = false;
    public int delayCapMs = 500;

    public int countdownSecondsManual = 3;
    public int countdownSecondsScheduled = 10;

    /** {@code "LIGHT"} oder {@code "DARK"}. */
    public String theme = "LIGHT";

    /**
     * Einzige Stelle, die {@link #theme} gegen den String {@code "DARK"} prüft.
     * {@code @JsonIgnore}, weil Jackson einen parameterlosen {@code isXxx()}-Getter sonst als
     * eigenes, beim Rundlauf unbekanntes Feld {@code darkTheme} mitserialisiert hätte.
     */
    @JsonIgnore
    public boolean isDarkTheme() {
        return "DARK".equals(theme);
    }

    /** Steuert den Kompakt-Modus im „Ansicht"-Menü — analog {@code theme}. */
    public boolean compactMode = false;

    /** Steuert den einmaligen Hinweis (`docs/plan.md` §17) — kein Dialog-Feld. */
    public boolean firstRunHintShown = false;

    /** „Nicht mehr anzeigen" am Wayland-Hinweis (`docs/plan.md` §34) — kein Dialog-Feld. */
    public boolean waylandHintDismissed = false;

    /**
     * Einzige Stelle, die die drei Hotkey-Felder in die von {@link
     * org.repeato.control.HotkeyDispatcher} erwartete Form bringt — sowohl beim Start (Main)
     * als auch nach dem Einstellungen-Dialog (MainFrame) gebraucht.
     */
    public Map<ControlAction, Set<String>> hotkeyBindings() {
        return Map.of(
                ControlAction.TOGGLE_RECORDING, Set.copyOf(hotkeyToggleRecording),
                ControlAction.START_PLAYBACK, Set.copyOf(hotkeyStartPlayback),
                ControlAction.STOP, Set.copyOf(hotkeyStop));
    }
}
