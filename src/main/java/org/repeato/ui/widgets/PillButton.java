package org.repeato.ui.widgets;

import org.repeato.ui.theme.RepeatoTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;

/**
 * Flacher, abgerundeter Knopf für die dunklen Overlays (Mockups 1c/1d, `docs/plan.md` §26).
 * FlatLafs {@code JButton} bringt hier nichts Passendes mit: Auf dunklem, selbst gezeichnetem
 * Grund braucht es entweder eine weiße Fläche ({@link #primary}) oder eine nur leicht
 * aufgehellte ({@link #subtle}) — beides ohne Rahmen und ohne Fokusring.
 */
public class PillButton extends JButton {

    private final Color fill;
    private final Color hoverFill;

    private PillButton(String text, Color fill, Color hoverFill, Color foreground, int style) {
        super(text);
        this.fill = fill;
        this.hoverFill = hoverFill;
        setForeground(foreground);
        setFont(getFont().deriveFont(style, 12.5f));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
    }

    /** Weiße Fläche mit dunkler Schrift — die eine Hauptaktion je Overlay. */
    public static PillButton primary(String text) {
        return new PillButton(text, Color.WHITE, new Color(235, 235, 235), RepeatoTheme.OVERLAY_BG, Font.BOLD);
    }

    /** Leicht aufgehellte Fläche mit weißer Schrift — Nebenaktionen. */
    public static PillButton subtle(String text) {
        return new PillButton(text, RepeatoTheme.OVERLAY_FILL_SUBTLE, new Color(255, 255, 255, 56),
                RepeatoTheme.OVERLAY_TEXT, Font.PLAIN);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Paints.antialiased(g, g2 -> {
            g2.setColor(getModel().isRollover() ? hoverFill : fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), RepeatoTheme.RADIUS_INPUT, RepeatoTheme.RADIUS_INPUT);
        });
        super.paintComponent(g);
    }
}
