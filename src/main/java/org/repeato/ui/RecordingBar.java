package org.repeato.ui;

import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.CardPanel;
import org.repeato.ui.widgets.DotIndicator;
import org.repeato.ui.widgets.PillButton;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Schwebende Leiste während der Aufnahme (Mockup 1c, `docs/plan.md` §26) — zeigt über allen
 * Fenstern an, dass aufgezeichnet wird, wie lange schon, und bietet Stoppen und Verwerfen an.
 * Vorher stand das nur in der Statuszeile des Hauptfensters und war damit genau dann unsichtbar,
 * wenn es gebraucht wird: sobald der Fokus in der aufgezeichneten Anwendung liegt.
 *
 * <p>Das Fenster ist bewusst <b>nicht fokussierbar</b> — es darf der aufgezeichneten Anwendung
 * den Tastaturfokus nicht wegnehmen, sonst landen Tastendrücke im falschen Fenster. Mausklicks
 * erreichen die Knöpfe trotzdem.
 *
 * <p>Reines Swing (Architekturregel 1), nur manuell abnehmbar. Die beiden formatierenden
 * Bausteine ({@link DurationText}, {@code HotkeyText.display}) sind eigenständig getestet.
 *
 * <p><b>Bekannte Grenze:</b> Klicks auf diese Leiste landen in der laufenden Aufnahme — der
 * globale Hook sieht sie wie jeden anderen Klick (gilt genauso für den Stopp-Knopf in der
 * Werkzeugleiste). Sauber ist weiterhin nur der Hotkey; die Selbstfilterung aus `docs/plan.md`
 * §8 deckt nur Tasten ab.
 */
final class RecordingBar extends JWindow {

    private static final int MARGIN_TOP_PX = 24;
    private static final int MIN_WIDTH_PX = 420;
    private static final int TICK_MS = 500;
    private static final int HINT_FONT_SIZE = 11;

    private final JLabel elapsedLabel = new JLabel(DurationText.mmss(0));
    private final Timer timer;
    private final long startedAtMillis = System.currentTimeMillis();

    private RecordingBar(String stopHotkeyText, Runnable onStop, Runnable onDiscard) {
        setAlwaysOnTop(true);
        setFocusableWindowState(false);
        OverlayWindows.makeRounded(this);

        JLabel title = new JLabel("Aufnahme läuft");
        title.setForeground(RepeatoTheme.OVERLAY_TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 13.5f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        elapsedLabel.setForeground(RepeatoTheme.OVERLAY_TEXT_SECONDARY);
        elapsedLabel.setFont(RepeatoTheme.monospace(HINT_FONT_SIZE));
        elapsedLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(title);
        texts.add(Box.createVerticalStrut(3));
        texts.add(elapsedLabel);

        PillButton discard = PillButton.subtle("Verwerfen");
        discard.addActionListener(e -> onDiscard.run());
        PillButton stop = PillButton.primary("Stoppen");
        stop.addActionListener(e -> onStop.run());

        JLabel hotkeyHint = new JLabel(stopHotkeyText);
        hotkeyHint.setForeground(RepeatoTheme.OVERLAY_TEXT_FAINT);
        hotkeyHint.setFont(RepeatoTheme.monospace(HINT_FONT_SIZE));

        CardPanel card = new CardPanel(null, RepeatoTheme.OVERLAY_BG);
        card.setLayout(new BoxLayout(card, BoxLayout.X_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        card.add(new DotIndicator(RepeatoTheme.RECORD_DOT, 11));
        card.add(Box.createHorizontalStrut(16));
        card.add(texts);
        card.add(Box.createHorizontalStrut(24));
        card.add(Box.createHorizontalGlue());
        card.add(discard);
        card.add(Box.createHorizontalStrut(9));
        card.add(stop);
        card.add(Box.createHorizontalStrut(16));
        card.add(hotkeyHint);
        setContentPane(card);

        pack();
        setSize(new Dimension(Math.max(getWidth(), MIN_WIDTH_PX), getHeight()));
        OverlayWindows.placeTopCenter(this, MARGIN_TOP_PX);

        timer = new Timer(TICK_MS, e -> elapsedLabel.setText(DurationText.mmss(System.currentTimeMillis() - startedAtMillis)));
    }

    /** Zeigt die Leiste und startet die Laufzeitanzeige. */
    static RecordingBar show(String stopHotkeyText, Runnable onStop, Runnable onDiscard) {
        RecordingBar bar = new RecordingBar(stopHotkeyText, onStop, onDiscard);
        bar.setVisible(true);
        bar.timer.start();
        return bar;
    }

    /** Schließt die Leiste — mehrfach aufrufbar, damit Stopp-Knopf und Not-Aus sich nicht abstimmen müssen. */
    void close() {
        timer.stop();
        setVisible(false);
        dispose();
    }
}
