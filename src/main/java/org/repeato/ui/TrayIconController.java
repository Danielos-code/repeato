package org.repeato.ui;

import org.repeato.ui.theme.RepeatoTheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.AWTException;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.util.Optional;

/**
 * Tray-Icon mit Zustandsfarbe (`docs/plan.md` §14) — bleibt beim Schließen des Fensters
 * bestehen, damit Hotkeys (S5) und Zeitplan (S8) weiterlaufen können.
 */
public final class TrayIconController {

    private static final Logger log = LoggerFactory.getLogger(TrayIconController.class);

    public enum State {
        /** Kein Äquivalent anderswo in der App — bewusst ein eigenes neutrales Grau. */
        IDLE(new Color(120, 120, 120)),
        RECORDING(RepeatoTheme.RECORD_DOT),
        PLAYING(RepeatoTheme.PLAYING);

        private final Color color;

        State(Color color) {
            this.color = color;
        }
    }

    private final TrayIcon trayIcon;

    private TrayIconController(TrayIcon trayIcon) {
        this.trayIcon = trayIcon;
    }

    /**
     * Liefert leer, wenn die Plattform/Desktop-Umgebung kein Tray anbietet (z. B. manche
     * Linux-Setups ohne Tray-Extension). {@code onOpen} entscheidet, was „Öffnen" bedeutet —
     * seit S-UI6 je nach Kompakt-Modus Vollfenster oder Kompakt-Karte
     * ({@code MainFrame#openPrimaryWindow()}), deshalb kein direkter {@code Frame}-Zugriff mehr
     * hier.
     */
    public static Optional<TrayIconController> install(Runnable onOpen, Runnable onExit) {
        if (!SystemTray.isSupported()) {
            log.warn("Kein SystemTray verfügbar — Fenster schließen beendet die App direkt");
            return Optional.empty();
        }
        SystemTray tray = SystemTray.getSystemTray();

        PopupMenu menu = new PopupMenu();
        MenuItem open = new MenuItem("Öffnen");
        open.addActionListener(e -> onOpen.run());
        MenuItem exit = new MenuItem("Beenden");
        menu.add(open);
        menu.addSeparator();
        menu.add(exit);

        TrayIcon icon = new TrayIcon(iconImage(State.IDLE), "Repeato", menu);
        icon.setImageAutoSize(true);
        icon.addActionListener(e -> onOpen.run());

        try {
            tray.add(icon);
        } catch (AWTException e) {
            log.warn("Tray-Icon ließ sich nicht anlegen", e);
            return Optional.empty();
        }

        exit.addActionListener(e -> {
            tray.remove(icon);
            onExit.run();
        });

        return Optional.of(new TrayIconController(icon));
    }

    public void setState(State state) {
        trayIcon.setImage(iconImage(state));
    }

    private static Image iconImage(State state) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(state.color);
        g.fillOval(1, 1, 14, 14);
        g.dispose();
        return image;
    }
}
