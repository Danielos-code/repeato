package org.repeato.backend.jnativehook;

import com.github.kwhat.jnativehook.mouse.NativeMouseEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseWheelEvent;
import org.junit.jupiter.api.Test;
import org.repeato.model.MouseButton;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JNativeHookMouseMappingTest {

    @Test
    void uebersetztDieDreiUnterstuetztenTasten() {
        assertEquals(MouseButton.LEFT, JNativeHookMouseMapping.canonicalButton(NativeMouseEvent.BUTTON1).orElseThrow());
        assertEquals(MouseButton.RIGHT, JNativeHookMouseMapping.canonicalButton(NativeMouseEvent.BUTTON2).orElseThrow());
        assertEquals(MouseButton.MIDDLE, JNativeHookMouseMapping.canonicalButton(NativeMouseEvent.BUTTON3).orElseThrow());
    }

    @Test
    void liefertLeerBeiVierterOderFuenfterTaste() {
        assertTrue(JNativeHookMouseMapping.canonicalButton(NativeMouseEvent.BUTTON4).isEmpty());
        assertTrue(JNativeHookMouseMapping.canonicalButton(NativeMouseEvent.BUTTON5).isEmpty());
    }

    @Test
    void erkenntWheelRichtung() {
        assertTrue(JNativeHookMouseMapping.isHorizontal(NativeMouseWheelEvent.WHEEL_HORIZONTAL_DIRECTION));
        assertFalse(JNativeHookMouseMapping.isHorizontal(NativeMouseWheelEvent.WHEEL_VERTICAL_DIRECTION));
    }
}
