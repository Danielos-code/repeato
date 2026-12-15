package org.repeato.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Aufbereitung der Hilfe-Tooltips (S15, `docs/plan.md` §30). */
class TooltipTextTest {

    @Test
    void kurzerTextBleibtUnveraendert() {
        assertEquals("Vollansicht", TooltipText.wrap("Vollansicht"));
    }

    @Test
    void nullUndLeerErgebenKeinenTooltip() {
        assertNull(TooltipText.wrap(null));
        assertNull(TooltipText.wrap("   "));
    }

    @Test
    void langerTextWirdAlsHtmlMitFesterBreiteUmgebrochen() {
        String text = "Spielt das ausgewählte Makro ab, so oft wie unter Wiederholungen eingestellt.";
        assertEquals("<html><body style='width:" + TooltipText.WIDTH_PX + "px'>" + text + "</body></html>",
                TooltipText.wrap(text));
    }

    @Test
    void zeilenumbruchErzwingtHtmlUndWirdZuBr() {
        assertEquals("<html><body style='width:" + TooltipText.WIDTH_PX + "px'>Eins<br>Zwei</body></html>",
                TooltipText.wrap("Eins\nZwei"));
    }

    @Test
    void sonderzeichenWerdenImHtmlMaskiert() {
        String wrapped = TooltipText.wrap("Pfeile <links> & rechts\nzweite Zeile");
        assertTrue(wrapped.contains("Pfeile &lt;links&gt; &amp; rechts<br>zweite Zeile"), wrapped);
    }

    @Test
    void kurzerTextMitSonderzeichenBleibtKlartext() {
        assertEquals("A < B", TooltipText.wrap("A < B"));
    }

    @Test
    void hotkeyWirdAlsZweiteZeileAngehaengt() {
        assertEquals("Aufnahme starten\nTastenkürzel: Strg+Umschalt+R",
                TooltipText.withHotkey("Aufnahme starten", List.of("CTRL", "SHIFT", "R")));
    }

    @Test
    void ohneHotkeyBleibtTextUnveraendert() {
        assertEquals("Aufnahme starten", TooltipText.withHotkey("Aufnahme starten", List.of()));
        assertEquals("Aufnahme starten", TooltipText.withHotkey("Aufnahme starten", null));
    }
}
