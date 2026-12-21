package org.repeato.element;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Gültigkeit von AT-SPI-Rechtecken (`docs/plan.md` §35 Befund 2b, §36). */
class BoundsTest {

    @Test
    void gueltigNurMitPositiverGroesseUndNichtNegativerLage() {
        assertTrue(new Bounds(0, 0, 1, 1).isValid());
        assertFalse(new Bounds(0, 0, 0, 1).isValid());
        assertFalse(new Bounds(0, 0, 1, 0).isValid());
        assertFalse(new Bounds(-1, 0, 1, 1).isValid());
        assertFalse(new Bounds(0, -1, 1, 1).isValid());
        assertFalse(new Bounds(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE).isValid());
    }

    @Test
    void mittelpunkt() {
        assertEquals(15.0, new Bounds(10, 20, 10, 4).centerX());
        assertEquals(22.0, new Bounds(10, 20, 10, 4).centerY());
    }

    @Test
    void bekanntIstJedeEchteFlaecheAuchMitNegativerLage() {
        assertTrue(new Bounds(-1, 5, 10, 10).isKnown());
        assertTrue(new Bounds(0, -900, 10, 10).isKnown());
        assertFalse(new Bounds(-1, -1, 10, 10).isKnown());
        assertFalse(new Bounds(5, 5, 0, 10).isKnown());
        assertFalse(new Bounds(5, 5, 10, 0).isKnown());
    }

    @Test
    void enthaeltDenLinkenOberenAberNichtDenRechtenUnterenRand() {
        Bounds bounds = new Bounds(10, 20, 30, 40);
        assertTrue(bounds.contains(10, 20));
        assertTrue(bounds.contains(39, 59));
        assertFalse(bounds.contains(40, 30));
        assertFalse(bounds.contains(20, 60));
        assertFalse(bounds.contains(9, 30));
        assertFalse(bounds.contains(20, 19));
    }
}
