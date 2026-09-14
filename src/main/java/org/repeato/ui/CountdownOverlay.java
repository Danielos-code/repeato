package org.repeato.ui;

import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.CardPanel;
import org.repeato.ui.widgets.PillButton;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Frame;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.function.BooleanSupplier;

/**
 * Kurzer Countdown (3-2-1) vor Aufnahme und manueller Wiedergabe (`docs/plan.md` §9) als
 * eigenes, schwebendes Fenster (Mockup 1d links, §26) — vorher lief er als Text in der
 * Statuszeile des Hauptfensters und war damit unsichtbar, sobald dort nicht der Fokus lag.
 *
 * <p>Die Abbruch-Semantik des vorherigen {@code CountdownRunner} bleibt erhalten: Pro Tick
 * wird {@code cancelled} abgefragt, damit der Not-Aus-Hotkey und der Stopp-Knopf den Countdown
 * weiterhin beenden. Neu sind {@code Esc} und der Abbrechen-Knopf.
 *
 * <p>Reines Swing (Architekturregel 1), nur manuell abnehmbar.
 */
final class CountdownOverlay extends JDialog {

    private static final int MIN_WIDTH_PX = 250;
    private static final int CAPTION_FONT_SIZE = 11;
    private static final int TICK_MS = 1000;

    private final Timer timer;
    private final Runnable onCancel;
    private boolean finished;

    private CountdownOverlay(Frame owner, String title, String subtitle, int seconds,
                             BooleanSupplier cancelled, Runnable onFinish, Runnable onCancel) {
        super(owner, false);
        this.onCancel = onCancel;

        setUndecorated(true);
        setAlwaysOnTop(true);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        OverlayWindows.makeRounded(this);

        JLabel caption = centeredLabel("START IN", RepeatoTheme.OVERLAY_TEXT_FAINT,
                RepeatoTheme.monospace(CAPTION_FONT_SIZE));
        JLabel number = centeredLabel(String.valueOf(seconds), RepeatoTheme.OVERLAY_TEXT, labelFont(72f));
        JLabel what = centeredLabel(title, RepeatoTheme.OVERLAY_TEXT_SECONDARY, labelFont(13f));
        JLabel details = centeredLabel(subtitle, RepeatoTheme.OVERLAY_TEXT_FAINT,
                RepeatoTheme.monospace(CAPTION_FONT_SIZE));

        PillButton cancelButton = PillButton.subtle("Abbrechen (Esc)");
        cancelButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        cancelButton.addActionListener(e -> cancel());

        CardPanel card = new CardPanel(null, RepeatoTheme.OVERLAY_BG);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(26, 22, 26, 22));
        card.add(caption);
        card.add(Box.createVerticalStrut(14));
        card.add(number);
        card.add(Box.createVerticalStrut(14));
        card.add(what);
        card.add(Box.createVerticalStrut(4));
        card.add(details);
        card.add(Box.createVerticalStrut(18));
        card.add(cancelButton);
        setContentPane(card);

        card.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "abbrechen");
        card.getActionMap().put("abbrechen", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cancel();
            }
        });

        pack();
        setSize(Math.max(getWidth(), MIN_WIDTH_PX), getHeight());
        OverlayWindows.placeCenter(this);

        int[] remaining = {seconds};
        timer = new Timer(TICK_MS, e -> {
            if (cancelled.getAsBoolean()) {
                cancel();
                return;
            }
            remaining[0]--;
            if (remaining[0] <= 0) {
                finish(onFinish);
            } else {
                number.setText(String.valueOf(remaining[0]));
            }
        });
        // Countdown-Dauer 0 ist in den Einstellungen erlaubt (`docs/plan.md` §15) und soll dann
        // nicht trotzdem eine Sekunde warten.
        timer.setInitialDelay(seconds > 0 ? TICK_MS : 0);
    }

    private static JLabel centeredLabel(String text, Color color, Font font) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(color);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        label.setFont(font);
        return label;
    }

    /**
     * Die Schriftart des Themes in der gewünschten Größe. Der Rückfall ist nur Vorsicht: ohne
     * gesetztes Look-and-Feel gibt {@code UIManager} hier {@code null} zurück, und ein fehlender
     * Schriftschnitt darf die Karte nicht am Erscheinen hindern.
     */
    private static Font labelFont(float size) {
        Font base = UIManager.getFont("Label.font");
        return base != null
                ? base.deriveFont(Font.PLAIN, size)
                : new Font(Font.SANS_SERIF, Font.PLAIN, Math.round(size));
    }

    /** Zeigt das Overlay und startet den Countdown. */
    static CountdownOverlay show(Frame owner, String title, String subtitle, int seconds,
                                 BooleanSupplier cancelled, Runnable onFinish, Runnable onCancel) {
        CountdownOverlay overlay = new CountdownOverlay(owner, title, subtitle, seconds, cancelled, onFinish, onCancel);
        overlay.setVisible(true);
        overlay.timer.start();
        return overlay;
    }

    /** Von außen aufrufbar — Not-Aus-Hotkey und Stopp-Knopf brechen den Countdown sofort ab. */
    void cancel() {
        finish(onCancel);
    }

    private void finish(Runnable action) {
        if (finished) {
            return;
        }
        finished = true;
        timer.stop();
        setVisible(false);
        dispose();
        action.run();
    }
}
