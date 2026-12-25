package org.repeato.ui;

import java.util.concurrent.ExecutionException;

/**
 * Fehlertext für Dialog und Statuszeile (`docs/plan.md` §44). Packt die {@link ExecutionException}
 * eines {@code SwingWorker} aus und ersetzt eine fehlende Nachricht durch den Klassennamen, damit
 * nie „Fehler: null“ erscheint.
 */
public final class ErrorText {

    private ErrorText() {
    }

    public static String describe(String prefix, Throwable e) {
        Throwable shown = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
        String message = shown.getMessage();
        return prefix + (message == null || message.isBlank() ? shown.getClass().getSimpleName() : message);
    }
}
