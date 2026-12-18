package org.repeato.model.action;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.repeato.element.ElementLevel;
import org.repeato.io.MacroCodec;
import org.repeato.model.CoordinateMode;
import org.repeato.model.MouseButton;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dateiformat von {@code CLICK_ELEMENT} (`docs/plan.md` §36). */
class ClickElementJsonTest {

    private final MacroCodec codec = new MacroCodec();
    private final ObjectMapper mapper = new ObjectMapper();

    private static final String HAND_WRITTEN = """
            {
              "formatVersion": 1,
              "coordinateMode": "SCREEN_RELATIVE",
              "recordedScreens": [ { "index": 0, "primary": true, "x": 0, "y": 0, "width": 1920, "height": 1080 } ],
              "actions": [
                { "type": "CLICK_ELEMENT", "delay": 400, "x": 0.41, "y": 0.33, "screen": 0, "button": "LEFT",
                  "element": [
                    { "role": "application", "name": "Firefox" },
                    { "role": "document web", "name": "Spike-Testseite" },
                    { "role": "push button", "name": "Klick mich", "id": "b" }
                  ] }
              ]
            }
            """;

    @Test
    void liestVonHandGeschriebenenSelektor() throws Exception {
        ClickElementAction a = assertInstanceOf(ClickElementAction.class,
                codec.readFromString(HAND_WRITTEN).actions.get(0));

        assertEquals(400, a.delay);
        assertEquals(0.41, a.x);
        assertEquals(MouseButton.LEFT, a.button);
        assertEquals(1, a.count);
        assertEquals(List.of(
                new ElementLevel("application", "Firefox", null),
                new ElementLevel("document web", "Spike-Testseite", null),
                new ElementLevel("push button", "Klick mich", "b")), a.element);
        assertNull(a.timeout);
        assertEquals(ClickElementAction.DEFAULT_TIMEOUT_MS, a.effectiveTimeout());
    }

    @Test
    void rundlaufOhneLeereFelder() throws Exception {
        String json = codec.writeToString(codec.readFromString(HAND_WRITTEN));
        JsonNode action = mapper.readTree(json).get("actions").get(0);

        assertEquals("CLICK_ELEMENT", action.get("type").asText());
        JsonNode levels = action.get("element");
        assertEquals(3, levels.size());
        assertFalse(levels.get(0).has("id"), "fehlende id bleibt weg statt null");
        assertEquals("b", levels.get(2).get("id").asText());
        assertFalse(action.has("timeout"));
        assertEquals(mapper.readTree(json), mapper.readTree(codec.writeToString(codec.readFromString(json))));
    }

    @Test
    void eigenerTimeoutBleibtErhalten() throws Exception {
        String json = HAND_WRITTEN.replace("\"button\": \"LEFT\",", "\"button\": \"LEFT\", \"timeout\": 1500,");
        ClickElementAction a = (ClickElementAction) codec.readFromString(json).actions.get(0);

        assertEquals(1500, a.effectiveTimeout());
        assertTrue(codec.writeToString(codec.readFromString(json)).contains("\"timeout\" : 1500"));
    }

    @Test
    void negativerTimeoutZaehltAlsNull() {
        ClickElementAction a = new ClickElementAction();
        a.timeout = -5;
        assertEquals(0, a.effectiveTimeout());
    }

    @Test
    void zielbeschreibungAusLetzterEbene() {
        ClickElementAction a = new ClickElementAction();
        assertEquals("", a.targetLabel());
        a.element = List.of(new ElementLevel("application", "Firefox", null),
                new ElementLevel("push button", "Klick mich", null));
        assertEquals("push button „Klick mich“ (Firefox)", a.targetLabel());
        a.element = List.of(new ElementLevel("push button", null, null));
        assertEquals("push button", a.targetLabel());
    }

    @Test
    void wirdZuNormalemKlickMitAllenGemeinsamenFeldern() {
        ClickElementAction a = new ClickElementAction();
        a.delay = 400;
        a.coordinateMode = CoordinateMode.ABSOLUTE;
        a.thumb = "0003.png";
        a.x = 0.41;
        a.y = 0.33;
        a.screen = 1;
        a.button = MouseButton.LEFT;
        a.count = 1;
        a.element = List.of(new ElementLevel("application", "Firefox", null));
        a.timeout = 1500;

        ClickAction plain = a.toPlainClick();

        assertEquals(ClickAction.class, plain.getClass());
        assertEquals(400, plain.delay);
        assertEquals(CoordinateMode.ABSOLUTE, plain.coordinateMode);
        assertEquals("0003.png", plain.thumb);
        assertEquals(0.41, plain.x);
        assertEquals(0.33, plain.y);
        assertEquals(1, plain.screen);
        assertEquals(MouseButton.LEFT, plain.button);
        assertEquals(1, plain.count);
    }

    @Test
    void zielbeschreibungRandfaelle() {
        ClickElementAction a = new ClickElementAction();
        a.element = List.of();
        assertEquals("", a.targetLabel());
        a.element = List.of(new ElementLevel("application", "", null), new ElementLevel("push button", "", null));
        assertEquals("push button", a.targetLabel(), "namenlose Anwendung und namenloses Ziel");
        a.element = List.of(new ElementLevel("application", null, null), new ElementLevel("push button", "OK", null));
        assertEquals("push button „OK“", a.targetLabel());
    }
}
