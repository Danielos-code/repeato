package org.repeato.settings;

import org.repeato.player.KeyCodes;

import java.util.ArrayList;
import java.util.List;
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
            String key = part.trim().toUpperCase(java.util.Locale.ROOT);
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
        return keys.isEmpty() ? Optional.empty() : Optional.of(List.copyOf(keys));
    }

    public static String format(List<String> keys) {
        return String.join(",", keys);
    }
}
