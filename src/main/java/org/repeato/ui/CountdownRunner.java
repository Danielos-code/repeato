package org.repeato.ui;

import javax.swing.JLabel;
import javax.swing.Timer;
import java.util.function.BooleanSupplier;

/**
 * Kurzer Countdown (3-2-1) vor Aufnahme und manueller Wiedergabe (`docs/plan.md` §9) — reines
 * Swing, kein Kern-Code (Architekturregel 1). Die längere, explizit abbrechbare Variante für
 * den Zeitplan-Start ist §13/S8; hier reicht ein einfacher, über {@code cancelled} prüfbarer
 * Abbruch (z. B. per Stop-Knopf).
 */
final class CountdownRunner {

    private CountdownRunner() {
    }

    static void run(JLabel statusLabel, int seconds, BooleanSupplier cancelled, Runnable onFinish, Runnable onCancel) {
        int[] remaining = {seconds};
        statusLabel.setText("Start in " + remaining[0] + " …");
        Timer timer = new Timer(1000, null);
        timer.addActionListener(e -> {
            if (cancelled.getAsBoolean()) {
                timer.stop();
                statusLabel.setText("Abgebrochen");
                onCancel.run();
                return;
            }
            remaining[0]--;
            if (remaining[0] <= 0) {
                timer.stop();
                onFinish.run();
            } else {
                statusLabel.setText("Start in " + remaining[0] + " …");
            }
        });
        timer.setInitialDelay(1000);
        timer.start();
    }
}
