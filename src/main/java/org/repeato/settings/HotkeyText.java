package org.repeato.settings;

import org.repeato.player.KeyCodes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Parst das Hotkey-Textfeld im Einstellungen-Dialog (S9, `docs/plan.md` §15): kommagetrennte
 * kanonische Tastennamen wie {@code "CTRL,ALT,R"}. Validiert jeden Namen gegen {@link
 * KeyCodes#forName}, statt eine eigene Namenstabelle zu pflegen — dieselbe Tabelle entscheidet
 * bereits bei der Wiedergabe, welche Namen gültig sind.
 */
public final class HotkeyText {

    private HotkeyText() {
    }

    /** Leer bei leerem Text oder mindestens einem unbekannten Tastennamen. */
    public static Optional<List<String>> parse(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        List<String> keys = new ArrayList<>();
        // limit -1: Java verwirft sonst leere Endteile stillschweigend, ein Tippfehler wie
        // "CTRL,ALT," würde also unbemerkt als gültiges "CTRL,ALT" durchgehen.
        for (String part : text.split(",", -1)) {
            String key = part.trim().toUpperCase(Locale.ROOT);
            if (key.isEmpty()) {
                return Optional.empty();
            }
            try {
                KeyCodes.forName(key, null);
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
            keys.add(key);
        }
        // Nach dem Durchlauf ist die Liste zwangsläufig gefüllt: Ein nicht-leerer Text liefert
        // mindestens einen Teil, und jeder leere Teil hat oben schon abgebrochen.
        return Optional.of(List.copyOf(keys));
    }

    public static String format(List<String> keys) {
        return String.join(",", keys);
    }

    /**
     * Anzeigeform für Hinweise in der Oberfläche (S-UI3: Aufnahme-Leiste und Countdown-Karte,
     * Mockups 1c/1d) — {@code ["CTRL","ALT","R"]} wird zu {@code "Strg+Alt+R"}. Anders als
     * {@link #format(List)}, das die maschinenlesbare Form für das Einstellungen-Textfeld
     * erzeugt und deshalb nicht übersetzt werden darf.
     */
    public static String display(List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        for (String key : keys) {
            if (!text.isEmpty()) {
                text.append('+');
            }
            text.append(displayKey(key));
        }
        return text.toString();
    }

    /**
     * Nur die Modifier bekommen deutsche Namen — alles andere (Buchstaben, F-Tasten,
     * {@code PAUSE}) wird lediglich in gemischte Schreibweise gebracht, statt eine zweite
     * vollständige Namenstabelle neben {@link KeyCodes} zu pflegen.
     */
    private static String displayKey(String key) {
        return switch (key) {
            case "CTRL" -> "Strg";
            case "ALT" -> "Alt";
            case "SHIFT" -> "Umschalt";
            case "META" -> "Windows";
            default -> key.length() <= 1
                    ? key
                    : key.charAt(0) + key.substring(1).toLowerCase(Locale.ROOT);
        };
    }
}
