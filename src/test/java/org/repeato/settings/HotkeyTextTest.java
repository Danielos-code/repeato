package org.repeato.settings;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Parser für das Hotkey-Textfeld im Einstellungen-Dialog (S9, `docs/plan.md` §15) —
 * kommagetrennte kanonische Tastennamen wie {@code "CTRL,ALT,R"}. Validiert gegen
 * {@link org.repeato.player.KeyCodes}, statt eine eigene Namenstabelle zu pflegen.
 */
class HotkeyTextTest {

    @Test
    void parstEinfacheKombination() {
        Optional<List<String>> result = HotkeyText.parse("CTRL,ALT,R");

        assertEquals(Optional.of(List.of("CTRL", "ALT", "R")), result);
    }

    @Test
    void trimmtLeerzeichenUndNormalisiertGrossschreibung() {
        Optional<List<String>> result = HotkeyText.parse(" ctrl , alt ,  r ");

        assertEquals(Optional.of(List.of("CTRL", "ALT", "R")), result);
    }

    @Test
    void einzelneTasteIstGueltig() {
        assertEquals(Optional.of(List.of("PAUSE")), HotkeyText.parse("PAUSE"));
    }

    @Test
    void leererTextIstUngueltig() {
        assertTrue(HotkeyText.parse("").isEmpty());
        assertTrue(HotkeyText.parse("   ").isEmpty());
    }

    @Test
    void unbekannterTastennameIstUngueltig() {
        assertTrue(HotkeyText.parse("CTRL,NICHT_EXISTENT").isEmpty());
    }

    @Test
    void abschliessendesKommaIstUngueltig() {
        assertTrue(HotkeyText.parse("CTRL,ALT,").isEmpty());
    }

    @Test
    void formatiertZurueckAlsKommagetrennteListe() {
        assertEquals("CTRL,ALT,R", HotkeyText.format(List.of("CTRL", "ALT", "R")));
    }
}
