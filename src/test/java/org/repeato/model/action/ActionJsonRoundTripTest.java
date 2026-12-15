package org.repeato.model.action;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.repeato.io.MacroCodec;
import org.repeato.model.CoordinateMode;
import org.repeato.model.KeyLocation;
import org.repeato.model.Macro;
import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Jeder Aktionstyp muss über {type}-Feld polymorph auf- und wieder abgelöst werden können,
 * ohne Informationsverlust — inklusive optionaler Felder, die nur teilweise gesetzt sind.
 */
class ActionJsonRoundTripTest {

    private final MacroCodec codec = new MacroCodec();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void serialisiertUndDeserialisiertAlleAktionstypenVerlustfrei() throws Exception {
        Macro macro = new Macro();
        macro.formatVersion = MacroCodec.CURRENT_FORMAT_VERSION;
        macro.description = "Rundlauf-Test über alle Aktionstypen";
        macro.createdAt = OffsetDateTime.parse("2026-08-28T10:15:00+02:00");
        macro.coordinateMode = CoordinateMode.SCREEN_RELATIVE;
        macro.typeTextCompaction = true;
        macro.recordedScreens = List.of(
                new ScreenInfo(0, true, 0, 0, 2560, 1440),
                new ScreenInfo(1, false, 2560, 0, 1920, 1080));
        macro.actions = List.of(
                move(), click(), drag(), scroll(), mouseDown(), mouseUp(),
                keyPress(), keyDown(), keyUp(), hotkey(), typeText(), waitAction());

        String json = codec.writeToString(macro);
        Macro reloaded = codec.readFromString(json);
        String jsonAgain = codec.writeToString(reloaded);

        JsonNode tree1 = mapper.readTree(json);
        JsonNode tree2 = mapper.readTree(jsonAgain);
        assertEquals(tree1, tree2, "Rundlauf muss denselben JSON-Baum ergeben");

        assertEquals(12, reloaded.actions.size());
        assertEquals("MOVE", tree1.get("actions").get(0).get("type").asText());
        assertEquals("CLICK", tree1.get("actions").get(1).get("type").asText());
        assertEquals("WAIT", tree1.get("actions").get(11).get("type").asText());

        // stichprobenartig: optionale Felder überleben, wenn gesetzt, und fehlen, wenn nicht
        assertEquals("0002.png", ((ClickAction) reloaded.actions.get(1)).thumb);
        assertTrue(tree1.get("actions").get(0).has("path"));
        assertTrue(!tree1.get("actions").get(11).has("thumb"));
    }

    private MoveAction move() {
        MoveAction a = new MoveAction();
        a.delay = 0;
        a.duration = 180;
        a.screen = 0;
        a.path = List.of(new double[]{0.41, 0.33}, new double[]{0.43, 0.34}, new double[]{0.44, 0.35});
        return a;
    }

    private ClickAction click() {
        ClickAction a = new ClickAction();
        a.delay = 60;
        a.screen = 0;
        a.x = 0.44;
        a.y = 0.35;
        a.button = MouseButton.LEFT;
        a.count = 1;
        a.thumb = "0002.png";
        return a;
    }

    private DragAction drag() {
        DragAction a = new DragAction();
        a.delay = 200;
        a.duration = 400;
        a.screen = 0;
        a.button = MouseButton.LEFT;
        a.from = new double[]{0.20, 0.50};
        a.to = new double[]{0.60, 0.50};
        a.path = List.of(new double[]{0.20, 0.50}, new double[]{0.31, 0.50}, new double[]{0.60, 0.50});
        return a;
    }

    private ScrollAction scroll() {
        ScrollAction a = new ScrollAction();
        a.delay = 120;
        a.amount = -3;
        return a;
    }

    private MouseDownAction mouseDown() {
        MouseDownAction a = new MouseDownAction();
        a.delay = 10;
        a.screen = 0;
        a.x = 0.5;
        a.y = 0.5;
        a.button = MouseButton.RIGHT;
        return a;
    }

    private MouseUpAction mouseUp() {
        MouseUpAction a = new MouseUpAction();
        a.delay = 10;
        a.screen = 0;
        a.x = 0.5;
        a.y = 0.5;
        a.button = MouseButton.RIGHT;
        return a;
    }

    private KeyPressAction keyPress() {
        KeyPressAction a = new KeyPressAction();
        a.delay = 100;
        a.key = "ENTER";
        return a;
    }

    private KeyDownAction keyDown() {
        KeyDownAction a = new KeyDownAction();
        a.delay = 50;
        a.key = "SHIFT";
        a.location = KeyLocation.LEFT;
        return a;
    }

    private KeyUpAction keyUp() {
        KeyUpAction a = new KeyUpAction();
        a.delay = 300;
        a.key = "SHIFT";
        a.location = KeyLocation.LEFT;
        return a;
    }

    private HotkeyAction hotkey() {
        HotkeyAction a = new HotkeyAction();
        a.delay = 550;
        a.keys = List.of("CTRL", "C");
        return a;
    }

    private TypeTextAction typeText() {
        TypeTextAction a = new TypeTextAction();
        a.delay = 300;
        a.text = "Rechnung 2026";
        return a;
    }

    private WaitAction waitAction() {
        WaitAction a = new WaitAction();
        a.delay = 2000;
        return a;
    }

    @Test
    void runMacroUeberlebtDenRundlaufMitTypUndZiel() throws Exception {
        String json = """
                {
                  "formatVersion": 1,
                  "coordinateMode": "ABSOLUTE",
                  "recordedScreens": [],
                  "actions": [ { "type": "RUN_MACRO", "delay": 300, "macro": "Büro/Login.macro.json" } ]
                }
                """;

        Macro macro = codec.readFromString(json);

        RunMacroAction run = (RunMacroAction) macro.actions.get(0);
        assertEquals(300, run.delay);
        assertEquals("Büro/Login.macro.json", run.macro);
        JsonNode written = mapper.readTree(codec.writeToString(macro)).get("actions").get(0);
        assertEquals("RUN_MACRO", written.get("type").asText());
        assertEquals("Büro/Login.macro.json", written.get("macro").asText());
    }
}
