package org.repeato.ui.widgets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;

/**
 * Flächen- und rahmenloser Textknopf für Sekundäraktionen in Dialog-Fußzeilen (z. B.
 * „Löschen", „Duplizieren") — Gegenstück zu den ausgefüllten Haupt-Buttons mit
 * FlatLaf-Akzentfarbe. Vorher identischer privater Code in {@code ActionEditDialog} und
 * {@code ScheduleDialog} (S-UI8-Fund).
 */
public final class LinkButton extends JButton {

    private LinkButton(String text, Color foreground) {
        super(text);
        setForeground(foreground);
        setFont(getFont().deriveFont(Font.PLAIN, 12.5f));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public static LinkButton of(String text, Color foreground) {
        return new LinkButton(text, foreground);
    }
}
