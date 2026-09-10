package org.repeato.backend;

import org.repeato.model.ScreenInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
 *
 * <p><b>Nachtrag 2026-09-10:</b> Die reine Hochrechnung (Ursprung × eigene Skalierung)
 * ist für Nicht-Primärmonitore nicht verlässlich — Javas {@code GraphicsConfiguration}
 * meldet dort einen Ursprung, der nicht garantiert in derselben Einheit steht wie
 * Breite/Höhe desselben Rechtecks (siehe `docs/plan.md` §6). Unter Windows wird die
 * physische Lage deshalb bevorzugt nativ über {@link WindowsMonitors} abgefragt — dieselbe
 * Quelle, aus der auch {@code SetCursorPos} liest — und nur bei Abweichung (andere
 * Monitoranzahl, unpassende Größe oder vertauschter Primärmonitor) fällt ein einzelner
 * Monitor auf die alte Hochrechnung zurück, mit Warnung im Log statt stiller
 * Fehlplatzierung.
 */
public final class AwtScreens {

    private static final Logger log = LoggerFactory.getLogger(AwtScreens.class);

    /** Toleranz in Pixeln beim Breiten-/Höhenvergleich zwischen AWT- und nativer Größe. */
    private static final int SIZE_TOLERANCE_PX = 2;

    private AwtScreens() {
    }

    /**
     * Rohdaten eines Monitors aus AWT, inklusive der physischen Bounds — von
     * {@code current()} hier und von {@code DisplayScaling}/{@code RobotScreenCapture}
     * (brauchen zusätzlich die logischen Bounds/Skalierung für die Rückrichtung)
     * gleichermaßen gebraucht, damit die Abfrage nicht mehrfach implementiert wird.
     */
    public record Monitor(int index, boolean primary, Rectangle logicalBounds,
                           double scaleX, double scaleY, Rectangle physicalBounds) {
    }

    public static List<Monitor> query() {
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsDevice[] devices = ge.getScreenDevices();
        GraphicsDevice defaultDevice = ge.getDefaultScreenDevice();
        List<Monitor> naive = new ArrayList<>(devices.length);
        for (int i = 0; i < devices.length; i++) {
            GraphicsConfiguration config = devices[i].getDefaultConfiguration();
            AffineTransform scale = config.getDefaultTransform();
            boolean primary = devices[i].equals(defaultDevice);
            Rectangle logicalBounds = config.getBounds();
            Rectangle physical = toPhysicalBounds(logicalBounds, scale.getScaleX(), scale.getScaleY());
            naive.add(new Monitor(i, primary, logicalBounds, scale.getScaleX(), scale.getScaleY(), physical));
        }
        return applyNativeBounds(naive, WindowsMonitors.query());
    }

    /**
     * Ersetzt je Monitor die hochgerechneten physischen Bounds durch die nativ von
     * Windows abgefragten, sofern Anzahl, Größe (Toleranz {@code SIZE_TOLERANCE_PX}) und
     * Primär-Status an derselben Position übereinstimmen — sonst bleibt die Hochrechnung
     * für genau diesen Monitor bestehen. Reine Funktion, deshalb ohne Bildschirm testbar;
     * die native Abfrage selbst ({@code WindowsMonitors.query()}) bleibt nur manuell
     * prüfbar.
     */
    static List<Monitor> applyNativeBounds(List<Monitor> naive, List<WindowsMonitors.NativeMonitor> nativeMonitors) {
        if (nativeMonitors.size() != naive.size()) {
            return naive;
        }
        List<Monitor> result = new ArrayList<>(naive.size());
        for (int i = 0; i < naive.size(); i++) {
            Monitor monitor = naive.get(i);
            WindowsMonitors.NativeMonitor candidate = nativeMonitors.get(i);
            if (matches(monitor, candidate)) {
                result.add(new Monitor(monitor.index(), monitor.primary(), monitor.logicalBounds(),
                        monitor.scaleX(), monitor.scaleY(), candidate.bounds()));
            } else {
                log.warn("Native Monitor-Geometrie an Position {} passt nicht zu AWT (AWT-hochgerechnet: {}, "
                                + "nativ: {}, AWT primär: {}, nativ primär: {}) — falle für diesen Monitor auf "
                                + "die Hochrechnung zurück (docs/plan.md §6)",
                        i, monitor.physicalBounds(), candidate.bounds(), monitor.primary(), candidate.primary());
                result.add(monitor);
            }
        }
        return result;
    }

    private static boolean matches(Monitor monitor, WindowsMonitors.NativeMonitor candidate) {
        if (monitor.primary() != candidate.primary()) {
            return false;
        }
        Rectangle naivePhysical = monitor.physicalBounds();
        return Math.abs(naivePhysical.width - candidate.bounds().width) <= SIZE_TOLERANCE_PX
                && Math.abs(naivePhysical.height - candidate.bounds().height) <= SIZE_TOLERANCE_PX;
    }

    public static List<ScreenInfo> current() {
        return query().stream()
                .map(m -> new ScreenInfo(m.index(), m.primary(), m.physicalBounds().x, m.physicalBounds().y,
                        m.physicalBounds().width, m.physicalBounds().height))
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
