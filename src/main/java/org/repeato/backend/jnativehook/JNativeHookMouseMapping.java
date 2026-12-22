package org.repeato.backend.jnativehook;

import com.github.kwhat.jnativehook.mouse.NativeMouseEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseWheelEvent;
import org.repeato.model.MouseButton;

import java.util.Optional;

/**
 * Übersetzt JNativeHooks Maustasten- und Mausrad-Konstanten in das Datenmodell
 * (`docs/plan.md` §5). Referenziert nur {@link NativeMouseEvent}/{@link
 * NativeMouseWheelEvent}-Konstanten — ohne native Bibliothek ladbar, deshalb ohne
 * Bildschirm testbar (`docs/plan.md` §18).
 */
public final class JNativeHookMouseMapping {

    private JNativeHookMouseMapping() {
    }

    /**
     * JNativeHook zählt die Maustasten auf allen Plattformen nach Windows-Art: {@code BUTTON2}
     * ist die rechte, {@code BUTTON3} die mittlere Taste. AWT ({@code InputEvent.BUTTON2/3}) und
     * X11 zählen umgekehrt — die Zuordnung hier deshalb nicht daran „angleichen“
     * (`docs/plan.md` §42).
     */
    public static Optional<MouseButton> canonicalButton(int nativeButton) {
        return switch (nativeButton) {
            case NativeMouseEvent.BUTTON1 -> Optional.of(MouseButton.LEFT);
            case NativeMouseEvent.BUTTON2 -> Optional.of(MouseButton.RIGHT);
            case NativeMouseEvent.BUTTON3 -> Optional.of(MouseButton.MIDDLE);
            default -> Optional.empty();
        };
    }

    public static boolean isHorizontal(int wheelDirection) {
        return wheelDirection == NativeMouseWheelEvent.WHEEL_HORIZONTAL_DIRECTION;
    }
}
