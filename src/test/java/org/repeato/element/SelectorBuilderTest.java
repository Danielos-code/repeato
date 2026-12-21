package org.repeato.element;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Selektor aus dem gefundenen Pfad (`docs/plan.md` §36, S22). */
class SelectorBuilderTest {

    private static FakeElement el(String role, String name) {
        return new FakeElement(role, name);
    }

    private static ElementLevel level(String role, String name) {
        return new ElementLevel(role, name, null);
    }

    @Test
    void webseiteBeginntAbDemDokumentOhneFensterUndNamenloseEbenen() {
        Optional<List<ElementLevel>> selector = SelectorBuilder.build(List.of(
                el("application", "Firefox"), el("frame", "Seite — Firefox"), el("panel", "Browser"),
                el("document web", "Seite"), el("section", ""), el("form", "Anmeldung"),
                el("push button", "OK").attr("id", "b")));

        assertEquals(List.of(level("application", "Firefox"), level("document web", "Seite"),
                level("form", "Anmeldung"), new ElementLevel("push button", "OK", "b")), selector.orElseThrow());
    }

    @Test
    void ohneDokumentZaehlenBenannteEbenenUnterhalbDesFensters() {
        assertEquals(List.of(level("application", "gedit"), level("tool bar", "Haupt"), level("push button", "Neu")),
                SelectorBuilder.build(List.of(el("application", "gedit"), el("frame", "Datei"),
                        el("panel", ""), el("tool bar", "Haupt"), el("push button", "Neu"))).orElseThrow());
    }

    @Test
    void namenlosesZielBrauchtEineId() {
        FakeElement app = el("application", "Firefox");
        FakeElement window = el("frame", "x");

        assertEquals(List.of(level("application", "Firefox"), new ElementLevel("push button", null, "menu")),
                SelectorBuilder.build(List.of(app, window, el("push button", "").attr("id", "menu"))).orElseThrow());
        assertTrue(SelectorBuilder.build(List.of(app, window, el("push button", ""))).isEmpty());
        assertTrue(SelectorBuilder.build(List.of(app, window, el("push button", "").attr("id", " "))).isEmpty());
    }

    @Test
    void namenloseAnwendungLiefertNichts() {
        assertTrue(SelectorBuilder.build(List.of(el("application", ""), el("frame", "x"),
                el("push button", "OK"))).isEmpty());
    }

    @Test
    void fehlendeAttributeSindErlaubt() {
        FakeElement noAttributes = new FakeElement("push button", "OK") {
            @Override
            public Map<String, String> attributes() {
                return null;
            }
        };
        assertEquals(level("push button", "OK"), SelectorBuilder.build(List.of(
                el("application", "a"), el("frame", "x"), noAttributes)).orElseThrow().get(1));
    }
}
