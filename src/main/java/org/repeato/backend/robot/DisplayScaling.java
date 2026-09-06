package org.repeato.backend.robot;

import org.repeato.backend.AwtScreens;

import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * Rechnet eine physische Pixelposition — den Koordinatenraum von {@code JNativeHook} und
 * dem Kern (`docs/plan.md` §6) — in Javas logischen (skalierten) Koordinatenraum um, den
 * {@code java.awt.Robot} erwartet. Reiner Adapter-Baustein von {@code RobotInputSink}
 * (Architekturregel 4) — jeder Monitor bringt seinen eigenen Skalierungsfaktor mit.
 *
 * <p>Bei unterschiedlicher Skalierung benachbarter Monitore kann es direkt an der
 * Monitorgrenze zu einem kleinen Rundungsversatz kommen — das ist, wie Windows selbst
 * gemischte DPI zwischen Monitoren auflöst, keine Lücke dieser Umsetzung
 * (`docs/plan.md` §6).
 */
final class DisplayScaling {

    private DisplayScaling() {
    }

    /** Ein Monitor in beiden Koordinatenräumen: physisch (Hook) und logisch (Robot). */
    record Geometry(int physX, int physY, int physWidth, int physHeight,
                     int logicalX, int logicalY, double scaleX, double scaleY, boolean primary) {
    }

    static Point2D.Double toLogical(int physX, int physY, List<Geometry> screens) {
        Geometry target = findContaining(physX, physY, screens);
        double logicalX = target.logicalX() + (physX - target.physX()) / target.scaleX();
        double logicalY = target.logicalY() + (physY - target.physY()) / target.scaleY();
        return new Point2D.Double(logicalX, logicalY);
    }

    static Point2D.Double currentToLogical(int physX, int physY) {
        return toLogical(physX, physY, currentGeometries());
    }

    private static Geometry findContaining(int x, int y, List<Geometry> screens) {
        for (Geometry screen : screens) {
            if (x >= screen.physX() && x < screen.physX() + screen.physWidth()
                    && y >= screen.physY() && y < screen.physY() + screen.physHeight()) {
                return screen;
            }
        }
        return primaryOf(screens);
    }

    private static Geometry primaryOf(List<Geometry> screens) {
        for (Geometry screen : screens) {
            if (screen.primary()) {
                return screen;
            }
        }
        throw new IllegalStateException("Kein Primärmonitor in der aktuellen Bildschirmkonfiguration gefunden");
    }

    private static List<Geometry> currentGeometries() {
        return AwtScreens.query().stream().map(DisplayScaling::toGeometry).toList();
    }

    private static Geometry toGeometry(AwtScreens.Monitor monitor) {
        Rectangle logicalBounds = monitor.logicalBounds();
        Rectangle physical = AwtScreens.toPhysicalBounds(logicalBounds, monitor.scaleX(), monitor.scaleY());
        return new Geometry(physical.x, physical.y, physical.width, physical.height,
                logicalBounds.x, logicalBounds.y, monitor.scaleX(), monitor.scaleY(), monitor.primary());
    }
}
