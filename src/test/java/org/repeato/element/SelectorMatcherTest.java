package org.repeato.element;

import org.junit.jupiter.api.Test;
import org.repeato.coordinates.AbsolutePoint;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Suche eines Elements per Selektor im nachgebauten Baum (`docs/plan.md` §36). */
class SelectorMatcherTest {

    private static ElementLevel level(String role, String name) {
        return new ElementLevel(role, name, null);
    }

    private static ElementLevel level(String role, String name, String id) {
        return new ElementLevel(role, name, id);
    }

    /** Firefox-ähnlicher Baum: Anwendung → Fenster → namenlose Zwischenknoten → Dokument → Button. */
    private final FakeElement button = new FakeElement("push button", "Klick mich").attr("id", "b").actions("press");
    private final FakeElement firefox = new FakeElement("application", "Firefox").add(
            new FakeElement("frame", "Spike-Testseite — Mozilla Firefox").add(
                    new FakeElement("panel", "").add(
                            new FakeElement("document web", "Spike-Testseite").add(
                                    new FakeElement("section", "").add(
                                            new FakeElement("entry", "Name").attr("id", "n"),
                                            button)))));
    private final FakeElement editorButton = new FakeElement("push button", "Klick mich").actions("click");
    private final FakeElement editor = new FakeElement("application", "gnome-text-editor").add(
            new FakeElement("frame", "Unbenannt").add(editorButton));

    private Optional<Element> find(List<ElementLevel> selector) {
        return SelectorMatcher.find(List.of(editor, firefox), selector, null);
    }

    @Test
    void findetZielUeberBenannteEbenenOhneZwischenknoten() {
        Optional<Element> found = find(List.of(
                level("application", "Firefox"),
                level("document web", "Spike-Testseite"),
                level("push button", "Klick mich")));

        assertSame(button, found.orElseThrow());
    }

    @Test
    void ersteEbeneBestimmtDieAnwendung() {
        Optional<Element> found = find(List.of(
                level("application", "gnome-text-editor"),
                level("push button", "Klick mich")));

        assertSame(editorButton, found.orElseThrow());
    }

    @Test
    void idMussPassenWennAngegeben() {
        assertSame(button, find(List.of(level("application", "Firefox"),
                level("push button", "Klick mich", "b"))).orElseThrow());
        assertTrue(find(List.of(level("application", "Firefox"),
                level("push button", "Klick mich", "anders"))).isEmpty());
    }

    @Test
    void rolleUndNameMuessenExaktPassen() {
        assertTrue(find(List.of(level("application", "Firefox"), level("push button", "klick mich"))).isEmpty());
        assertTrue(find(List.of(level("application", "Firefox"), level("button", "Klick mich"))).isEmpty());
    }

    @Test
    void ebenenMuessenInDerReihenfolgeVerschachteltSein() {
        // Der Button liegt nicht unter einem Element namens "Name"
        assertTrue(find(List.of(level("application", "Firefox"),
                level("entry", "Name"), level("push button", "Klick mich"))).isEmpty());
    }

    @Test
    void unbekannteAnwendungLiefertNichts() {
        assertTrue(find(List.of(level("application", "Chromium"), level("push button", "Klick mich"))).isEmpty());
    }

    @Test
    void leererSelektorLiefertNichts() {
        assertTrue(find(List.of()).isEmpty());
        assertTrue(SelectorMatcher.find(List.of(firefox), null, null).isEmpty());
    }

    @Test
    void ausgeblendeteTeilbaeumeWerdenUebersprungen() {
        FakeElement hiddenButton = new FakeElement("push button", "OK");
        FakeElement app = new FakeElement("application", "App").add(
                new FakeElement("frame", "Hintergrund-Tab").hidden().add(hiddenButton));

        assertTrue(SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")), null).isEmpty());
    }

    @Test
    void ausgeblendetesZielZaehltNicht() {
        FakeElement app = new FakeElement("application", "App").add(
                new FakeElement("push button", "OK").hidden());

        assertTrue(SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")), null).isEmpty());
    }

    @Test
    void anwendungsknotenBrauchtKeinShowing() {
        FakeElement target = new FakeElement("push button", "OK");
        FakeElement app = new FakeElement("application", "App").hidden().add(target);

        assertSame(target, SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")), null).orElseThrow());
    }

    @Test
    void selektorNurMitAnwendungFindetDieAnwendung() {
        assertSame(firefox, find(List.of(level("application", "Firefox"))).orElseThrow());
    }

    @Test
    void mehrereTrefferOhneBezugspunktErsterInBaumreihenfolge() {
        FakeElement first = new FakeElement("push button", "OK");
        FakeElement second = new FakeElement("push button", "OK");
        FakeElement app = new FakeElement("application", "App").add(
                new FakeElement("panel", "").add(first), second);

        assertSame(first, SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")), null).orElseThrow());
    }

    @Test
    void mehrereTrefferMitBezugspunktDerNaechstgelegene() {
        FakeElement left = new FakeElement("push button", "OK").bounds(0, 0, 100, 20);
        FakeElement right = new FakeElement("push button", "OK").bounds(800, 600, 100, 20);
        FakeElement app = new FakeElement("application", "App").add(left, right);

        assertSame(right, SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")),
                new AbsolutePoint(820, 590)).orElseThrow());
    }

    @Test
    void ungueltigeRechteckeZaehlenBeimNaechstenNichtMit() {
        // Firefox meldet beim ersten Abfragen -1,-1 (§35 Befund 2b) — dann gilt die Baumreihenfolge
        FakeElement first = new FakeElement("push button", "OK").bounds(-1, -1, -1, -1);
        FakeElement second = new FakeElement("push button", "OK").bounds(800, 600, 100, 20);
        FakeElement app = new FakeElement("application", "App").add(first, second);

        assertSame(first, SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")),
                new AbsolutePoint(820, 590)).orElseThrow());
    }

    @Test
    void gleicherTrefferUeberZweiPfadeZaehltEinmal() {
        // "panel" passt zweimal verschachtelt — der Button darunter darf nicht doppelt gefunden werden
        FakeElement target = new FakeElement("push button", "OK").bounds(0, 0, 10, 10);
        FakeElement app = new FakeElement("application", "App").add(
                new FakeElement("panel", "P").add(new FakeElement("panel", "P").add(target)));

        assertSame(target, SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("panel", "P"), level("push button", "OK")),
                new AbsolutePoint(5, 5)).orElseThrow());
    }

    @Test
    void kaputterTeilbaumWirdUebersprungen() {
        FakeElement target = new FakeElement("push button", "OK");
        FakeElement app = new FakeElement("application", "App").add(
                new FakeElement("frame", "weg").broken(), target);

        assertSame(target, SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")), null).orElseThrow());
    }

    @Test
    void fehlenderNameImSelektorPasstNurAufLeerenNamen() {
        FakeElement unnamed = new FakeElement("push button", "");
        FakeElement app = new FakeElement("application", "App").add(
                new FakeElement("push button", "OK"), unnamed);

        assertSame(unnamed, SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", null)), null).orElseThrow());
    }

    @Test
    void sucheBrichtNachKnotenobergrenzeAb() {
        FakeElement app = new FakeElement("application", "App");
        FakeElement parent = app;
        for (int i = 0; i < SelectorMatcher.MAX_NODES + 10; i++) {
            FakeElement child = new FakeElement("panel", "");
            parent.add(child);
            parent = child;
        }
        parent.add(new FakeElement("push button", "OK"));

        assertTrue(SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")), null).isEmpty());
    }

    @Test
    void ohneAnwendungslisteNichts() {
        assertTrue(SelectorMatcher.find(null, List.of(level("application", "App")), null).isEmpty());
    }

    @Test
    void kinderNullZaehltAlsBlatt() {
        FakeElement noChildren = new FakeElement("frame", "F") {
            @Override
            public List<Element> children() {
                return null;
            }
        };
        FakeElement app = new FakeElement("application", "App").add(noChildren);

        assertTrue(SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")), null).isEmpty());
    }

    @Test
    void idVergleichOhneAttributeSchlaegtFehl() {
        FakeElement noAttributes = new FakeElement("push button", "OK") {
            @Override
            public Map<String, String> attributes() {
                return null;
            }
        };
        FakeElement app = new FakeElement("application", "App").add(noAttributes);

        assertTrue(SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK", "b")), null).isEmpty());
    }

    @Test
    void trefferOhneRechteckErzwingtBaumreihenfolge() {
        FakeElement first = new FakeElement("push button", "OK");
        FakeElement second = new FakeElement("push button", "OK").bounds(800, 600, 100, 20);
        FakeElement app = new FakeElement("application", "App").add(first, second);

        assertSame(first, SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")),
                new AbsolutePoint(820, 590)).orElseThrow());
    }

    @Test
    void naechsterTrefferAuchWennErZuerstKommt() {
        FakeElement near = new FakeElement("push button", "OK").bounds(0, 0, 20, 20);
        FakeElement far = new FakeElement("push button", "OK").bounds(800, 600, 100, 20);
        FakeElement app = new FakeElement("application", "App").add(near, far);

        assertSame(near, SelectorMatcher.find(List.of(app),
                List.of(level("application", "App"), level("push button", "OK")),
                new AbsolutePoint(5, 5)).orElseThrow());
    }
}
