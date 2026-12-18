package org.repeato.store;

import org.repeato.model.Macro;

import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

/**
 * Ein aus dem {@link Store} geladenes Makro zusammen mit seinem relativen Pfad und dem
 * Änderungszeitpunkt der Datei zum Ladezeitpunkt — Grundlage für die Erkennung externer
 * Änderungen beim Speichern (`docs/plan.md` §14, "Externe Änderungen").
 */
public record LoadedMacro(Path relativePath, Macro macro, FileTime lastModified) {

    /**
     * Derselbe Stand unter neuem Pfad — nach {@link Store#rename}/{@link Store#move} eines im Editor
     * offenen Makros. Makro-Objekt (samt ungespeicherter Editor-Änderungen) und Zeitstempel bleiben:
     * {@code Files.move} erhält den Änderungszeitpunkt, ein späteres Speichern meldet also keinen Konflikt.
     */
    public LoadedMacro relocatedTo(Path newRelativePath) {
        return new LoadedMacro(newRelativePath, macro, lastModified);
    }
}
