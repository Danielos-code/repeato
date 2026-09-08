package org.repeato.autostart;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Autostart über {@code ~/.config/autostart/repeato.desktop} (`docs/plan.md` §13) — reine
 * Dateisystem-Logik, deshalb (anders als der Robot-/JNativeHook-Adapter) automatisiert
 * testbar, auch auf der Wayland-Entwicklungsmaschine.
 */
public class LinuxAutostartInstaller implements AutostartInstaller {

    private final Path desktopFile;
    private final String jarPath;

    public LinuxAutostartInstaller(Path home, String jarPath) {
        this.desktopFile = home.resolve(".config/autostart/repeato.desktop");
        this.jarPath = jarPath;
    }

    @Override
    public boolean isEnabled() {
        return Files.exists(desktopFile);
    }

    @Override
    public void enable() throws IOException {
        Files.createDirectories(desktopFile.getParent());
        String content = """
                [Desktop Entry]
                Type=Application
                Name=Repeato
                Exec=java -jar %s
                X-GNOME-Autostart-enabled=true
                Hidden=false
                """.formatted(jarPath);
        Files.writeString(desktopFile, content);
    }

    @Override
    public void disable() throws IOException {
        Files.deleteIfExists(desktopFile);
    }
}
