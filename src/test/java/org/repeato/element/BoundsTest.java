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
}
