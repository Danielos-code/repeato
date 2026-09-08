package org.repeato.autostart;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinuxAutostartInstallerTest {

    @Test
    void enableLegtDesktopDateiMitAusfuehrbaremBefehlAn(@TempDir Path fakeHome) throws IOException {
        LinuxAutostartInstaller installer = new LinuxAutostartInstaller(fakeHome, "/opt/repeato/repeato.jar");

        installer.enable();

        Path desktopFile = fakeHome.resolve(".config/autostart/repeato.desktop");
        assertTrue(Files.exists(desktopFile));
        String content = Files.readString(desktopFile);
        assertTrue(content.contains("Type=Application"));
        assertTrue(content.contains("/opt/repeato/repeato.jar"));
        assertTrue(installer.isEnabled());
    }

    @Test
    void disableEntferntDieDesktopDateiWieder(@TempDir Path fakeHome) throws IOException {
        LinuxAutostartInstaller installer = new LinuxAutostartInstaller(fakeHome, "/opt/repeato/repeato.jar");
        installer.enable();

        installer.disable();

        assertFalse(Files.exists(fakeHome.resolve(".config/autostart/repeato.desktop")));
        assertFalse(installer.isEnabled());
    }

    @Test
    void isEnabledIstFalschWennNochNieAktiviert(@TempDir Path fakeHome) {
        LinuxAutostartInstaller installer = new LinuxAutostartInstaller(fakeHome, "/opt/repeato/repeato.jar");

        assertFalse(installer.isEnabled());
    }
}
