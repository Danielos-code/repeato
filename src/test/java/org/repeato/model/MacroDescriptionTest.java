package org.repeato.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Normalisierung der Makro-Beschreibung aus Dialog-Eingaben (`docs/plan.md` §29). */
class MacroDescriptionTest {

    @Test
    void trimmtUmgebendeLeerzeichen() {
        assertEquals("Rechnung anlegen", MacroDescription.normalize("  Rechnung anlegen \t"));
    }

    @Test
    void leereEingabeWirdZuNull() {
        assertNull(MacroDescription.normalize("   "));
    }

    @Test
    void nullBleibtNull() {
        assertNull(MacroDescription.normalize(null));
    }
}
