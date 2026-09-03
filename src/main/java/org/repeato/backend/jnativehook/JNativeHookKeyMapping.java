package org.repeato.backend.jnativehook;

import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import org.repeato.model.KeyLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Übersetzt JNativeHooks {@code VC_*}-Tastencodes in die kanonischen, layoutunabhängigen
 * Tastennamen des Dateiformats (`docs/plan.md` §5) — dieselbe Namensmenge wie
 * {@code org.repeato.player.KeyCodes}, aber ein komplett eigener Konstanten-Quellraum
 * (JNativeHook vs. AWT), deshalb keine gemeinsame Tabelle mit dem Player-Paket.
 *
 * <p>Referenziert ausschließlich Konstanten aus {@link NativeKeyEvent} — anders als {@code
 * GlobalScreen} lädt diese Klasse beim Klassenladen keine native Bibliothek, die Tabelle
 * ist deshalb ohne Bildschirm testbar (`docs/plan.md` §18).
 *
 * <p><b>Bekannte Einschränkung (JNativeHook 2.2.2):</b> kein eigener Code für {@code AltGr}
 * (läuft unter normalem {@code VC_ALT}), keine eigenen Codes für Numpad-Operatoren.
 */
public final class JNativeHookKeyMapping {

    private static final Map<Integer, String> NAMES = Map.ofEntries(
            Map.entry(NativeKeyEvent.VC_A, "A"), Map.entry(NativeKeyEvent.VC_B, "B"),
            Map.entry(NativeKeyEvent.VC_C, "C"), Map.entry(NativeKeyEvent.VC_D, "D"),
            Map.entry(NativeKeyEvent.VC_E, "E"), Map.entry(NativeKeyEvent.VC_F, "F"),
            Map.entry(NativeKeyEvent.VC_G, "G"), Map.entry(NativeKeyEvent.VC_H, "H"),
            Map.entry(NativeKeyEvent.VC_I, "I"), Map.entry(NativeKeyEvent.VC_J, "J"),
            Map.entry(NativeKeyEvent.VC_K, "K"), Map.entry(NativeKeyEvent.VC_L, "L"),
            Map.entry(NativeKeyEvent.VC_M, "M"), Map.entry(NativeKeyEvent.VC_N, "N"),
            Map.entry(NativeKeyEvent.VC_O, "O"), Map.entry(NativeKeyEvent.VC_P, "P"),
            Map.entry(NativeKeyEvent.VC_Q, "Q"), Map.entry(NativeKeyEvent.VC_R, "R"),
            Map.entry(NativeKeyEvent.VC_S, "S"), Map.entry(NativeKeyEvent.VC_T, "T"),
            Map.entry(NativeKeyEvent.VC_U, "U"), Map.entry(NativeKeyEvent.VC_V, "V"),
            Map.entry(NativeKeyEvent.VC_W, "W"), Map.entry(NativeKeyEvent.VC_X, "X"),
            Map.entry(NativeKeyEvent.VC_Y, "Y"), Map.entry(NativeKeyEvent.VC_Z, "Z"));

    private static final Map<Integer, String> DIGITS = Map.ofEntries(
            Map.entry(NativeKeyEvent.VC_0, "0"), Map.entry(NativeKeyEvent.VC_1, "1"),
            Map.entry(NativeKeyEvent.VC_2, "2"), Map.entry(NativeKeyEvent.VC_3, "3"),
            Map.entry(NativeKeyEvent.VC_4, "4"), Map.entry(NativeKeyEvent.VC_5, "5"),
            Map.entry(NativeKeyEvent.VC_6, "6"), Map.entry(NativeKeyEvent.VC_7, "7"),
            Map.entry(NativeKeyEvent.VC_8, "8"), Map.entry(NativeKeyEvent.VC_9, "9"));

    private static final Map<Integer, String> FUNCTION_KEYS = Map.ofEntries(
            Map.entry(NativeKeyEvent.VC_F1, "F1"), Map.entry(NativeKeyEvent.VC_F2, "F2"),
            Map.entry(NativeKeyEvent.VC_F3, "F3"), Map.entry(NativeKeyEvent.VC_F4, "F4"),
            Map.entry(NativeKeyEvent.VC_F5, "F5"), Map.entry(NativeKeyEvent.VC_F6, "F6"),
            Map.entry(NativeKeyEvent.VC_F7, "F7"), Map.entry(NativeKeyEvent.VC_F8, "F8"),
            Map.entry(NativeKeyEvent.VC_F9, "F9"), Map.entry(NativeKeyEvent.VC_F10, "F10"),
            Map.entry(NativeKeyEvent.VC_F11, "F11"), Map.entry(NativeKeyEvent.VC_F12, "F12"),
            Map.entry(NativeKeyEvent.VC_F13, "F13"), Map.entry(NativeKeyEvent.VC_F14, "F14"),
            Map.entry(NativeKeyEvent.VC_F15, "F15"), Map.entry(NativeKeyEvent.VC_F16, "F16"),
            Map.entry(NativeKeyEvent.VC_F17, "F17"), Map.entry(NativeKeyEvent.VC_F18, "F18"),
            Map.entry(NativeKeyEvent.VC_F19, "F19"), Map.entry(NativeKeyEvent.VC_F20, "F20"),
            Map.entry(NativeKeyEvent.VC_F21, "F21"), Map.entry(NativeKeyEvent.VC_F22, "F22"),
            Map.entry(NativeKeyEvent.VC_F23, "F23"), Map.entry(NativeKeyEvent.VC_F24, "F24"));

    private static final Map<Integer, String> OTHERS = Map.ofEntries(
            Map.entry(NativeKeyEvent.VC_CONTROL, "CTRL"),
            Map.entry(NativeKeyEvent.VC_ALT, "ALT"),
            Map.entry(NativeKeyEvent.VC_SHIFT, "SHIFT"),
            Map.entry(NativeKeyEvent.VC_META, "META"),
            Map.entry(NativeKeyEvent.VC_ENTER, "ENTER"),
            Map.entry(NativeKeyEvent.VC_ESCAPE, "ESCAPE"),
            Map.entry(NativeKeyEvent.VC_TAB, "TAB"),
            Map.entry(NativeKeyEvent.VC_SPACE, "SPACE"),
            Map.entry(NativeKeyEvent.VC_BACKSPACE, "BACKSPACE"),
            Map.entry(NativeKeyEvent.VC_DELETE, "DELETE"),
            Map.entry(NativeKeyEvent.VC_INSERT, "INSERT"),
            Map.entry(NativeKeyEvent.VC_HOME, "HOME"),
            Map.entry(NativeKeyEvent.VC_END, "END"),
            Map.entry(NativeKeyEvent.VC_PAGE_UP, "PAGE_UP"),
            Map.entry(NativeKeyEvent.VC_PAGE_DOWN, "PAGE_DOWN"),
            Map.entry(NativeKeyEvent.VC_UP, "UP"),
            Map.entry(NativeKeyEvent.VC_DOWN, "DOWN"),
            Map.entry(NativeKeyEvent.VC_LEFT, "LEFT"),
            Map.entry(NativeKeyEvent.VC_RIGHT, "RIGHT"),
            Map.entry(NativeKeyEvent.VC_CAPS_LOCK, "CAPS_LOCK"),
            Map.entry(NativeKeyEvent.VC_NUM_LOCK, "NUM_LOCK"),
            Map.entry(NativeKeyEvent.VC_PAUSE, "PAUSE"),
            Map.entry(NativeKeyEvent.VC_MINUS, "MINUS"),
            Map.entry(NativeKeyEvent.VC_EQUALS, "EQUALS"),
            Map.entry(NativeKeyEvent.VC_COMMA, "COMMA"),
            Map.entry(NativeKeyEvent.VC_PERIOD, "PERIOD"),
            Map.entry(NativeKeyEvent.VC_SLASH, "SLASH"),
            Map.entry(NativeKeyEvent.VC_BACK_SLASH, "BACKSLASH"),
            Map.entry(NativeKeyEvent.VC_SEMICOLON, "SEMICOLON"),
            Map.entry(NativeKeyEvent.VC_QUOTE, "QUOTE"),
            Map.entry(NativeKeyEvent.VC_OPEN_BRACKET, "OPEN_BRACKET"),
            Map.entry(NativeKeyEvent.VC_CLOSE_BRACKET, "CLOSE_BRACKET"),
            Map.entry(NativeKeyEvent.VC_BACKQUOTE, "BACK_QUOTE"));

    /** Alle Kategorien zu einer Nachschlagetabelle vereint — die Aufteilung oben dient nur der Lesbarkeit. */
    private static final Map<Integer, String> ALL = mergeAll(NAMES, DIGITS, FUNCTION_KEYS, OTHERS);

    private JNativeHookKeyMapping() {
    }

    @SafeVarargs
    private static Map<Integer, String> mergeAll(Map<Integer, String>... categories) {
        Map<Integer, String> merged = new HashMap<>();
        for (Map<Integer, String> category : categories) {
            merged.putAll(category);
        }
        return Map.copyOf(merged);
    }

    public static Optional<String> canonicalKeyName(int vcCode) {
        return Optional.ofNullable(ALL.get(vcCode));
    }

    public static KeyLocation toKeyLocation(int nativeKeyLocation) {
        return switch (nativeKeyLocation) {
            case NativeKeyEvent.KEY_LOCATION_LEFT -> KeyLocation.LEFT;
            case NativeKeyEvent.KEY_LOCATION_RIGHT -> KeyLocation.RIGHT;
            case NativeKeyEvent.KEY_LOCATION_NUMPAD -> KeyLocation.NUMPAD;
            default -> KeyLocation.STANDARD;
        };
    }
}
