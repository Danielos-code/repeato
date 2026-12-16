package org.repeato.autostart;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Autostart über ein {@code .bat} im Autostart-Ordner des Benutzers (`docs/plan.md` §13) —
 * kein {@code .lnk} nötig, Windows führt jede Datei im Ordner aus. Den Befehl liefert
 * {@link AutostartCommand}; ob Windows ihn beim Anmelden ausführt, ist nur manuell prüfbar
 * (Abnahmepunkt 19).
 */
public class WindowsAutostartInstaller implements AutostartInstaller {

    private final Path batFile;
    private final AutostartCommand command;

    public WindowsAutostartInstaller(Path startupFolder, AutostartCommand command) {
        this.batFile = startupFolder.resolve("Repeato.bat");
        this.command = command;
    }

    @Override
    public boolean isEnabled() {
        return Files.exists(batFile);
    }

    @Override
    public void enable() throws IOException {
        Files.createDirectories(batFile.getParent());
        Files.writeString(batFile, command.windowsBatLine());
    }

    @Override
    public void disable() throws IOException {
        Files.deleteIfExists(batFile);
    }
}
