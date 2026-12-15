package org.repeato.backend;

import org.repeato.store.Trash;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Papierkorb über {@link Desktop#moveToTrash} (`docs/plan.md` §29). Reiner Adapter ohne
 * Logik (Architekturregel 4) — nur manuell abnehmbar, weil Unterstützung von Plattform und
 * Desktop-Umgebung abhängt.
 */
public final class DesktopTrash implements Trash {

    @Override
    public boolean isAvailable() {
        return !GraphicsEnvironment.isHeadless()
                && Desktop.isDesktopSupported()
                && Desktop.getDesktop().isSupported(Desktop.Action.MOVE_TO_TRASH);
    }

    @Override
    public void moveToTrash(Path absolute) throws IOException {
        if (!Desktop.getDesktop().moveToTrash(absolute.toFile())) {
            throw new IOException("Konnte nicht in den Papierkorb verschoben werden: " + absolute);
        }
    }
}
