package org.repeato.ui.widgets;

import org.repeato.ui.theme.RepeatoTheme;

import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * iOS-artiger Pillen-Schalter (Mockup-Durchgang `docs/plan.md` §26) — FlatLaf/Swing bringen
 * kein solches Widget mit. Drop-in-Ersatz für {@code JCheckBox} an Stellen, an denen nur
 * an/aus geschaltet wird: erbt {@link JToggleButton#isSelected()}/{@code setSelected}/
 * {@code addActionListener}, hat aber keinen eigenen Text — Beschriftung kommt aus einem
 * danebenstehenden {@code JLabel}, wie im Mockup.
 */
public class ToggleSwitch extends JToggleButton {

    private static final int WIDTH = 30;
    private static final int HEIGHT = 18;
    private static final int INSET = 2;

    public ToggleSwitch() {
        this(false);
    }

    public ToggleSwitch(boolean selected) {
        super();
        setSelected(selected);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setHorizontalAlignment(SwingConstants.CENTER);
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(WIDTH, HEIGHT);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            Color track = isSelected() ? currentAccent() : RepeatoTheme.toggleTrackOff();
            g2.setColor(track);
            g2.fillRoundRect(0, 0, w, h, h, h);

            int knobSize = h - 2 * INSET;
            int knobX = isSelected() ? w - INSET - knobSize : INSET;
            g2.setColor(Color.WHITE);
            g2.fillOval(knobX, INSET, knobSize, knobSize);
        } finally {
            g2.dispose();
        }
    }

    /** Fällt auf die statische Akzentfarbe zurück, falls kein Theme-Override gesetzt ist. */
    private Color currentAccent() {
        Object accent = javax.swing.UIManager.get("Component.accentColor");
        return accent instanceof Color color ? color : RepeatoTheme.ACCENT;
    }
}
