package org.repeato.ui;

import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.CardPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;

/**
 * Schwebende Karte für den Kompakt-Modus (S-UI6, `docs/plan.md` §26, Mockup 1g) — ersetzt das
 * Vollfenster komplett, statt es nur zu schrumpfen (vierte Ausnahme zu §26 Punkt 1, mit dem
 * Nutzer für diese Slice geklärt: „natives Fensterrahmen bleibt" galt bisher nur fürs
 * Hauptfenster).
 *
 * <p>Anders als die S-UI3-Overlays ({@link RecordingBar}, {@link CountdownOverlay}), die über
 * fremden Anwendungen schweben und deshalb bewusst theme-unabhängig immer dunkel sind, ersetzt
 * diese Karte die primäre App-Oberfläche — sie folgt deshalb dem aktuellen App-Theme über
 * {@link RepeatoTheme#surface()}/{@link RepeatoTheme#textPrimary()} statt der fixen
 * {@code OVERLAY_*}-Palette.
 *
 * <p>Aufnahme/Wiedergabe/Stopp sind die echten Werkzeugleisten-Buttons aus {@code MainFrame},
 * hierher umgehängt statt neu gebaut — ein einziger Satz Button-Instanzen, keine doppelte
 * Enable/Disable-Buchführung.
 *
 * <p>Wie {@link RecordingBar} bewusst nicht fokussierbar: Die Karte schwebt immer im
 * Vordergrund über welcher Anwendung auch immer der Nutzer gerade arbeitet und darf ihr nicht
 * den Tastaturfokus wegnehmen — Mausklicks auf die Buttons funktionieren trotzdem.
 */
final class CompactBar extends JWindow {

    private static final int MARGIN_TOP_PX = 24;
    private static final int MIN_WIDTH_PX = 260;

    private CompactBar(String macroLabel, String repeatSummary, JButton recordButton, JButton playButton,
                        JButton stopButton, Runnable onExpand) {
        setAlwaysOnTop(true);
        setFocusableWindowState(false);
        OverlayWindows.makeRounded(this);

        JLabel title = new JLabel("Repeato — Kompakt");
        title.setForeground(RepeatoTheme.textPrimary());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 12f));

        JButton expand = new JButton("⤢");
        expand.setForeground(RepeatoTheme.textSecondary());
        expand.setFont(expand.getFont().deriveFont(Font.PLAIN, 13f));
        expand.setContentAreaFilled(false);
        expand.setBorderPainted(false);
        expand.setFocusPainted(false);
        expand.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Tooltips.attach(HelpTexts.COMPACT_EXPAND, expand);
        expand.addActionListener(e -> onExpand.run());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(expand, BorderLayout.EAST);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, RepeatoTheme.divider()),
                BorderFactory.createEmptyBorder(6, 12, 6, 6)));
        makeDraggable(header);
        makeDraggable(title);

        JLabel macro = new JLabel(macroLabel);
        macro.setForeground(RepeatoTheme.textPrimary());
        macro.setFont(macro.getFont().deriveFont(Font.PLAIN, 12.5f));
        macro.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.add(recordButton);
        actions.add(playButton);
        actions.add(stopButton);

        JLabel status = new JLabel(repeatSummary);
        status.setForeground(RepeatoTheme.textFaint());
        status.setFont(RepeatoTheme.monospace(11));
        status.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(12, 14, 14, 14));
        body.add(macro);
        body.add(Box.createVerticalStrut(10));
        body.add(actions);
        body.add(Box.createVerticalStrut(10));
        body.add(status);

        CardPanel card = new CardPanel(new BorderLayout(), RepeatoTheme.surface(), RepeatoTheme.divider(),
                RepeatoTheme.RADIUS_CARD);
        card.add(header, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        setContentPane(card);

        pack();
        setSize(new Dimension(Math.max(getWidth(), MIN_WIDTH_PX), getHeight()));
        OverlayWindows.placeTopCenter(this, MARGIN_TOP_PX);
    }

    /**
     * Verschieben per Ziehen an der Kopfzeile — als undekoriertes Fenster hat die Karte sonst
     * keinen Weg dafür (anders als das native Hauptfenster, das über die OS-Titelleiste
     * verschiebbar bleibt).
     */
    private void makeDraggable(Component handle) {
        Point[] dragOrigin = new Point[1];
        handle.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragOrigin[0] = e.getPoint();
            }
        });
        handle.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                Point current = getLocation();
                setLocation(current.x + e.getX() - dragOrigin[0].x, current.y + e.getY() - dragOrigin[0].y);
            }
        });
    }

    static CompactBar show(String macroLabel, String repeatSummary, JButton recordButton, JButton playButton,
                            JButton stopButton, Runnable onExpand) {
        CompactBar bar = new CompactBar(macroLabel, repeatSummary, recordButton, playButton, stopButton, onExpand);
        bar.setVisible(true);
        return bar;
    }

    /** Schließt die Karte — die drei Buttons müssen vorher vom Aufrufer zurückgehängt sein. */
    void close() {
        setVisible(false);
        dispose();
    }
}
