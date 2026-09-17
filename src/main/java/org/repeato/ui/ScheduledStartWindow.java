package org.repeato.ui;

import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.CardPanel;
import org.repeato.ui.widgets.DotIndicator;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Vorwarnfenster vor einem geplanten Start (`docs/plan.md` §13) — eigenes, immer im
 * Vordergrund liegendes Fenster mit Countdown, Fortschrittsbalken und der Möglichkeit,
 * abzubrechen oder sofort zu starten (Mockup 1d rechts, §26).
 *
 * <p>Bewusst keine erzwungene Wiederverwendung von {@link CountdownOverlay} — das ist die
 * dunkle 3-2-1-Karte für den unmittelbar bevorstehenden manuellen Start. Hier sind die
 * Anforderungen andere (heller Info-Charakter, längerer Countdown, Zeitplan-Angabe, zwei
 * Aktionen), die konzeptionelle Gemeinsamkeit liegt im Timer-Ticking, nicht im Aufbau.
 */
final class ScheduledStartWindow extends JDialog {

    private static final int MIN_WIDTH_PX = 290;
    /** Breite des Textblocks — der HTML-Umbruch und der Fortschrittsbalken müssen zusammenpassen. */
    private static final int CONTENT_WIDTH_PX = 250;
    private static final int PROGRESS_HEIGHT_PX = 4;
    private static final int TICK_MS = 1000;

    private final Runnable onProceed;
    private final Runnable onCancel;
    private final Timer timer;
    private boolean finished;

    private ScheduledStartWindow(Frame owner, String macroName, String scheduleText, int countdownSeconds,
                                  Runnable onProceed, Runnable onCancel) {
        super(owner, "Geplanter Start", false);
        this.onProceed = onProceed;
        this.onCancel = onCancel;

        setUndecorated(true);
        setAlwaysOnTop(true);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cancel();
            }
        });
        OverlayWindows.makeRounded(this);

        JLabel caption = new JLabel("GEPLANTER LAUF");
        caption.setForeground(RepeatoTheme.textMuted());
        caption.setFont(caption.getFont().deriveFont(Font.PLAIN, 11f));

        JPanel captionRow = new JPanel();
        captionRow.setOpaque(false);
        captionRow.setLayout(new BoxLayout(captionRow, BoxLayout.X_AXIS));
        captionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        captionRow.add(new DotIndicator(RepeatoTheme.ACCENT, 8));
        captionRow.add(Box.createHorizontalStrut(9));
        captionRow.add(caption);
        captionRow.add(Box.createHorizontalGlue());

        JLabel nameLabel = new JLabel(macroName);
        nameLabel.setForeground(RepeatoTheme.textPrimary());
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, RepeatoTheme.SUBHEAD_SIZE));
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel remainingLabel = remainingLabel(countdownSeconds, scheduleText);
        remainingLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JProgressBar progress = new JProgressBar(0, Math.max(1, countdownSeconds));
        progress.setValue(0);
        progress.setPreferredSize(new Dimension(CONTENT_WIDTH_PX, PROGRESS_HEIGHT_PX));
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, PROGRESS_HEIGHT_PX));
        progress.setBorderPainted(false);
        progress.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
        body.add(captionRow);
        body.add(Box.createVerticalStrut(10));
        body.add(nameLabel);
        body.add(Box.createVerticalStrut(10));
        body.add(remainingLabel);
        body.add(Box.createVerticalStrut(12));
        body.add(progress);

        JButton cancelButton = footerButton("Abbrechen", RepeatoTheme.textSecondary(), false);
        cancelButton.addActionListener(e -> cancel());
        JButton startNowButton = footerButton("Jetzt starten", RepeatoTheme.ACCENT, true);
        startNowButton.addActionListener(e -> proceed());

        Color divider = RepeatoTheme.divider();
        JPanel footer = new JPanel(new GridLayout(1, 2));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, divider));
        footer.add(cancelButton);
        footer.add(startNowButton);

        CardPanel card = new CardPanel(new BorderLayout(), RepeatoTheme.surface(), divider,
                RepeatoTheme.RADIUS_CARD);
        card.add(body, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        setContentPane(card);

        pack();
        setSize(Math.max(getWidth(), MIN_WIDTH_PX), getHeight());
        OverlayWindows.placeCenter(this);

        int[] remaining = {countdownSeconds};
        timer = new Timer(TICK_MS, e -> {
            remaining[0]--;
            progress.setValue(countdownSeconds - remaining[0]);
            if (remaining[0] <= 0) {
                proceed();
            } else {
                remainingLabel.setText(remainingText(remaining[0], scheduleText));
            }
        });
    }

    private static JLabel remainingLabel(int secondsLeft, String scheduleText) {
        JLabel label = new JLabel(remainingText(secondsLeft, scheduleText));
        label.setForeground(RepeatoTheme.textTertiary());
        label.setFont(label.getFont().deriveFont(Font.PLAIN, 12.5f));
        return label;
    }

    /** HTML nur für den Umbruch und die Monospace-Zeitangabe — dieselbe Technik wie in der Kopfzeile des Hauptfensters. */
    private static String remainingText(int secondsLeft, String scheduleText) {
        String time = "<span style='font-family:" + RepeatoTheme.MONOSPACE_FONT + "'>"
                + DurationText.mmss(secondsLeft * 1000L) + "</span>";
        String schedule = scheduleText == null || scheduleText.isBlank() ? "" : " — Zeitplan: " + scheduleText + ".";
        return "<html><div style='width:" + CONTENT_WIDTH_PX + "px'>startet automatisch in "
                + time + schedule + "</div></html>";
    }

    private static JButton footerButton(String text, Color foreground, boolean bold) {
        JButton button = new JButton(text);
        button.setForeground(foreground);
        button.setFont(button.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, 12.5f));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(11, 11, 11, 11));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** Zeigt das Fenster und startet den Countdown. */
    static ScheduledStartWindow show(Frame owner, String macroName, String scheduleText, int countdownSeconds,
                                      Runnable onProceed, Runnable onCancel) {
        ScheduledStartWindow window = new ScheduledStartWindow(owner, macroName, scheduleText, countdownSeconds,
                onProceed, onCancel);
        window.setVisible(true);
        window.timer.start();
        return window;
    }

    /** Von außen aufrufbar — z. B. wenn der `Pause`-Hotkey (Not-Aus) während des Countdowns greift. */
    void cancel() {
        finish(onCancel);
    }

    private void proceed() {
        finish(onProceed);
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
