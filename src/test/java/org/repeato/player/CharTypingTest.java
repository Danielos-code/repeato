package org.repeato.player;

import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link CharTyping} entscheidet für {@code TYPE_TEXT}, ob ein Zeichen über einen
 * Tastendruck erzeugbar ist oder auf die Zwischenablage zurückfallen muss
 * (`docs/plan.md` §5, "Bekannte Einschränkung").
 */
class CharTypingTest {

    @Test
    void kleinbuchstabeBrauchtKeinShift() {
        Optional<CharTyping.KeySequence> result = CharTyping.resolve('a');
        assertTrue(result.isPresent());
        assertEquals(KeyEvent.VK_A, result.get().keyCode());
        assertFalse(result.get().shift());
    }

    @Test
    void grossbuchstabeBrauchtShift() {
        Optional<CharTyping.KeySequence> result = CharTyping.resolve('A');
        assertTrue(result.isPresent());
        assertEquals(KeyEvent.VK_A, result.get().keyCode());
        assertTrue(result.get().shift());
    }

    @Test
    void ziffernBrauchenKeinShift() {
        Optional<CharTyping.KeySequence> result = CharTyping.resolve('7');
        assertTrue(result.isPresent());
        assertFalse(result.get().shift());
    }

    @Test
    void verschobenesSymbolBrauchtShift() {
        Optional<CharTyping.KeySequence> result = CharTyping.resolve('@');
        assertTrue(result.isPresent());
        assertTrue(result.get().shift());
    }

    @Test
    void unverschobenesSymbolBrauchtKeinShift() {
        Optional<CharTyping.KeySequence> result = CharTyping.resolve('-');
        assertTrue(result.isPresent());
        assertFalse(result.get().shift());
    }

    @Test
    void umlautFaelltAufZwischenablageZurueck() {
        assertTrue(CharTyping.resolve('ä').isEmpty());
        assertTrue(CharTyping.resolve('ß').isEmpty());
        assertTrue(CharTyping.resolve('€').isEmpty());
    }
}
