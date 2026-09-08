package org.repeato.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Frame;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Vorwarnfenster vor einem geplanten Start (`docs/plan.md` §13) — eigenes, immer im
 * Vordergrund liegendes Fenster mit 10s-Countdown und großem Abbrechen-Knopf. Reines Swing,
 * kein Kern-Code (Architekturregel 1), deshalb nur manuell abnehmbar.
 *
 * <p>Bewusst keine erzwungene Wiederverwendung von {@link CountdownRunner} — das aktualisiert
 * nur ein bestehendes Label für den kurzen 3-2-1-Countdown vor manueller Aufnahme/Wiedergabe.
 * Hier sind die Anforderungen andere (eigenes Fenster, immer im Vordergrund, großer Knopf),
 * die konzeptionelle Wiederverwendung aus §13 liegt im selben Timer-Ticking-Ansatz, nicht in
 * gemeinsamem Code.
 */
final class ScheduledStartWindow extends JDialog {

    private final Runnable onProceed;
    private final Runnable onCancel;
    private final Timer timer;
    private boolean finished;

    private ScheduledStartWindow(Frame owner, String macroDescription, int countdownSeconds,
                                  Runnable onProceed, Runnable onCancel) {
        super(owner, "Geplanter Start", false);
        this.onProceed = onProceed;
        this.onCancel = onCancel;

        setAlwaysOnTop(true);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cancel();
            }
        });

        JLabel messageLabel = new JLabel("Geplanter Start: " + macroDescription, SwingConstants.CENTER);
        JLabel countdownLabel = new JLabel(countdownText(countdownSeconds), SwingConstants.CENTER);
        countdownLabel.setFont(countdownLabel.getFont().deriveFont(Font.BOLD, 20f));
        JButton cancelButton = new JButton("Abbrechen");
        cancelButton.addActionListener(e -> cancel());

        JPanel panel = new JPanel(new BorderLayout(8, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        panel.add(messageLabel, BorderLayout.NORTH);
        panel.add(countdownLabel, BorderLayout.CENTER);
        panel.add(cancelButton, BorderLayout.SOUTH);
        add(panel);

        int[] remaining = {countdownSeconds};
        timer = new Timer(1000, e -> {
            remaining[0]--;
            if (remaining[0] <= 0) {
                proceed();
            } else {
                countdownLabel.setText(countdownText(remaining[0]));
            }
        });

        pack();
        setLocationRelativeTo(owner);
    }

    private static String countdownText(int secondsLeft) {
        return "Start in " + secondsLeft + " s …";
    }

    /** Zeigt das Fenster und startet den Countdown. */
    static ScheduledStartWindow show(Frame owner, String macroDescription, int countdownSeconds,
                                      Runnable onProceed, Runnable onCancel) {
        ScheduledStartWindow window = new ScheduledStartWindow(owner, macroDescription, countdownSeconds, onProceed, onCancel);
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
