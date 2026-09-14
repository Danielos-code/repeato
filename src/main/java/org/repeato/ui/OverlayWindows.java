package org.repeato.ui;

import java.awt.Color;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.IllegalComponentStateException;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;

/**
 * Gemeinsame Kniffe der schwebenden Fenster aus S-UI3 (Aufnahme-Leiste, Countdown-Karte,
 * Vorwarnfenster; Mockups 1c/1d): abgerundete Ecken über Fenster-Transparenz und Platzierung
 * auf dem Primärmonitor. Reine Fensterverwaltung, deshalb hier gebündelt statt dreifach.
 */
final class OverlayWindows {

    private OverlayWindows() {
    }

    /**
     * Macht den Fensterhintergrund durchsichtig, damit die abgerundete Karte darin nicht in
     * einem rechteckigen Kasten sitzt. Nicht jede Grafikumgebung kann das (`docs/plan.md` §2:
     * X11-Setups ohne Compositor); dann bleibt die Karte eben rechteckig — das ist besser, als
     * das Fenster gar nicht zu zeigen.
     */
    static void makeRounded(Window window) {
        GraphicsDevice device = window.getGraphicsConfiguration() != null
                ? window.getGraphicsConfiguration().getDevice()
                : GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        if (!device.isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT)) {
            return;
        }
        try {
            window.setBackground(new Color(0, 0, 0, 0));
        } catch (IllegalComponentStateException | UnsupportedOperationException e) {
            // Fenster bereits sichtbar oder Treiber verweigert die Transparenz — rechteckig ist ok.
        }
    }

    /** Horizontal zentriert am oberen Rand der Arbeitsfläche des Primärmonitors. */
    static void placeTopCenter(Window window, int marginTop) {
        Rectangle area = primaryWorkArea();
        window.setLocation(area.x + (area.width - window.getWidth()) / 2, area.y + marginTop);
    }

    /** Mittig auf der Arbeitsfläche des Primärmonitors. */
    static void placeCenter(Window window) {
        Rectangle area = primaryWorkArea();
        window.setLocation(area.x + (area.width - window.getWidth()) / 2,
                area.y + (area.height - window.getHeight()) / 2);
    }

    /**
     * Arbeitsfläche des Primärmonitors — also ohne Taskleiste. Bewusst nicht
     * {@code setLocationRelativeTo(owner)}: Das Hauptfenster kann im Tray liegen oder auf einem
     * zweiten Monitor stehen, die Overlays gehören aber dorthin, wo der Nutzer gerade arbeitet.
     */
    private static Rectangle primaryWorkArea() {
        GraphicsConfiguration config = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDefaultConfiguration();
        Rectangle bounds = config.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(config);
        return new Rectangle(bounds.x + insets.left, bounds.y + insets.top,
                bounds.width - insets.left - insets.right, bounds.height - insets.top - insets.bottom);
    }
}
