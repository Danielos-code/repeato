package org.repeato.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Wiederholungs-Statuszeile der Kompakt-Karte (S-UI6, `docs/plan.md` §26, Mockup 1g) — reine
 * Anzeige der aktuellen Wiederholungs-Einstellung, nicht editierbar.
 */
class CompactStatusTextTest {

    @Test
    void zeigtEinfacheWiederholung() {
        assertEquals("1× Wiederholung", CompactStatusText.repeatSummary(1, false));
    }

    @Test
    void zeigtMehrereWiederholungen() {
        assertEquals("3× Wiederholungen", CompactStatusText.repeatSummary(3, false));
    }

    @Test
    void zeigtEndlosUnabhaengigVomZaehler() {
        assertEquals("endlos", CompactStatusText.repeatSummary(5, true));
    }
}
