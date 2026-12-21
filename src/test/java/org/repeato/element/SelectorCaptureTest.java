package org.repeato.element;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Finden, Selektor bauen, Gegenprobe (`docs/plan.md` §36, S22). */
class SelectorCaptureTest {

    private static FakeElement button(String name, int x) {
        return new FakeElement("push button", name).bounds(x, 100, 80, 20).actions("press");
    }

    private static FakeElement window() {
        return new FakeElement("frame", "Fenster").bounds(10, 40, 800, 600);
    }

    private static FakeElementTree tree(FakeElement... windows) {
        return new FakeElementTree(new FakeElement("application", "Firefox").add(windows));
    }

    @Test
    void liefertDenGeprueftenSelektor() {
        assertEquals(List.of(new ElementLevel("application", "Firefox", null),
                        new ElementLevel("push button", "OK", null)),
                SelectorCapture.at(tree(window().active().add(button("OK", 100))), 110, 110, () -> false)
                        .orElseThrow());
    }

    @Test
    void gleichnamigeElementeUnterscheidetDerKlickpunkt() {
        assertTrue(SelectorCapture.at(tree(window().active().add(button("OK", 300), button("OK", 100))),
                110, 110, () -> false).isPresent());
    }

    @Test
    void verwirftSelektorDerEinAnderesElementTrifft() {
        // Doppelgänger ohne Position: Die Suche nimmt dann den ersten in Baumreihenfolge.
        FakeElement twin = new FakeElement("push button", "OK").actions("press");

        assertTrue(SelectorCapture.at(tree(window().active().add(twin, button("OK", 100))),
                110, 110, () -> false).isEmpty());
    }

    @Test
    void verwirftWennDasFensterDanachNichtMehrAktivIst() {
        assertTrue(SelectorCapture.at(tree(window().activeFor(1).add(button("OK", 100))),
                110, 110, () -> false).isEmpty());
    }

    @Test
    void verwirftWennDasBudgetVorDerGegenprobeEndet() {
        FakeElementTree tree = tree(window().active().add(button("OK", 100)));
        AtomicInteger total = new AtomicInteger();
        SelectorCapture.at(tree, 110, 110, () -> {
            total.incrementAndGet();
            return false;
        });
        AtomicInteger calls = new AtomicInteger();

        assertTrue(SelectorCapture.at(tree, 110, 110, () -> calls.incrementAndGet() >= total.get()).isEmpty());
    }

    @Test
    void nichtsGefundenOderNichtBenennbarLiefertNichts() {
        assertTrue(SelectorCapture.at(tree(window().active()), 110, 110, () -> false).isEmpty());
        assertTrue(SelectorCapture.at(tree(window().active().add(button("", 100))), 110, 110, () -> false).isEmpty());
    }
}
