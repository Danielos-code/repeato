package org.repeato.player;

import org.junit.jupiter.api.Test;
import org.repeato.model.KeyLocation;

import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link KeyCodes} übersetzt die layoutunabhängigen physischen Tastennamen aus dem
 * Dateiformat (`docs/plan.md` §5) in {@code java.awt.event.KeyEvent}-Konstanten.
 */
class KeyCodesTest {

    @Test
    void loestBuchstabenUndZiffernAuf() {
        assertEquals(KeyEvent.VK_A, KeyCodes.forName("A", null));
        assertEquals(KeyEvent.VK_Z, KeyCodes.forName("Z", null));
        assertEquals(KeyEvent.VK_5, KeyCodes.forName("5", null));
    }

    @Test
    void loestSteuertastenAuf() {
        assertEquals(KeyEvent.VK_CONTROL, KeyCodes.forName("CTRL", null));
        assertEquals(KeyEvent.VK_ALT, KeyCodes.forName("ALT", null));
        assertEquals(KeyEvent.VK_SHIFT, KeyCodes.forName("SHIFT", null));
        assertEquals(KeyEvent.VK_ENTER, KeyCodes.forName("ENTER", null));
        assertEquals(KeyEvent.VK_ESCAPE, KeyCodes.forName("ESCAPE", null));
    }

    @Test
    void ignoriertLocationBeiModifiernWeilRobotLinksRechtsNichtUnterscheidet() {
        assertEquals(KeyEvent.VK_SHIFT, KeyCodes.forName("SHIFT", KeyLocation.LEFT));
        assertEquals(KeyEvent.VK_SHIFT, KeyCodes.forName("SHIFT", KeyLocation.RIGHT));
    }

    @Test
    void nutztNumpadVarianteBeiZiffernMitNumpadLocation() {
        assertEquals(KeyEvent.VK_NUMPAD5, KeyCodes.forName("5", KeyLocation.NUMPAD));
        assertEquals(KeyEvent.VK_5, KeyCodes.forName("5", KeyLocation.STANDARD));
    }

    @Test
    void wirftBeiUnbekanntemNamen() {
        assertThrows(IllegalArgumentException.class, () -> KeyCodes.forName("NICHT_VORHANDEN", null));
    }
}
