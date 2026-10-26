package org.repeato.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Escaping von Nutzertext für Swing-HTML-Labels (`docs/plan.md` §29). */
class HtmlTextTest {

    @Test
    void maskiertHtmlSonderzeichen() {
        assertEquals("a &lt;b&gt; &amp; &quot;c&quot; &#39;d&#39;", HtmlText.escape("a <b> & \"c\" 'd'"));
    }

    @Test
    void laesstNormalenTextUnveraendert() {
        assertEquals("Rechnung anlegen — Ä", HtmlText.escape("Rechnung anlegen — Ä"));
    }
}
