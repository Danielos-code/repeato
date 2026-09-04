package org.repeato.control;

import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;
import org.repeato.player.InputSink;

import java.util.List;

/**
 * {@link InputSink}-Dekorator: meldet jede Tasten-/Maustasten-Aktion beim {@link
 * EchoSuppressor} an, bevor sie an das Delegate (in der Produktion {@code RobotInputSink})
 * weitergereicht wird (`docs/plan.md` §9). Der {@code Player} selbst bleibt dadurch
 * unverändert — reine Übersetzung, keine Entscheidungslogik (Architekturregel 4).
 *
 * <p>Bewusst nur Tasten und Maustasten, nicht Bewegung/Scroll/Zwischenablage — nur diese
 * können Hotkey-Erkennung oder Aufnahme falsch auslösen.
 */
public final class EchoSuppressingInputSink implements InputSink {

    private final InputSink delegate;
    private final EchoSuppressor echo;

    public EchoSuppressingInputSink(InputSink delegate, EchoSuppressor echo) {
        this.delegate = delegate;
        this.echo = echo;
    }

    @Override
    public void moveMouse(int x, int y) {
        delegate.moveMouse(x, y);
    }

    @Override
    public void mouseDown(MouseButton button) {
        echo.expect(new EchoSuppressor.ButtonEcho(true, button));
        delegate.mouseDown(button);
    }

    @Override
    public void mouseUp(MouseButton button) {
        echo.expect(new EchoSuppressor.ButtonEcho(false, button));
        delegate.mouseUp(button);
    }

    @Override
    public void scroll(int amount, boolean horizontal) {
        delegate.scroll(amount, horizontal);
    }

    @Override
    public void keyDown(int keyCode) {
        echo.expect(new EchoSuppressor.KeyEcho(true, keyCode));
        delegate.keyDown(keyCode);
    }

    @Override
    public void keyUp(int keyCode) {
        echo.expect(new EchoSuppressor.KeyEcho(false, keyCode));
        delegate.keyUp(keyCode);
    }

    @Override
    public List<ScreenInfo> currentScreens() {
        return delegate.currentScreens();
    }

    @Override
    public void setClipboardText(String text) {
        delegate.setClipboardText(text);
    }

    @Override
    public String getClipboardText() {
        return delegate.getClipboardText();
    }
}
