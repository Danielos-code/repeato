package org.repeato.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.repeato.model.CoordinateMode;
import org.repeato.model.Macro;
import org.repeato.model.ScreenInfo;
import org.repeato.model.action.HotkeyAction;
import org.repeato.model.action.WaitAction;

import java.io.IOException;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MacroCodecTest {

    private final MacroCodec codec = new MacroCodec();

    @Test
    void schreibtUndLiestMakrodateiFehlerfreiZurueck(@TempDir Path dir) throws IOException {
        Macro macro = new Macro();
        macro.formatVersion = MacroCodec.CURRENT_FORMAT_VERSION;
        macro.description = "Testmakro";
        macro.createdAt = OffsetDateTime.parse("2026-08-28T10:15:00+02:00");
        macro.coordinateMode = CoordinateMode.ABSOLUTE;
        macro.recordedScreens = List.of(new ScreenInfo(0, true, 0, 0, 1920, 1080));

        HotkeyAction hotkey = new HotkeyAction();
        hotkey.delay = 100;
        hotkey.keys = List.of("CTRL", "C");
        WaitAction wait = new WaitAction();
        wait.delay = 500;
        macro.actions = List.of(hotkey, wait);

        Path file = dir.resolve("test.macro.json");
        codec.write(file, macro);
        Macro reloaded = codec.read(file);

        assertEquals(macro.formatVersion, reloaded.formatVersion);
        assertEquals(macro.description, reloaded.description);
        assertEquals(macro.coordinateMode, reloaded.coordinateMode);
        assertEquals(1, reloaded.recordedScreens.size());
        assertEquals(2, reloaded.actions.size());
        assertTrue(reloaded.actions.get(0) instanceof HotkeyAction);
        assertEquals(List.of("CTRL", "C"), ((HotkeyAction) reloaded.actions.get(0)).keys);
    }

    @Test
    void verweigertDateiMitZuHoherFormatVersion() {
        String json = """
                {
                  "formatVersion": 999,
                  "coordinateMode": "ABSOLUTE",
                  "recordedScreens": [],
                  "actions": []
                }
                """;

        UnsupportedFormatVersionException ex = assertThrows(
                UnsupportedFormatVersionException.class, () -> codec.readFromString(json));
        assertTrue(ex.getMessage().contains("999"));
        assertTrue(ex.getMessage().contains(String.valueOf(MacroCodec.CURRENT_FORMAT_VERSION)));
    }

    // --- Von Hand bearbeitete, unvollständige Dateien (`docs/plan.md` §38) --------------------

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"actions\": null, \"recordedScreens\": null, \"coordinateMode\": null}"})
    void ergaenztFehlendeKopfdatenUndSchritte(String json) throws IOException {
        Macro macro = codec.readFromString(json);

        assertEquals(List.of(), macro.actions);
        assertEquals(List.of(), macro.recordedScreens);
        assertEquals(CoordinateMode.SCREEN_RELATIVE, macro.coordinateMode);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  \n", "null"})
    void meldetLeereDateiVerstaendlich(String content) {
        IOException ex = assertThrows(IOException.class, () -> codec.readFromString(content));

        assertEquals("Die Datei enthält kein Makro", ex.getMessage());
    }

    @Test
    void meldetLeerenSchrittMitNummer() {
        String json = "{\"actions\": [{\"type\": \"WAIT\", \"delay\": 5}, null]}";

        IOException ex = assertThrows(IOException.class, () -> codec.readFromString(json));

        assertEquals("Schritt 2 ist leer", ex.getMessage());
    }
}
