package org.repeato.ui.widgets;

import org.repeato.ui.theme.RepeatoTheme;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;

/**
 * Kleine, farbig hinterlegte Pille für Kategorie-Zähler, den DRY-RUN-Hinweis und den
 * „verwaist"-Status in der Zeitplan-Tabelle (Mockups 1a/1b/1e, `docs/plan.md` §26).
 */
public class Badge extends JLabel {

    private static final int PAD_X = 7;
    private static final int PAD_Y = 3;

    private final Color background;

    public Badge(String text, Color background, Color foreground) {
        super(text);
        this.background = background;
        setForeground(foreground);
        setHorizontalAlignment(SwingConstants.CENTER);
        setFont(getFont().deriveFont(Font.BOLD, 10.5f));
        setOpaque(false);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(PAD_Y, PAD_X, PAD_Y, PAD_X));
    }

    /** Neutrale Zähler-Pille wie die Kategorie-Zähler im Baum. */
    public static Badge counter(int count) {
        return new Badge(String.valueOf(count), RepeatoTheme.fillSubtle(), RepeatoTheme.textMuted());
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension base = super.getPreferredSize();
        return new Dimension(Math.max(base.width, base.height), base.height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Paints.antialiased(g, g2 -> {
            g2.setColor(background);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), RepeatoTheme.RADIUS_BADGE, RepeatoTheme.RADIUS_BADGE);
        });
        super.paintComponent(g);
    }
}
