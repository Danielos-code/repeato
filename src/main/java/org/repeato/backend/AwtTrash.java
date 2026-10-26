package org.repeato.backend;

import org.repeato.store.Trash;

import java.awt.Desktop;
import java.nio.file.Path;

/**
 * {@link Trash} über {@link Desktop#moveToTrash} (`docs/plan.md` §28) — reine Übersetzung,
 * keine Logik (Architekturregel 4). Unter Windows verfügbar, auf manchen Linux-Desktops nicht.
 */
public final class AwtTrash implements Trash {

    @Override
    public boolean isAvailable() {
        return Desktop.isDesktopSupported()
                && Desktop.getDesktop().isSupported(Desktop.Action.MOVE_TO_TRASH);
    }

    @Override
    public boolean moveToTrash(Path path) {
        return Desktop.getDesktop().moveToTrash(path.toFile());
    }
}
