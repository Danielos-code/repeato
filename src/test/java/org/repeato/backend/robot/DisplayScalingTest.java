package org.repeato.backend.robot;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Reine Umrechnung physisch → logisch (`docs/plan.md` §6) für den {@code Robot}-Adapter —
 * ohne Bildschirm testbar. Der Kern und {@code JNativeHook} bleiben im physischen
 * Koordinatenraum; nur {@code Robot} braucht Javas logische (skalierte) Pixel.
 */
class DisplayScalingTest {

    @Test
    void einzelnerMonitorMitSkalierungWirdHeruntergerechnet() {
        DisplayScaling.Geometry screen = new DisplayScaling.Geometry(
                0, 0, 1920, 1080, 0, 0, 1.5, 1.5, true);

        Point2D.Double logical = DisplayScaling.toLogical(1495, 750, List.of(screen));

        assertEquals(1495 / 1.5, logical.x, 0.001);
        assertEquals(750 / 1.5, logical.y, 0.001);
    }

    @Test
    void zweiterMonitorMitEigenerSkalierungUndVersatz() {
        // Primär: 1920x1080 physisch bei 150% -> logisch 1280x720, beginnt bei (0,0).
        DisplayScaling.Geometry primary = new DisplayScaling.Geometry(
                0, 0, 1920, 1080, 0, 0, 1.5, 1.5, true);
        // Sekundär: rechts daneben, physisch ab x=1920, eigene Skalierung 100%.
        DisplayScaling.Geometry secondary = new DisplayScaling.Geometry(
                1920, 0, 1280, 1024, 1280, 0, 1.0, 1.0, false);

        Point2D.Double logical = DisplayScaling.toLogical(2000, 100, List.of(primary, secondary));

        assertEquals(1280 + (2000 - 1920) / 1.0, logical.x, 0.001);
        assertEquals(100 / 1.0, logical.y, 0.001);
    }

    @Test
    void punktAusserhalbAllerMonitoreFaelltAufPrimaerenZurueck() {
        DisplayScaling.Geometry primary = new DisplayScaling.Geometry(
                0, 0, 1920, 1080, 0, 0, 1.5, 1.5, true);
        DisplayScaling.Geometry secondary = new DisplayScaling.Geometry(
                1920, 0, 1280, 1024, 1280, 0, 1.0, 1.0, false);

        Point2D.Double logical = DisplayScaling.toLogical(-30, 5000, List.of(primary, secondary));

        assertEquals(-30 / 1.5, logical.x, 0.001);
        assertEquals(5000 / 1.5, logical.y, 0.001);
    }

    @Test
    void unterschiedlicheSkalierungProAchseWirdUnabhaengigAngewendet() {
        DisplayScaling.Geometry screen = new DisplayScaling.Geometry(
                0, 0, 2000, 750, 0, 0, 2.0, 1.5, true);

        Point2D.Double logical = DisplayScaling.toLogical(400, 300, List.of(screen));

        assertEquals(200, logical.x, 0.001);
        assertEquals(200, logical.y, 0.001);
    }
}
