package org.repeato.backend;

import org.repeato.model.ScreenInfo;

import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

/**
 * Aktuelles Monitor-Setup über AWT — von {@code RobotInputSink} und {@code
 * JNativeHookInputSource} gleichermaßen gebraucht (`docs/plan.md` §6), deshalb hier einmal
 * statt zweimal.
 *
 * <p>Bei Windows-Bildschirmskalierung ≠ 100 % meldet AWT die Monitorgrenzen in Javas
 * logischen (skalierten) Pixeln, während der globale Hook von {@code JNativeHook} die
 * Maus in physischen Pixeln meldet. Damit {@code recordedScreens}/{@code currentScreens}
 * zum tatsächlich aufgezeichneten Koordinatenraum passen, werden die Grenzen hier je
 * Monitor in physische Pixel umgerechnet (`docs/plan.md` §6).
 */
public final class AwtScreens {

    private AwtScreens() {
    }

    /**
     * Rohdaten eines Monitors aus AWT, vor der Umrechnung in physische Pixel — von
     * {@code current()} hier und von {@code DisplayScaling} (braucht zusätzlich die
     * logischen Bounds/Skalierung für die Rückrichtung) gleichermaßen gebraucht, damit die
     * AWT-Abfrage nicht zweimal implementiert wird.
     */
    public record Monitor(int index, boolean primary, Rectangle logicalBounds,
                           double scaleX, double scaleY) {
    }

    public static List<Monitor> query() {
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsDevice[] devices = ge.getScreenDevices();
        GraphicsDevice defaultDevice = ge.getDefaultScreenDevice();
        List<Monitor> monitors = new ArrayList<>(devices.length);
        for (int i = 0; i < devices.length; i++) {
            GraphicsConfiguration config = devices[i].getDefaultConfiguration();
            AffineTransform scale = config.getDefaultTransform();
            monitors.add(new Monitor(i, devices[i].equals(defaultDevice), config.getBounds(),
                    scale.getScaleX(), scale.getScaleY()));
        }
        return monitors;
    }

    public static List<ScreenInfo> current() {
        return query().stream()
                .map(m -> toPhysical(m.index(), m.primary(), m.logicalBounds(), m.scaleX(), m.scaleY()))
                .toList();
    }

    /**
     * Rechnet Javas logische (skalierte) Bildschirmgrenzen eines Monitors in physische
     * Pixel um. Reine Funktion, deshalb ohne Bildschirm testbar.
     */
    static ScreenInfo toPhysical(int index, boolean primary, Rectangle logicalBounds,
                                  double scaleX, double scaleY) {
        Rectangle physical = toPhysicalBounds(logicalBounds, scaleX, scaleY);
        return new ScreenInfo(index, primary, physical.x, physical.y, physical.width, physical.height);
    }

    /** Rundungsformel logisch → physisch, auch von {@code DisplayScaling} gebraucht. */
    public static Rectangle toPhysicalBounds(Rectangle logicalBounds, double scaleX, double scaleY) {
        return new Rectangle(
                (int) Math.round(logicalBounds.x * scaleX),
                (int) Math.round(logicalBounds.y * scaleY),
                (int) Math.round(logicalBounds.width * scaleX),
                (int) Math.round(logicalBounds.height * scaleY));
    }
}
