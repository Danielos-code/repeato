package org.repeato.ui.widgets;

import org.repeato.ui.theme.RepeatoTheme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.LayoutManager;

/**
 * Abgerundete, gefüllte Fläche als Grundplatte der schwebenden Fenster (Aufnahme-Leiste,
 * Countdown-Karte, Vorwarnfenster — Mockups 1c/1d, `docs/plan.md` §26). Die Rundung muss
 * selbst gezeichnet werden, weil die Fenster undekoriert sind und FlatLaf hier keinen
 * Hintergrund beisteuert.
 */
public class CardPanel extends JPanel {

    private final Color fill;
    private final Color borderColor;
    private final int radius;

    public CardPanel(LayoutManager layout, Color fill) {
        this(layout, fill, null, RepeatoTheme.RADIUS_CARD);
    }

    public CardPanel(LayoutManager layout, Color fill, Color borderColor, int radius) {
        super(layout);
        this.fill = fill;
        this.borderColor = borderColor;
        this.radius = radius;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Paints.antialiased(g, g2 -> {
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
        });
        super.paintComponent(g);
    }
}
