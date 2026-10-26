package org.repeato.store;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Papierkorb des Betriebssystems (`docs/plan.md` §28) — Adapter-Grenze, damit {@link Store}
 * ohne AWT testbar bleibt (Architekturregel 2/4). Die echte Implementierung reicht nur an
 * {@code java.awt.Desktop#moveToTrash} durch.
 */
public interface Trash {

    /** Ob es auf dieser Plattform einen Papierkorb gibt — sonst löscht {@link Store} endgültig. */
    boolean isAvailable();

    /** Verschiebt Datei oder Ordner in den Papierkorb; {@code false}, wenn das OS ablehnt. */
    boolean moveToTrash(Path path) throws IOException;
}
