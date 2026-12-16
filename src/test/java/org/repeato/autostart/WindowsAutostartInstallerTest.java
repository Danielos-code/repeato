package org.repeato.autostart;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindowsAutostartInstallerTest {

    @Test
    void enableSchreibtBatMitStarterWennInstalliert(@TempDir Path startup) throws IOException {
        WindowsAutostartInstaller installer = new WindowsAutostartInstaller(startup,
                new AutostartCommand("C:\\Repeato\\Repeato.exe", "C:\\Repeato\\app\\repeato.jar"));

        installer.enable();

        assertEquals("start \"\" \"C:\\Repeato\\Repeato.exe\"\r\n", Files.readString(startup.resolve("Repeato.bat")));
        assertTrue(installer.isEnabled());
    }

    @Test
    void disableEntferntDieBatWieder(@TempDir Path startup) throws IOException {
        WindowsAutostartInstaller installer = new WindowsAutostartInstaller(startup,
                new AutostartCommand(null, "C:\\repeato.jar"));
        installer.enable();

        installer.disable();

        assertFalse(installer.isEnabled());
    }
}
