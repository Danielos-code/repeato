package org.repeato.backend;

import org.junit.jupiter.api.Test;
import org.repeato.model.ScreenInfo;

import java.awt.Rectangle;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reine Umrechnung logisch → physisch (`docs/plan.md` §6) — ohne Bildschirm testbar. Die
 * AWT-Abfrage selbst ({@link AwtScreens#current()}) bleibt nur manuell prüfbar.
 */
class AwtScreensTest {

    @Test
    void beiSkalierungEinsBleibenGrenzenUnveraendert() {
        ScreenInfo result = AwtScreens.toPhysical(0, true, new Rectangle(0, 0, 1280, 720), 1.0, 1.0);

        assertEquals(new ScreenInfo(0, true, 0, 0, 1280, 720), result);
    }

    @Test
    void beiEinhundertfuenfzigProzentWerdenGrenzenHochskaliert() {
        ScreenInfo result = AwtScreens.toPhysical(0, true, new Rectangle(0, 0, 1280, 720), 1.5, 1.5);

        assertEquals(new ScreenInfo(0, true, 0, 0, 1920, 1080), result);
    }

    @Test
    void ursprungEinesNichtPrimaeenMonitorsWirdMitskaliert() {
        ScreenInfo result = AwtScreens.toPhysical(1, false, new Rectangle(1280, 0, 1024, 768), 1.25, 1.25);

        assertEquals(new ScreenInfo(1, false, 1600, 0, 1280, 960), result);
    }

    @Test
    void rundetAufGanzePixelKaufmaennisch() {
        ScreenInfo result = AwtScreens.toPhysical(0, true, new Rectangle(0, 0, 1023, 767), 1.25, 1.25);

        assertEquals(1279, result.width());
        assertEquals(959, result.height());
    }

    @Test
    void unterschiedlicheSkalierungProAchseWirdUnabhaengigAngewendet() {
        ScreenInfo result = AwtScreens.toPhysical(0, true, new Rectangle(0, 0, 1000, 500), 2.0, 1.5);

        assertTrue(result.width() == 2000 && result.height() == 750);
    }

    /**
     * Reproduziert den realen Bug (`docs/plan.md` §6, Nachtrag 2026-09-10): AWT meldete für
     * den zweiten Monitor bei 150 % auf beiden Monitoren einen Ursprung, der beim
     * Hochrechnen eine Phantom-Lücke von 960px erzeugte (`x:2880` statt echter `x:1920`).
     * Die native Quelle kennt die echte Lage; Größe und Primär-Status stimmen überein,
     * also gewinnt der native Wert.
     */
    @Test
    void nativeGeometrieErsetztFalscheHochrechnungBeiGleicherSkalierung() {
        AwtScreens.Monitor primary = new AwtScreens.Monitor(
                0, true, new Rectangle(0, 0, 1280, 720), 1.5, 1.5, new Rectangle(0, 0, 1920, 1080));
        AwtScreens.Monitor secondary = new AwtScreens.Monitor(
                1, false, new Rectangle(1920, 0, 1280, 720), 1.5, 1.5, new Rectangle(2880, 0, 1920, 1080));

        List<WindowsMonitors.NativeMonitor> nativeMonitors = List.of(
                new WindowsMonitors.NativeMonitor(new Rectangle(0, 0, 1920, 1080), true),
                new WindowsMonitors.NativeMonitor(new Rectangle(1920, 0, 1920, 1080), false));

        List<AwtScreens.Monitor> result = AwtScreens.applyNativeBounds(List.of(primary, secondary), nativeMonitors);

        assertEquals(new Rectangle(0, 0, 1920, 1080), result.get(0).physicalBounds());
        assertEquals(new Rectangle(1920, 0, 1920, 1080), result.get(1).physicalBounds());
    }

    @Test
    void fallbackAufHochrechnungBeiUnterschiedlicherMonitoranzahl() {
        AwtScreens.Monitor primary = new AwtScreens.Monitor(
                0, true, new Rectangle(0, 0, 1280, 720), 1.5, 1.5, new Rectangle(0, 0, 1920, 1080));

        List<WindowsMonitors.NativeMonitor> nativeMonitors = List.of(
                new WindowsMonitors.NativeMonitor(new Rectangle(0, 0, 1920, 1080), true),
                new WindowsMonitors.NativeMonitor(new Rectangle(1920, 0, 1920, 1080), false));

        List<AwtScreens.Monitor> result = AwtScreens.applyNativeBounds(List.of(primary), nativeMonitors);

        assertEquals(new Rectangle(0, 0, 1920, 1080), result.get(0).physicalBounds());
    }

    @Test
    void fallbackProMonitorBeiGroessenabweichungAusserhalbToleranz() {
        AwtScreens.Monitor primary = new AwtScreens.Monitor(
                0, true, new Rectangle(0, 0, 1280, 720), 1.5, 1.5, new Rectangle(0, 0, 1920, 1080));
        AwtScreens.Monitor secondary = new AwtScreens.Monitor(
                1, false, new Rectangle(1920, 0, 1024, 768), 1.25, 1.25, new Rectangle(1920, 0, 1280, 960));

        // Native Größe für Monitor 1 passt nicht zur AWT-Hochrechnung (1280x960 erwartet,
        // 800x600 gemeldet) -- z. B. weil die Zuordnungsreihenfolge nicht übereinstimmt.
        List<WindowsMonitors.NativeMonitor> nativeMonitors = List.of(
                new WindowsMonitors.NativeMonitor(new Rectangle(0, 0, 1920, 1080), true),
                new WindowsMonitors.NativeMonitor(new Rectangle(1920, 0, 800, 600), false));

        List<AwtScreens.Monitor> result = AwtScreens.applyNativeBounds(List.of(primary, secondary), nativeMonitors);

        assertEquals(new Rectangle(0, 0, 1920, 1080), result.get(0).physicalBounds());
        assertEquals(new Rectangle(1920, 0, 1280, 960), result.get(1).physicalBounds());
    }

    @Test
    void fallbackBeiVertauschtemPrimaermonitor() {
        AwtScreens.Monitor primary = new AwtScreens.Monitor(
                0, true, new Rectangle(0, 0, 1280, 720), 1.5, 1.5, new Rectangle(0, 0, 1920, 1080));

        // Gleiche Größe, aber an Position 0 meldet Windows den Monitor nicht als primär --
        // starkes Indiz, dass die Zuordnungsreihenfolge nicht übereinstimmt.
        List<WindowsMonitors.NativeMonitor> nativeMonitors = List.of(
                new WindowsMonitors.NativeMonitor(new Rectangle(1920, 0, 1920, 1080), false));

        List<AwtScreens.Monitor> result = AwtScreens.applyNativeBounds(List.of(primary), nativeMonitors);

        assertEquals(new Rectangle(0, 0, 1920, 1080), result.get(0).physicalBounds());
    }

    @Test
    void kleineRundungsabweichungInnerhalbToleranzWirdAkzeptiert() {
        AwtScreens.Monitor primary = new AwtScreens.Monitor(
                0, true, new Rectangle(0, 0, 1280, 720), 1.5, 1.5, new Rectangle(0, 0, 1920, 1080));

        List<WindowsMonitors.NativeMonitor> nativeMonitors = List.of(
                new WindowsMonitors.NativeMonitor(new Rectangle(0, 0, 1919, 1081), true));

        List<AwtScreens.Monitor> result = AwtScreens.applyNativeBounds(List.of(primary), nativeMonitors);

        assertEquals(new Rectangle(0, 0, 1919, 1081), result.get(0).physicalBounds());
    }
}
