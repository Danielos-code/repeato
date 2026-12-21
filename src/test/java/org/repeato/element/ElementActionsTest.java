package org.repeato.element;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Welche AT-SPI-Aktion einem Klick entspricht (`docs/plan.md` §36). */
class ElementActionsTest {

    @Test
    void bevorzugtKlickartigeAktionen() {
        assertEquals(1, ElementActions.clickActionIndex(List.of("showMenu", "press")));
        assertEquals(2, ElementActions.clickActionIndex(List.of("expand or contract", "showMenu", "click")));
        assertEquals(0, ElementActions.clickActionIndex(List.of("activate")));
        assertEquals(1, ElementActions.clickActionIndex(List.of("focus", "jump")));
    }

    @Test
    void grossKleinschreibungEgal() {
        assertEquals(1, ElementActions.clickActionIndex(List.of("SetFocus", "Press")));
    }

    @Test
    void reihenfolgeDerBevorzugungZaehltNichtDieListenreihenfolge() {
        // "click" vor "activate", auch wenn "activate" zuerst steht
        assertEquals(1, ElementActions.clickActionIndex(List.of("activate", "click")));
    }

    @Test
    void ohneBekannteAktionDieErste() {
        assertEquals(0, ElementActions.clickActionIndex(List.of("toggle", "showMenu")));
    }

    @Test
    void ohneAktionenKeine() {
        assertEquals(-1, ElementActions.clickActionIndex(List.of()));
        assertEquals(-1, ElementActions.clickActionIndex(null));
    }

    @Test
    void namenloseAktionenWerdenBeimVergleichUebersprungen() {
        ArrayList<String> names = new ArrayList<>();
        names.add(null);
        names.add("press");
        assertEquals(1, ElementActions.clickActionIndex(names));
    }

    @Test
    void klickartigIstNurEineBekannteAktion() {
        assertTrue(ElementActions.hasClickAction(List.of("increment", "Press")));
        assertFalse(ElementActions.hasClickAction(List.of("increment")));
        assertFalse(ElementActions.hasClickAction(List.of()));
        assertFalse(ElementActions.hasClickAction(null));
        assertFalse(ElementActions.hasClickAction(java.util.Collections.singletonList(null)));
    }
}
