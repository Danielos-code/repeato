package org.repeato.player;

import org.repeato.model.KeyLocation;

import java.awt.event.KeyEvent;
import java.util.Map;

/**
 * Übersetzt die layoutunabhängigen physischen Tastennamen aus dem Dateiformat
 * (`docs/plan.md` §5) in {@code java.awt.event.KeyEvent}-Konstanten für {@code Robot}.
 *
 * <p>{@code location} wird bei Modifiertasten (CTRL/ALT/SHIFT) bewusst ignoriert: {@code
 * Robot} kennt keine linke/rechte Variante zum Drücken, nur {@code KeyEvent.getKeyLocation}
 * beim Empfangen echter Ereignisse unterscheidet das. Bei Ziffern wählt {@code
 * KeyLocation.NUMPAD} dagegen die tatsächlich andere Taste (Numblock statt obere Zahlenreihe).
 */
public final class KeyCodes {

    private static final Map<String, Integer> STANDARD = Map.ofEntries(
            Map.entry("CTRL", KeyEvent.VK_CONTROL),
            Map.entry("ALT", KeyEvent.VK_ALT),
            Map.entry("ALT_GRAPH", KeyEvent.VK_ALT_GRAPH),
            Map.entry("SHIFT", KeyEvent.VK_SHIFT),
            Map.entry("META", KeyEvent.VK_META),
            Map.entry("ENTER", KeyEvent.VK_ENTER),
            Map.entry("ESCAPE", KeyEvent.VK_ESCAPE),
            Map.entry("TAB", KeyEvent.VK_TAB),
            Map.entry("SPACE", KeyEvent.VK_SPACE),
            Map.entry("BACKSPACE", KeyEvent.VK_BACK_SPACE),
            Map.entry("DELETE", KeyEvent.VK_DELETE),
            Map.entry("INSERT", KeyEvent.VK_INSERT),
            Map.entry("HOME", KeyEvent.VK_HOME),
            Map.entry("END", KeyEvent.VK_END),
            Map.entry("PAGE_UP", KeyEvent.VK_PAGE_UP),
            Map.entry("PAGE_DOWN", KeyEvent.VK_PAGE_DOWN),
            Map.entry("UP", KeyEvent.VK_UP),
            Map.entry("DOWN", KeyEvent.VK_DOWN),
            Map.entry("LEFT", KeyEvent.VK_LEFT),
            Map.entry("RIGHT", KeyEvent.VK_RIGHT),
            Map.entry("CAPS_LOCK", KeyEvent.VK_CAPS_LOCK),
            Map.entry("NUM_LOCK", KeyEvent.VK_NUM_LOCK),
            Map.entry("PAUSE", KeyEvent.VK_PAUSE),
            Map.entry("MINUS", KeyEvent.VK_MINUS),
            Map.entry("EQUALS", KeyEvent.VK_EQUALS),
            Map.entry("COMMA", KeyEvent.VK_COMMA),
            Map.entry("PERIOD", KeyEvent.VK_PERIOD),
            Map.entry("SLASH", KeyEvent.VK_SLASH),
            Map.entry("BACKSLASH", KeyEvent.VK_BACK_SLASH),
            Map.entry("SEMICOLON", KeyEvent.VK_SEMICOLON),
            Map.entry("QUOTE", KeyEvent.VK_QUOTE),
            Map.entry("OPEN_BRACKET", KeyEvent.VK_OPEN_BRACKET),
            Map.entry("CLOSE_BRACKET", KeyEvent.VK_CLOSE_BRACKET),
            Map.entry("BACK_QUOTE", KeyEvent.VK_BACK_QUOTE),
            Map.entry("ADD", KeyEvent.VK_ADD),
            Map.entry("SUBTRACT", KeyEvent.VK_SUBTRACT),
            Map.entry("MULTIPLY", KeyEvent.VK_MULTIPLY),
            Map.entry("DIVIDE", KeyEvent.VK_DIVIDE),
            Map.entry("DECIMAL", KeyEvent.VK_DECIMAL));

    private static final Map<String, Integer> NUMPAD_DIGITS = Map.ofEntries(
            Map.entry("0", KeyEvent.VK_NUMPAD0), Map.entry("1", KeyEvent.VK_NUMPAD1),
            Map.entry("2", KeyEvent.VK_NUMPAD2), Map.entry("3", KeyEvent.VK_NUMPAD3),
            Map.entry("4", KeyEvent.VK_NUMPAD4), Map.entry("5", KeyEvent.VK_NUMPAD5),
            Map.entry("6", KeyEvent.VK_NUMPAD6), Map.entry("7", KeyEvent.VK_NUMPAD7),
            Map.entry("8", KeyEvent.VK_NUMPAD8), Map.entry("9", KeyEvent.VK_NUMPAD9));

    private static final int MIN_FUNCTION_KEY = 1;
    private static final int MAX_FUNCTION_KEY = 24;

    private KeyCodes() {
    }

    public static int forName(String key, KeyLocation location) {
        if (key == null || key.isEmpty()) {
            throw new IllegalArgumentException("Leerer Tastenname");
        }
        if (location == KeyLocation.NUMPAD && NUMPAD_DIGITS.containsKey(key)) {
            return NUMPAD_DIGITS.get(key);
        }
        if (key.length() == 1) {
            char c = key.charAt(0);
            if (c >= 'A' && c <= 'Z') {
                return KeyEvent.VK_A + (c - 'A');
            }
            if (c >= '0' && c <= '9') {
                return KeyEvent.VK_0 + (c - '0');
            }
        }
        if (key.length() >= 2 && key.charAt(0) == 'F' && key.chars().skip(1).allMatch(Character::isDigit)) {
            int n = Integer.parseInt(key.substring(1));
            if (n >= MIN_FUNCTION_KEY && n <= MAX_FUNCTION_KEY) {
                return KeyEvent.VK_F1 + (n - 1);
            }
        }
        Integer code = STANDARD.get(key);
        if (code != null) {
            return code;
        }
        throw new IllegalArgumentException("Unbekannter Tastenname: " + key);
    }
}
