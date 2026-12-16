package org.repeato.backend.jnativehook;

import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;
import com.github.kwhat.jnativehook.mouse.NativeMouseEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseInputListener;
import com.github.kwhat.jnativehook.mouse.NativeMouseWheelEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseWheelListener;
import org.repeato.backend.AwtScreens;
import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;
import org.repeato.recorder.InputSource;

import java.util.List;
import java.util.Optional;

/**
 * {@link InputSource}-Implementierung auf JNativeHook (`docs/plan.md` §4, Architekturregel
 * 2). Reiner Adapter — jede Entscheidung (Abtastung, Verdichtung) trifft der {@code
 * Recorder}/{@code Compactor} im Kern, nicht diese Klasse (Architekturregel 4). Unbekannte
 * Tasten-/Maustastencodes werden über {@link JNativeHookKeyMapping}/{@link
 * JNativeHookMouseMapping} stillschweigend verworfen, statt die laufende Aufnahme mit einer
 * Exception abzubrechen.
 *
 * <p><b>Nur manuell verifizierbar</b> (`docs/plan.md` §18, `CLAUDE.md`): Anders als die
 * Mapping-Klassen registriert diese Klasse den echten globalen Hook (lädt beim
 * Klassenladen die native Bibliothek) — auf der Wayland-Entwicklungsmaschine nicht
 * verifizierbar.
 */
public final class JNativeHookInputSource implements InputSource,
        NativeKeyListener, NativeMouseInputListener, NativeMouseWheelListener {

    private volatile Listener listener;

    @Override
    public void start(Listener listener) {
        this.listener = listener;
        try {
            GlobalScreen.registerNativeHook();
        } catch (NativeHookException e) {
            throw new IllegalStateException("Globaler Eingabe-Hook ließ sich nicht registrieren", e);
        } catch (LinkageError e) {
            // Native Bibliothek nicht lad- oder entpackbar (`docs/plan.md` §34) — ein Error statt
            // einer Exception; unübersetzt verhindert er, dass sich das Hauptfenster öffnet.
            throw new IllegalStateException("Native Bibliothek des Eingabe-Hooks nicht ladbar: " + e.getMessage(), e);
        }
        GlobalScreen.addNativeKeyListener(this);
        GlobalScreen.addNativeMouseListener(this);
        GlobalScreen.addNativeMouseMotionListener(this);
        GlobalScreen.addNativeMouseWheelListener(this);
    }

    @Override
    public void stop() {
        GlobalScreen.removeNativeKeyListener(this);
        GlobalScreen.removeNativeMouseListener(this);
        GlobalScreen.removeNativeMouseMotionListener(this);
        GlobalScreen.removeNativeMouseWheelListener(this);
        try {
            GlobalScreen.unregisterNativeHook();
        } catch (NativeHookException e) {
            throw new IllegalStateException("Globaler Eingabe-Hook ließ sich nicht deregistrieren", e);
        }
        listener = null;
    }

    @Override
    public List<ScreenInfo> currentScreens() {
        return AwtScreens.current();
    }

    @Override
    public void nativeKeyPressed(NativeKeyEvent e) {
        JNativeHookKeyMapping.canonicalKeyName(e.getKeyCode()).ifPresent(key -> {
            Listener l = listener;
            if (l != null) {
                l.onKeyDown(key, JNativeHookKeyMapping.toKeyLocation(e.getKeyLocation()));
            }
        });
    }

    @Override
    public void nativeKeyReleased(NativeKeyEvent e) {
        JNativeHookKeyMapping.canonicalKeyName(e.getKeyCode()).ifPresent(key -> {
            Listener l = listener;
            if (l != null) {
                l.onKeyUp(key, JNativeHookKeyMapping.toKeyLocation(e.getKeyLocation()));
            }
        });
    }

    @Override
    public void nativeKeyTyped(NativeKeyEvent e) {
        Listener l = listener;
        if (l != null) {
            l.onKeyTyped(e.getKeyChar());
        }
    }

    @Override
    public void nativeMousePressed(NativeMouseEvent e) {
        onMouseButtonEvent(e, true);
    }

    @Override
    public void nativeMouseReleased(NativeMouseEvent e) {
        onMouseButtonEvent(e, false);
    }

    private void onMouseButtonEvent(NativeMouseEvent e, boolean down) {
        Optional<MouseButton> button = JNativeHookMouseMapping.canonicalButton(e.getButton());
        Listener l = listener;
        if (button.isEmpty() || l == null) {
            return;
        }
        if (down) {
            l.onMouseDown(e.getX(), e.getY(), button.get());
        } else {
            l.onMouseUp(e.getX(), e.getY(), button.get());
        }
    }

    @Override
    public void nativeMouseClicked(NativeMouseEvent e) {
        // wird aus MOUSE_DOWN/MOUSE_UP gefaltet (`docs/plan.md` §8) — kein eigenes Ereignis nötig
    }

    @Override
    public void nativeMouseMoved(NativeMouseEvent e) {
        Listener l = listener;
        if (l != null) {
            l.onMouseMove(e.getX(), e.getY());
        }
    }

    @Override
    public void nativeMouseDragged(NativeMouseEvent e) {
        Listener l = listener;
        if (l != null) {
            l.onMouseMove(e.getX(), e.getY());
        }
    }

    @Override
    public void nativeMouseWheelMoved(NativeMouseWheelEvent e) {
        Listener l = listener;
        if (l != null) {
            l.onScroll(e.getWheelRotation(), JNativeHookMouseMapping.isHorizontal(e.getWheelDirection()));
        }
    }
}
