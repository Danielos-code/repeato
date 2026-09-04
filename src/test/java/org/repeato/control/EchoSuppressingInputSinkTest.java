package org.repeato.control;

import org.junit.jupiter.api.Test;
import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;
import org.repeato.player.InputSink;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link EchoSuppressingInputSink} meldet jede Tasten-/Maustasten-Aktion beim {@link
 * EchoSuppressor} an, *bevor* sie an den echten Sink geht (`docs/plan.md` §9) — der Player
 * selbst bleibt dabei unverändert (Dekorator sitzt zwischen `Player` und `RobotInputSink`).
 */
class EchoSuppressingInputSinkTest {

    private static class RecordingSink implements InputSink {
        final List<String> calls = new ArrayList<>();

        @Override
        public void moveMouse(int x, int y) {
            calls.add("moveMouse(" + x + "," + y + ")");
        }

        @Override
        public void mouseDown(MouseButton button) {
            calls.add("mouseDown(" + button + ")");
        }

        @Override
        public void mouseUp(MouseButton button) {
            calls.add("mouseUp(" + button + ")");
        }

        @Override
        public void scroll(int amount, boolean horizontal) {
            calls.add("scroll(" + amount + "," + horizontal + ")");
        }

        @Override
        public void keyDown(int keyCode) {
            calls.add("keyDown(" + keyCode + ")");
        }

        @Override
        public void keyUp(int keyCode) {
            calls.add("keyUp(" + keyCode + ")");
        }

        @Override
        public List<ScreenInfo> currentScreens() {
            return List.of();
        }

        @Override
        public void setClipboardText(String text) {
            calls.add("setClipboardText(" + text + ")");
        }

        @Override
        public String getClipboardText() {
            return "";
        }
    }

    private final RecordingSink delegate = new RecordingSink();
    private final EchoSuppressor echo = new EchoSuppressor(() -> 0L, 500);
    private final InputSink sink = new EchoSuppressingInputSink(delegate, echo);

    @Test
    void meldetTastendruckAlsErwartetesEchoAnUndDelegiert() {
        sink.keyDown(65);
        sink.keyUp(65);

        assertEquals(List.of("keyDown(65)", "keyUp(65)"), delegate.calls);
        assertTrue(echo.consume(new EchoSuppressor.KeyEcho(true, 65)));
        assertTrue(echo.consume(new EchoSuppressor.KeyEcho(false, 65)));
    }

    @Test
    void meldetMaustasteAlsErwartetesEchoAnUndDelegiert() {
        sink.mouseDown(MouseButton.LEFT);
        sink.mouseUp(MouseButton.LEFT);

        assertEquals(List.of("mouseDown(LEFT)", "mouseUp(LEFT)"), delegate.calls);
        assertTrue(echo.consume(new EchoSuppressor.ButtonEcho(true, MouseButton.LEFT)));
        assertTrue(echo.consume(new EchoSuppressor.ButtonEcho(false, MouseButton.LEFT)));
    }

    @Test
    void bewegungUndScrollWerdenNurDurchgereichtOhneEcho() {
        sink.moveMouse(1, 2);
        sink.scroll(-3, false);

        assertEquals(List.of("moveMouse(1,2)", "scroll(-3,false)"), delegate.calls);
    }
}
