package org.repeato.control;

import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;
import org.repeato.player.KeyCodes;
import org.repeato.recorder.InputSource;
import org.repeato.recorder.Recorder;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Der einzige {@link InputSource.Listener}, der je an den persistenten globalen Hook
 * übergeben wird (`docs/plan.md` §10 — die drei Hotkeys müssen jederzeit reagieren, auch
 * außerhalb einer Aufnahme). Fächert an {@link EchoSuppressor}, {@link HotkeyDispatcher} und
 * einen optionalen, gerade laufenden {@link Recorder} auf.
 *
 * <p>Reihenfolge pro Tastenereignis: zuerst Echo-Unterdrückung (sonst könnte die eigene
 * Wiedergabe den Not-Aus auslösen oder sich selbst aufzeichnen, §9), dann Hotkey-Erkennung
 * (feuert den gebundenen Handler und meldet einen kompletten Chord zur rückwirkenden
 * Bereinigung der Aufnahme zurück), erst danach die normale Weiterleitung an den Recorder.
 *
 * <p>Wird ausschließlich vom JNativeHook-Callback-Thread aufgerufen (einfacher, nicht
 * synchronisierter Zustand bis auf {@link #recorder}, das zusätzlich vom EDT gesetzt wird).
 */
public final class ControlCenter implements InputSource.Listener {

    private final EchoSuppressor echo;
    private final HotkeyDispatcher hotkeys;
    private final Set<String> suppressReleaseFor = new HashSet<>();

    private volatile Recorder recorder;

    public ControlCenter(EchoSuppressor echo, HotkeyDispatcher hotkeys) {
        this.echo = echo;
        this.hotkeys = hotkeys;
    }

    /** {@code null} außerhalb einer laufenden Aufnahme. Vom EDT aufgerufen. */
    public void setRecorder(Recorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public void onMouseMove(int x, int y) {
        Recorder r = recorder;
        if (r != null) {
            r.onMouseMove(x, y);
        }
    }

    @Override
    public void onMouseDown(int x, int y, MouseButton button) {
        if (echo.consume(new EchoSuppressor.ButtonEcho(true, button))) {
            return;
        }
        Recorder r = recorder;
        if (r != null) {
            r.onMouseDown(x, y, button);
        }
    }

    @Override
    public void onMouseUp(int x, int y, MouseButton button) {
        if (echo.consume(new EchoSuppressor.ButtonEcho(false, button))) {
            return;
        }
        Recorder r = recorder;
        if (r != null) {
            r.onMouseUp(x, y, button);
        }
    }

    @Override
    public void onScroll(int amount, boolean horizontal) {
        Recorder r = recorder;
        if (r != null) {
            r.onScroll(amount, horizontal);
        }
    }

    @Override
    public void onKeyDown(String key, KeyLocation location) {
        if (echo.consume(new EchoSuppressor.KeyEcho(true, codeOf(key, location)))) {
            return;
        }
        Optional<Set<String>> fired = hotkeys.onKeyDown(key);
        if (fired.isPresent()) {
            Recorder r = recorder;
            if (r != null) {
                r.removeKeyDownEvents(fired.get());
            }
            suppressReleaseFor.addAll(fired.get());
            return;
        }
        Recorder r = recorder;
        if (r != null) {
            r.onKeyDown(key, location);
        }
    }

    @Override
    public void onKeyUp(String key, KeyLocation location) {
        if (echo.consume(new EchoSuppressor.KeyEcho(false, codeOf(key, location)))) {
            return;
        }
        hotkeys.onKeyUp(key);
        if (suppressReleaseFor.remove(key)) {
            return;
        }
        Recorder r = recorder;
        if (r != null) {
            r.onKeyUp(key, location);
        }
    }

    @Override
    public void onKeyTyped(char character) {
        Recorder r = recorder;
        if (r != null) {
            r.onKeyTyped(character);
        }
    }

    /** {@code -1} als sicherer Nicht-Treffer, falls die Taste keinem bekannten Code entspricht. */
    private static int codeOf(String key, KeyLocation location) {
        try {
            return KeyCodes.forName(key, location);
        } catch (IllegalArgumentException e) {
            return -1;
        }
    }
}
