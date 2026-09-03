package org.repeato.store;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Wird beim Speichern geworfen, wenn sich die Makrodatei seit dem Laden extern geändert hat
 * (`docs/plan.md` §14, "Externe Änderungen") — z. B. durch Bearbeitung im Texteditor.
 */
public class ExternalChangeException extends IOException {

    private final Path relativePath;

    public ExternalChangeException(Path relativePath) {
        super("Makrodatei wurde extern geändert: " + relativePath);
        this.relativePath = relativePath;
    }

    public Path relativePath() {
        return relativePath;
    }
}
