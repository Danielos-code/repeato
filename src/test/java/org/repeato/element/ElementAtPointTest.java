package org.repeato.element;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Element unter dem Mauszeiger für die Aufnahme (`docs/plan.md` §36, S22). */
class ElementAtPointTest {

    private static FakeElement button(String name) {
        return new FakeElement("push button", name).bounds(100, 100, 80, 20).actions("press");
    }

    private static FakeElement window(FakeElement... children) {
        return new FakeElement("frame", "Fenster").bounds(10, 40, 800, 600).active().add(children);
    }

    private static FakeElement app(FakeElement... windows) {
        return new FakeElement("application", "Firefox").add(windows);
    }

    private static Optional<List<Element>> find(Element... apps) {
        return ElementAtPoint.find(List.of(apps), 110, 110, () -> false);
    }

    private static void assertTarget(Element expected, Optional<List<Element>> path) {
        assertTrue(path.isPresent());
        assertEquals(expected, path.get().get(path.get().size() - 1));
    }

    @Test
    void liefertDenPfadVonDerAnwendungBisZumZiel() {
        FakeElement button = button("OK");
        FakeElement panel = new FakeElement("panel", "").bounds(50, 50, 300, 300).add(button);
        FakeElement window = window(panel);
        FakeElement app = app(window);

        assertEquals(List.of(app, window, panel, button), find(app).orElseThrow());
    }

    @Test
    void suchtNurImAktivenFenster() {
        FakeElement inactive = new FakeElement("frame", "Anderes").bounds(10, 40, 800, 600).add(button("Falsch"));
        FakeElement right = button("Richtig");

        assertTarget(right, find(app(inactive), app(window(right))));
        assertTrue(find(app(inactive)).isEmpty());
    }

    @Test
    void mehrereAktiveFensterAmPunktSindNichtEindeutig() {
        assertTrue(find(app(window(button("A"))), app(window(button("B")))).isEmpty());
    }

    @Test
    void aktivesFensterAusserhalbDesPunktsZaehltNicht() {
        FakeElement elsewhere = new FakeElement("frame", "").bounds(500, 500, 50, 50).active().add(button("A"));
        FakeElement right = button("B");

        assertTarget(right, find(app(elsewhere, window(right))));
    }

    @Test
    void fensterOhneBildschirmpositionLiefertNichts() {
        FakeElement gtk4 = new FakeElement("frame", "").bounds(0, 0, 800, 600).active().add(button("A"));
        FakeElement unknown = new FakeElement("frame", "").active().add(button("A"));

        assertTrue(find(app(gtk4)).isEmpty());
        assertTrue(find(app(unknown)).isEmpty());
    }

    @Test
    void fensterAmLinkenOderOberenRandHatEineGueltigePosition() {
        FakeElement a = button("A");
        FakeElement left = new FakeElement("frame", "").bounds(0, 32, 800, 600).active().add(a);
        FakeElement top = new FakeElement("frame", "").bounds(40, 0, 800, 600).active().add(a);

        assertTarget(a, find(app(left)));
        assertTarget(a, find(app(top)));
    }

    @Test
    void elementeNebenDemPunktUndAusgeblendeteZaehlenNicht() {
        FakeElement beside = new FakeElement("push button", "Daneben").bounds(300, 100, 80, 20).actions("press");
        FakeElement hiddenTab = new FakeElement("document web", "Tab 2").bounds(10, 60, 800, 500).hidden()
                .add(button("Im Hintergrund"));

        assertTrue(find(app(window(beside, hiddenTab))).isEmpty());
    }

    @Test
    void elementOhnePositionWirdDurchsuchtAberNichtGewaehlt() {
        FakeElement target = button("OK");
        FakeElement noBounds = new FakeElement("section", "x").actions("click").add(target);
        FakeElement notCached = new FakeElement("section", "x").bounds(-1, -1, 5, 5).actions("click");
        FakeElement flat = new FakeElement("section", "x").bounds(100, 100, 0, 0).actions("click");

        assertTarget(target, find(app(window(noBounds, notCached, flat))));
        assertTrue(find(app(window(notCached, flat))).isEmpty());
    }

    @Test
    void gescrollterBereichMitNegativerPositionWirdDurchsucht() {
        FakeElement target = button("OK");
        FakeElement scrolled = new FakeElement("section", "").bounds(10, -900, 800, 5000).add(target);

        assertTarget(target, find(app(window(scrolled))));
    }

    @Test
    void nachfahreGewinntGegenVorfahreUndSpaeteresGegenFrueheres() {
        FakeElement inner = button("Innen");
        FakeElement outer = new FakeElement("link", "Aussen").bounds(90, 90, 200, 60).actions("jump").add(inner);
        assertTarget(inner, find(app(window(outer))));

        FakeElement deepBelow = new FakeElement("panel", "").bounds(50, 50, 300, 300)
                .add(new FakeElement("panel", "").bounds(50, 50, 300, 300).add(button("Verdeckt")));
        FakeElement dialog = button("Dialog");
        assertTarget(dialog, find(app(window(deepBelow, dialog))));
    }

    @Test
    void nurKlickartigeAktionenZaehlen() {
        FakeElement label = new FakeElement("label", "Text").bounds(100, 100, 50, 20).actions("click ancestor");
        FakeElement link = new FakeElement("link", "Mehr").bounds(100, 100, 50, 20).actions("jump").add(label);
        assertTarget(link, find(app(window(link))));

        FakeElement slider = new FakeElement("slider", "Lautstärke").bounds(100, 100, 50, 20).actions("increment");
        assertTrue(find(app(window(slider))).isEmpty());
    }

    @Test
    void textfeldLiefertNichtsAuchNichtDasElementDarunter() {
        FakeElement entry = new FakeElement("entry", "Name").bounds(100, 100, 80, 20).actions("activate");
        FakeElement below = new FakeElement("section", "Feld").bounds(90, 90, 200, 60).actions("click").add(entry);

        assertTrue(find(app(window(below))).isEmpty());
    }

    @Test
    void dokumentUndFensterSindKeinKlickziel() {
        FakeElement document = new FakeElement("document web", "Seite").bounds(10, 60, 800, 500).actions("click");

        assertTrue(find(app(window(document))).isEmpty());
    }

    @Test
    void verschwundeneElementeWerdenUebersprungen() {
        FakeElement target = button("OK");
        FakeElement gone = new FakeElement("panel", "").bounds(50, 50, 300, 300).broken();
        FakeElement brokenState = new FakeElement("panel", "") {
            @Override
            public Bounds bounds() {
                throw new IllegalStateException("weg");
            }
        };
        FakeElement brokenWindow = new FakeElement("frame", "") {
            @Override
            public boolean isActive() {
                throw new IllegalStateException("weg");
            }
        };

        assertTarget(target, find(app().broken(), app(brokenWindow), app(window(target, gone, brokenState))));
    }

    @Test
    void brichtAbWennDasBudgetAufgebrauchtIst() {
        List<Element> apps = List.of(app(window(button("OK"))));
        assertTrue(ElementAtPoint.find(apps, 110, 110, () -> true).isEmpty());

        List<Boolean> calls = new ArrayList<>();
        assertTrue(ElementAtPoint.find(apps, 110, 110, () -> {
            calls.add(true);
            return calls.size() > 1;
        }).isEmpty());
    }

    @Test
    void riesigerBaumBrichtOhneErgebnisAb() {
        FakeElement window = window(button("OK"));
        for (int i = 0; i < SelectorMatcher.MAX_NODES; i++) {
            window.add(new FakeElement("panel", ""));
        }

        assertTrue(find(app(window)).isEmpty());
    }
}
