package org.repeato.control;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link EchoSuppressor} gegen eine einspeisbare Uhr (`docs/plan.md` §18) — verhindert,
 * dass der Player seine eigenen Ereignisse als Not-Aus oder Selbstaufnahme fehlinterpretiert
 * (`docs/plan.md` §9 „Echo-Unterdrückung").
 */
class EchoSuppressorTest {

    private long now = 0;
    private final EchoSuppressor suppressor = new EchoSuppressor(() -> now, 500);

    @Test
    void verbrauchtEinErwartetesEchoGenauEinmal() {
        suppressor.expect("KEY_DOWN_A");

        assertTrue(suppressor.consume("KEY_DOWN_A"));
        assertFalse(suppressor.consume("KEY_DOWN_A"));
    }

    @Test
    void ohneVorherigesExpectWirdNichtsUnterdrueckt() {
        assertFalse(suppressor.consume("KEY_DOWN_A"));
    }

    @Test
    void abgelaufeneErwartungWirdNichtMehrVerbraucht() {
        suppressor.expect("KEY_DOWN_A");
        now += 501;

        assertFalse(suppressor.consume("KEY_DOWN_A"));
    }

    @Test
    void mehrfacheErwartungenAufDenselbenSchluesselSindFifo() {
        suppressor.expect("KEY_DOWN_A");
        suppressor.expect("KEY_DOWN_A");

        assertTrue(suppressor.consume("KEY_DOWN_A"));
        assertTrue(suppressor.consume("KEY_DOWN_A"));
        assertFalse(suppressor.consume("KEY_DOWN_A"));
    }

    @Test
    void verschiedeneSchluesselStoerenSichNicht() {
        suppressor.expect("KEY_DOWN_A");

        assertFalse(suppressor.consume("KEY_DOWN_B"));
        assertTrue(suppressor.consume("KEY_DOWN_A"));
    }
}
