package org.repeato.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Rückfrage und Statuszeile beim Löschen eines Makros (`docs/plan.md` §28).
 */
class DeleteMacroTextTest {

    @Test
    void rueckfrageMitPapierkorbOhneZeitplanUndOhneAenderungen() {
        assertEquals("""
                Makro „Login“ löschen?

                Es wird samt Screenshots in den Papierkorb verschoben.""",
                DeleteMacroText.confirmation("Login", true, 0, false));
    }

    @Test
    void rueckfrageOhnePapierkorbWarntVorEndgueltigemLoeschen() {
        assertEquals("""
                Makro „Login“ löschen?

                Es wird samt Screenshots endgültig gelöscht — kein Papierkorb verfügbar.""",
                DeleteMacroText.confirmation("Login", false, 0, false));
    }

    @Test
    void rueckfrageNenntEinenZeitplanEintragInEinzahl() {
        assertEquals("""
                Makro „Login“ löschen?

                Es wird samt Screenshots in den Papierkorb verschoben.
                1 Zeitplan-Eintrag wird ebenfalls entfernt.""",
                DeleteMacroText.confirmation("Login", true, 1, false));
    }

    @Test
    void rueckfrageNenntMehrereZeitplanEintraegeUndUngespeicherteAenderungen() {
        assertEquals("""
                Makro „Login“ löschen?

                Es wird samt Screenshots in den Papierkorb verschoben.
                3 Zeitplan-Einträge werden ebenfalls entfernt.
                Ungespeicherte Änderungen gehen verloren.""",
                DeleteMacroText.confirmation("Login", true, 3, true));
    }

    @Test
    void statusNachPapierkorbOhneZeitplan() {
        assertEquals("In den Papierkorb verschoben: Login", DeleteMacroText.status("Login", true, 0));
    }

    @Test
    void statusNachEndgueltigemLoeschen() {
        assertEquals("Endgültig gelöscht: Login", DeleteMacroText.status("Login", false, 0));
    }

    @Test
    void statusNenntEinenEntferntenZeitplanEintragInEinzahl() {
        assertEquals("In den Papierkorb verschoben: Login (1 Zeitplan-Eintrag entfernt)",
                DeleteMacroText.status("Login", true, 1));
    }

    @Test
    void statusNenntMehrereEntfernteZeitplanEintraege() {
        assertEquals("In den Papierkorb verschoben: Login (2 Zeitplan-Einträge entfernt)",
                DeleteMacroText.status("Login", true, 2));
    }
}
