package org.repeato.player;

import java.awt.event.KeyEvent;
import java.util.Optional;
import java.util.Set;

/**
 * Entscheidet für {@code TYPE_TEXT}, ob ein Zeichen per Tastendruck erzeugt werden kann,
 * oder ob der Player auf die Zwischenablage zurückfallen muss (`docs/plan.md` §5,
 * "Bekannte Einschränkung"). Bewusst auf druckbares ASCII beschränkt: {@code
 * Robot.keyPress} verlangt einen gültigen VK-Code, und für Umlaute/Sonderzeichen liefert
 * {@code KeyEvent.getExtendedKeyCodeForChar} zwar oft einen Wert, aber keinen, den Robot
 * verlässlich auf jedem Layout drücken kann.
 */
public final class CharTyping {

    /** US-Layout-Symbole, die auf der Haupttastatur nur mit Shift entstehen. */
    private static final Set<Character> SHIFT_SYMBOLS = Set.of(
            '!', '@', '#', '$', '%', '^', '&', '*', '(', ')',
            '_', '+', '{', '}', '|', ':', '"', '<', '>', '?', '~');

    private CharTyping() {
    }

    public record KeySequence(int keyCode, boolean shift) {
    }

    public static Optional<KeySequence> resolve(char c) {
        if (c < 0x20 || c > 0x7E) {
            return Optional.empty();
        }
        int code = KeyEvent.getExtendedKeyCodeForChar(c);
        if (code == KeyEvent.VK_UNDEFINED) {
            return Optional.empty();
        }
        boolean shift = Character.isUpperCase(c) || SHIFT_SYMBOLS.contains(c);
        return Optional.of(new KeySequence(code, shift));
    }
}
