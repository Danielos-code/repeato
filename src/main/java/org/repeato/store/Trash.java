package org.repeato.store;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Papierkorb des Systems (`docs/plan.md` §29). Hinter einer Schnittstelle, damit der Store
 * ohne Desktop testbar bleibt (Architekturregel 2/4) — die echte Implementierung ist ein
 * reiner Adapter um {@code java.awt.Desktop}.
 */
public interface Trash {

    /** Ob diese Plattform/Sitzung einen Papierkorb anbietet; sonst bleibt nur endgültiges Löschen. */
    boolean isAvailable();

    /** Verschiebt Datei oder Ordner (absolut) in den Papierkorb; wirft, wenn das nicht gelingt. */
    void moveToTrash(Path absolute) throws IOException;
}
