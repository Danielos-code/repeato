package org.repeato.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SettingsStoreTest {

    @Test
    void defaultEinstellungenWennNochKeineDateiExistiert(@TempDir Path tmp) throws IOException {
        SettingsStore store = new SettingsStore(tmp);

        Settings settings = store.load();

        assertFalse(settings.autostartEnabled);
        assertFalse(settings.startMinimizedToTray);
    }

    @Test
    void speichertUndLaedtEinstellungenUnveraendert(@TempDir Path tmp) throws IOException {
        SettingsStore store = new SettingsStore(tmp);
        Settings settings = new Settings();
        settings.autostartEnabled = true;
        settings.startMinimizedToTray = true;

        store.save(settings);
        Settings loaded = store.load();

        assertEquals(true, loaded.autostartEnabled);
        assertEquals(true, loaded.startMinimizedToTray);
    }
}
