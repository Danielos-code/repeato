package org.repeato.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Laufzeit-/Restzeit-Formatierung für Aufnahme-Leiste und Vorwarnfenster (S-UI3,
 * `docs/plan.md` §26, Mockups 1c/1d).
 */
class DurationTextTest {

    @Test
    void formatiertSekundenZweistellig() {
        assertEquals("00:14", DurationText.mmss(14_000));
    }

    @Test
    void formatiertNullAlsNullNull() {
        assertEquals("00:00", DurationText.mmss(0));
    }

    @Test
    void schneidetAngefangeneSekundenAb() {
        assertEquals("00:14", DurationText.mmss(14_999));
    }

    @Test
    void rolltSekundenInMinuten() {
        assertEquals("01:02", DurationText.mmss(62_000));
    }

    /** Kein Stunden-Feld: eine lange Aufnahme zeigt weiter zählende Minuten statt "01:15:00". */
    @Test
    void zaehltMinutenUeberSechzigHinausWeiter() {
        assertEquals("75:00", DurationText.mmss(75 * 60_000L));
    }

    /** Negative Werte entstehen durch Uhr-Sprünge — dürfen nicht als "-1:-3" erscheinen. */
    @Test
    void zeigtNegativeDauerAlsNull() {
        assertEquals("00:00", DurationText.mmss(-5_000));
    }
}
