package org.repeato.ui;

import org.slf4j.Logger;

import javax.swing.JOptionPane;
import java.awt.Component;

/**
 * Meldeweg „Log und Dialog“ (`docs/VISION.md`, „Dem Nutzer melden“, `docs/plan.md` §44) für
 * Hauptfenster und Zeitplan-Dialoge. Der Logger kommt vom Aufrufer, damit im Log die Klasse steht,
 * in der der Fehler auftrat.
 */
final class ErrorDialog {

    private ErrorDialog() {
    }

    static void show(Component parent, Logger log, String prefix, Exception e) {
        String text = ErrorText.describe(prefix, e);
        log.warn("{}", text, e);
        JOptionPane.showMessageDialog(parent, text, "Fehler", JOptionPane.ERROR_MESSAGE);
    }
}
