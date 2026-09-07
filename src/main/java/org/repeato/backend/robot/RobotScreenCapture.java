package org.repeato.backend.robot;

import org.repeato.backend.AwtScreens;
import org.repeato.recorder.ScreenCapture;

import java.awt.AWTException;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * {@link ScreenCapture}-Implementierung auf {@code java.awt.Robot} (`docs/plan.md` §4/§11,
 * Architekturregel 2). Reiner Adapter — Mittelpunkt und Ausschnittgröße kommen in physischen
 * Pixeln (Koordinatenraum des Kerns, `docs/plan.md` §6) und werden hier mit dem
 * Skalierungsfaktor des enthaltenden Monitors in Javas logischen Raum umgerechnet, den
 * {@code Robot} erwartet — gleiches Muster wie {@code RobotInputSink}/{@code
 * DisplayScaling}. Das Rechteck wird zusätzlich auf die logischen Grenzen dieses Monitors
 * geklemmt, damit ein Klick nahe am Bildschirmrand nicht zu einem Ausschnitt führt, der über
 * den Rand hinausragt — {@code Robot.createScreenCapture} wirft dafür sonst eine
 * {@code IllegalArgumentException}.
 *
 * <p><b>Nur manuell verifizierbar</b> (`docs/plan.md` §18, `CLAUDE.md`): Auf der
 * Wayland-Entwicklungsmaschine kompiliert und instanziiert diese Klasse, ob der Ausschnitt
 * tatsächlich den erwarteten Bildschirminhalt zeigt, lässt sich hier nicht prüfen.
 */
public final class RobotScreenCapture implements ScreenCapture {

    private final Robot robot;

    public RobotScreenCapture() throws AWTException {
        this.robot = new Robot();
    }

    @Override
    public BufferedImage capture(int centerX, int centerY, int width, int height) {
        try {
            return robot.createScreenCapture(logicalRect(centerX, centerY, width, height));
        } catch (RuntimeException e) {
            // Screenshots sind entbehrlich (`docs/plan.md` §11) — ein Fehlschlag darf die
            // Aufnahme nicht abbrechen.
            return null;
        }
    }

    private Rectangle logicalRect(int physCenterX, int physCenterY, int physWidth, int physHeight) {
        MonitorMatch match = containingMonitor(physCenterX, physCenterY);
        AwtScreens.Monitor monitor = match.monitor();
        Rectangle physicalBounds = match.physicalBounds();
        double logicalCenterX = monitor.logicalBounds().x + (physCenterX - physicalBounds.x) / monitor.scaleX();
        double logicalCenterY = monitor.logicalBounds().y + (physCenterY - physicalBounds.y) / monitor.scaleY();
        double logicalWidth = physWidth / monitor.scaleX();
        double logicalHeight = physHeight / monitor.scaleY();

        int x = (int) Math.round(logicalCenterX - logicalWidth / 2);
        int y = (int) Math.round(logicalCenterY - logicalHeight / 2);
        int w = Math.max(1, (int) Math.round(logicalWidth));
        int h = Math.max(1, (int) Math.round(logicalHeight));
        return clampToMonitor(new Rectangle(x, y, w, h), monitor.logicalBounds());
    }

    /** Monitor zusammen mit seinen physischen Bounds, damit sie nicht mehrfach neu berechnet werden müssen. */
    private record MonitorMatch(AwtScreens.Monitor monitor, Rectangle physicalBounds) {
    }

    private MonitorMatch containingMonitor(int physX, int physY) {
        List<AwtScreens.Monitor> monitors = AwtScreens.query();
        for (AwtScreens.Monitor monitor : monitors) {
            Rectangle physicalBounds = AwtScreens.toPhysicalBounds(
                    monitor.logicalBounds(), monitor.scaleX(), monitor.scaleY());
            if (physicalBounds.contains(physX, physY)) {
                return new MonitorMatch(monitor, physicalBounds);
            }
        }
        for (AwtScreens.Monitor monitor : monitors) {
            if (monitor.primary()) {
                Rectangle physicalBounds = AwtScreens.toPhysicalBounds(
                        monitor.logicalBounds(), monitor.scaleX(), monitor.scaleY());
                return new MonitorMatch(monitor, physicalBounds);
            }
        }
        throw new IllegalStateException("Kein Primärmonitor in der aktuellen Bildschirmkonfiguration gefunden");
    }

    private Rectangle clampToMonitor(Rectangle rect, Rectangle monitorLogicalBounds) {
        int w = Math.min(rect.width, monitorLogicalBounds.width);
        int h = Math.min(rect.height, monitorLogicalBounds.height);
        int x = Math.max(monitorLogicalBounds.x, Math.min(rect.x, monitorLogicalBounds.x + monitorLogicalBounds.width - w));
        int y = Math.max(monitorLogicalBounds.y, Math.min(rect.y, monitorLogicalBounds.y + monitorLogicalBounds.height - h));
        return new Rectangle(x, y, w, h);
    }
}
