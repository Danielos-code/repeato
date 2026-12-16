package org.repeato.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.repeato.model.CoordinateMode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsStoreTest {

    @Test
    void defaultEinstellungenWennNochKeineDateiExistiert(@TempDir Path tmp) throws IOException {
        SettingsStore store = new SettingsStore(tmp);

        Settings settings = store.load();

        assertFalse(settings.autostartEnabled);
        assertFalse(settings.startMinimizedToTray);
        assertEquals(null, settings.macrosDirectory);
        assertEquals(List.of("CTRL", "ALT", "R"), settings.hotkeyToggleRecording);
        assertEquals(List.of("CTRL", "ALT", "P"), settings.hotkeyStartPlayback);
        assertEquals(List.of("PAUSE"), settings.hotkeyStop);
        assertEquals(CoordinateMode.SCREEN_RELATIVE, settings.defaultCoordinateMode);
        assertTrue(settings.screenshotsEnabled);
        assertEquals(120, settings.screenshotWidth);
        assertEquals(80, settings.screenshotHeight);
        assertEquals(15, settings.typeTextIntervalMs);
        assertEquals(15L, settings.mouseSampleIntervalMs);
        assertEquals(5, settings.mouseSampleDistancePx);
        assertEquals(500, settings.repeatPauseMs);
        assertFalse(settings.delayCapEnabled);
        assertEquals(500, settings.delayCapMs);
        assertEquals(3, settings.countdownSecondsManual);
        assertEquals(10, settings.countdownSecondsScheduled);
        assertEquals("LIGHT", settings.theme);
        assertFalse(settings.firstRunHintShown);
        assertFalse(settings.waylandHintDismissed);
        assertFalse(settings.compactMode);
    }

    @Test
    void speichertUndLaedtEinstellungenUnveraendert(@TempDir Path tmp) throws IOException {
        SettingsStore store = new SettingsStore(tmp);
        Settings settings = new Settings();
        settings.autostartEnabled = true;
        settings.startMinimizedToTray = true;
        settings.macrosDirectory = "/tmp/andere-makros";
        settings.hotkeyToggleRecording = List.of("CTRL", "ALT", "T");
        settings.defaultCoordinateMode = CoordinateMode.ABSOLUTE;
        settings.screenshotsEnabled = false;
        settings.screenshotWidth = 200;
        settings.typeTextIntervalMs = 30;
        settings.mouseSampleIntervalMs = 20;
        settings.mouseSampleDistancePx = 8;
        settings.repeatPauseMs = 800;
        settings.delayCapEnabled = true;
        settings.delayCapMs = 750;
        settings.countdownSecondsManual = 5;
        settings.countdownSecondsScheduled = 15;
        settings.theme = "DARK";
        settings.firstRunHintShown = true;
        settings.waylandHintDismissed = true;
        settings.compactMode = true;

        store.save(settings);
        Settings loaded = store.load();

        assertEquals(true, loaded.autostartEnabled);
        assertEquals(true, loaded.startMinimizedToTray);
        assertEquals("/tmp/andere-makros", loaded.macrosDirectory);
        assertEquals(List.of("CTRL", "ALT", "T"), loaded.hotkeyToggleRecording);
        assertEquals(CoordinateMode.ABSOLUTE, loaded.defaultCoordinateMode);
        assertFalse(loaded.screenshotsEnabled);
        assertEquals(200, loaded.screenshotWidth);
        assertEquals(30, loaded.typeTextIntervalMs);
        assertEquals(20, loaded.mouseSampleIntervalMs);
        assertEquals(8, loaded.mouseSampleDistancePx);
        assertEquals(800, loaded.repeatPauseMs);
        assertTrue(loaded.delayCapEnabled);
        assertEquals(750, loaded.delayCapMs);
        assertEquals(5, loaded.countdownSecondsManual);
        assertEquals(15, loaded.countdownSecondsScheduled);
        assertEquals("DARK", loaded.theme);
        assertTrue(loaded.firstRunHintShown);
        assertTrue(loaded.waylandHintDismissed);
        assertTrue(loaded.compactMode);
    }

    @Test
    void alteZweiFelderDateiBekommtDefaultsFuerNeueFelder(@TempDir Path tmp) throws IOException {
        Files.writeString(tmp.resolve("settings.json"),
                "{\"autostartEnabled\":true,\"startMinimizedToTray\":false}");
        SettingsStore store = new SettingsStore(tmp);

        Settings loaded = store.load();

        assertTrue(loaded.autostartEnabled);
        assertFalse(loaded.startMinimizedToTray);
        assertEquals(List.of("CTRL", "ALT", "R"), loaded.hotkeyToggleRecording);
        assertEquals(CoordinateMode.SCREEN_RELATIVE, loaded.defaultCoordinateMode);
        assertTrue(loaded.screenshotsEnabled);
    }
}
