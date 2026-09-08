package org.repeato.autostart;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Autostart über ein {@code .bat} im Autostart-Ordner des Benutzers (`docs/plan.md` §13) —
 * kein {@code .lnk} nötig, Windows führt jede Datei im Ordner aus. {@code javaw} statt {@code
 * java}, damit kein Konsolenfenster aufblitzt. Nur manuell auf Windows prüfbar
 * (Abnahmepunkt 19), analog zum Robot-/JNativeHook-Adapter.
 */
public class WindowsAutostartInstaller implements AutostartInstaller {

    private final Path batFile;
    private final String jarPath;

    public WindowsAutostartInstaller(Path startupFolder, String jarPath) {
        this.batFile = startupFolder.resolve("Repeato.bat");
        this.jarPath = jarPath;
    }

    @Override
    public boolean isEnabled() {
        return Files.exists(batFile);
    }

    @Override
    public void enable() throws IOException {
        Files.createDirectories(batFile.getParent());
        Files.writeString(batFile, "start \"\" javaw -jar \"" + jarPath + "\"\r\n");
    }

    @Override
    public void disable() throws IOException {
        Files.deleteIfExists(batFile);
    }
}
