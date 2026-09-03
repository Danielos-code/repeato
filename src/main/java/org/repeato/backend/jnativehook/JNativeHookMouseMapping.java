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

    public static Optional<MouseButton> canonicalButton(int nativeButton) {
        return switch (nativeButton) {
            case NativeMouseEvent.BUTTON1 -> Optional.of(MouseButton.LEFT);
            case NativeMouseEvent.BUTTON2 -> Optional.of(MouseButton.MIDDLE);
            case NativeMouseEvent.BUTTON3 -> Optional.of(MouseButton.RIGHT);
            default -> Optional.empty();
        };
    }

    public static boolean isHorizontal(int wheelDirection) {
        return wheelDirection == NativeMouseWheelEvent.WHEEL_HORIZONTAL_DIRECTION;
    }
}
