package org.repeato.backend;

import org.junit.jupiter.api.Test;
import org.repeato.model.ScreenInfo;

import java.awt.Rectangle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reine Umrechnung logisch → physisch (`docs/plan.md` §6) — ohne Bildschirm testbar. Die
 * AWT-Abfrage selbst ({@link AwtScreens#current()}) bleibt nur manuell prüfbar.
 */
class AwtScreensTest {

    @Test
    void beiSkalierungEinsBleibenGrenzenUnveraendert() {
        ScreenInfo result = AwtScreens.toPhysical(0, true, new Rectangle(0, 0, 1280, 720), 1.0, 1.0);

        assertEquals(new ScreenInfo(0, true, 0, 0, 1280, 720), result);
    }

    @Test
    void beiEinhundertfuenfzigProzentWerdenGrenzenHochskaliert() {
        ScreenInfo result = AwtScreens.toPhysical(0, true, new Rectangle(0, 0, 1280, 720), 1.5, 1.5);

        assertEquals(new ScreenInfo(0, true, 0, 0, 1920, 1080), result);
    }

    @Test
    void ursprungEinesNichtPrimaeenMonitorsWirdMitskaliert() {
        ScreenInfo result = AwtScreens.toPhysical(1, false, new Rectangle(1280, 0, 1024, 768), 1.25, 1.25);

        assertEquals(new ScreenInfo(1, false, 1600, 0, 1280, 960), result);
    }

    @Test
    void rundetAufGanzePixelKaufmaennisch() {
        ScreenInfo result = AwtScreens.toPhysical(0, true, new Rectangle(0, 0, 1023, 767), 1.25, 1.25);

        assertEquals(1279, result.width());
        assertEquals(959, result.height());
    }

    @Test
    void unterschiedlicheSkalierungProAchseWirdUnabhaengigAngewendet() {
        ScreenInfo result = AwtScreens.toPhysical(0, true, new Rectangle(0, 0, 1000, 500), 2.0, 1.5);

        assertTrue(result.width() == 2000 && result.height() == 750);
    }
}
