package org.repeato.autostart;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinuxAutostartInstallerTest {

    /** Entwickler-Start ohne {@code jpackage}-Starter. */
    private static final AutostartCommand JAR_START = new AutostartCommand(null, "/opt/repeato/repeato.jar");

    @Test
    void enableLegtDesktopDateiMitAusfuehrbaremBefehlAn(@TempDir Path fakeHome) throws IOException {
        LinuxAutostartInstaller installer = new LinuxAutostartInstaller(fakeHome, JAR_START);

        installer.enable();

        Path desktopFile = fakeHome.resolve(".config/autostart/repeato.desktop");
        assertTrue(Files.exists(desktopFile));
        String content = Files.readString(desktopFile);
        assertTrue(content.contains("Type=Application"));
        assertTrue(content.contains("/opt/repeato/repeato.jar"));
        assertTrue(installer.isEnabled());
    }

    @Test
    void enableSchreibtDenStarterAlsExecZeileWennInstalliert(@TempDir Path fakeHome) throws IOException {
        LinuxAutostartInstaller installer = new LinuxAutostartInstaller(fakeHome,
                new AutostartCommand("/opt/repeato/bin/Repeato", "/opt/repeato/lib/app/repeato.jar"));

        installer.enable();

        String content = Files.readString(fakeHome.resolve(".config/autostart/repeato.desktop"));
        assertTrue(content.contains("Exec=\"/opt/repeato/bin/Repeato\"\n"));
    }

    @Test
    void disableEntferntDieDesktopDateiWieder(@TempDir Path fakeHome) throws IOException {
        LinuxAutostartInstaller installer = new LinuxAutostartInstaller(fakeHome, JAR_START);
        installer.enable();

        installer.disable();

        assertFalse(Files.exists(fakeHome.resolve(".config/autostart/repeato.desktop")));
        assertFalse(installer.isEnabled());
    }

    @Test
    void isEnabledIstFalschWennNochNieAktiviert(@TempDir Path fakeHome) {
        LinuxAutostartInstaller installer = new LinuxAutostartInstaller(fakeHome, JAR_START);

        assertFalse(installer.isEnabled());
    }
}
