package org.repeato.ui;

import org.junit.jupiter.api.Test;
import org.repeato.element.ElementLevel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Lesbare Darstellung eines Selektors im Schritt-Editor (`docs/plan.md` §36). */
class SelectorTextTest {

    @Test
    void eineZeileProEbeneMitEinrueckung() {
        String text = SelectorText.format(List.of(
                new ElementLevel("application", "Firefox", null),
                new ElementLevel("document web", "Spike-Testseite", null),
                new ElementLevel("push button", "Klick mich", "b")));

        assertEquals("""
                application „Firefox“
                  document web „Spike-Testseite“
                    push button „Klick mich“ #b""", text);
    }

    @Test
    void ohneNameNurRolle() {
        assertEquals("push button", SelectorText.format(List.of(new ElementLevel("push button", "", null))));
        assertEquals("push button", SelectorText.format(List.of(new ElementLevel("push button", null, null))));
    }

    @Test
    void leererSelektor() {
        assertEquals("(kein Selektor)", SelectorText.format(List.of()));
        assertEquals("(kein Selektor)", SelectorText.format(null));
    }
}
