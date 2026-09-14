package org.repeato.ui.widgets;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;

/** Farbiger Punkt als Zustandsanzeige — roter Aufnahmepunkt (1c), blauer Zeitplan-Punkt (1d). */
public class DotIndicator extends JComponent {

    private final Color color;

    public DotIndicator(Color color, int diameter) {
        this.color = color;
        Dimension size = new Dimension(diameter, diameter);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Paints.antialiased(g, g2 -> {
            g2.setColor(color);
            g2.fillOval(0, 0, getWidth(), getHeight());
        });
    }
}
