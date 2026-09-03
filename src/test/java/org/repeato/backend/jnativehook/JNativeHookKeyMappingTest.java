package org.repeato.backend.jnativehook;

import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import org.junit.jupiter.api.Test;
import org.repeato.model.KeyLocation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Referenziert nur {@link NativeKeyEvent}-Konstanten (kein statischer Initialisierer, keine
 * native Lib) — läuft ohne echten globalen Hook, auch auf der Wayland-Entwicklungsmaschine
 * (`docs/plan.md` §18).
 */
class JNativeHookKeyMappingTest {

    @Test
    void uebersetztBuchstaben() {
        assertEquals("A", JNativeHookKeyMapping.canonicalKeyName(NativeKeyEvent.VC_A).orElseThrow());
        assertEquals("Z", JNativeHookKeyMapping.canonicalKeyName(NativeKeyEvent.VC_Z).orElseThrow());
    }

    @Test
    void uebersetztZiffern() {
        assertEquals("0", JNativeHookKeyMapping.canonicalKeyName(NativeKeyEvent.VC_0).orElseThrow());
        assertEquals("9", JNativeHookKeyMapping.canonicalKeyName(NativeKeyEvent.VC_9).orElseThrow());
    }

    @Test
    void uebersetztFunktionstasten() {
        assertEquals("F1", JNativeHookKeyMapping.canonicalKeyName(NativeKeyEvent.VC_F1).orElseThrow());
        assertEquals("F24", JNativeHookKeyMapping.canonicalKeyName(NativeKeyEvent.VC_F24).orElseThrow());
    }

    @Test
    void uebersetztModifierUndSteuertasten() {
        assertEquals("CTRL", JNativeHookKeyMapping.canonicalKeyName(NativeKeyEvent.VC_CONTROL).orElseThrow());
        assertEquals("SHIFT", JNativeHookKeyMapping.canonicalKeyName(NativeKeyEvent.VC_SHIFT).orElseThrow());
        assertEquals("ENTER", JNativeHookKeyMapping.canonicalKeyName(NativeKeyEvent.VC_ENTER).orElseThrow());
    }

    @Test
    void liefertLeerBeiUnbekanntemCode() {
        assertTrue(JNativeHookKeyMapping.canonicalKeyName(999_999).isEmpty());
    }

    @Test
    void uebersetztLocation() {
        assertEquals(KeyLocation.NUMPAD,
                JNativeHookKeyMapping.toKeyLocation(NativeKeyEvent.KEY_LOCATION_NUMPAD));
        assertEquals(KeyLocation.LEFT,
                JNativeHookKeyMapping.toKeyLocation(NativeKeyEvent.KEY_LOCATION_LEFT));
        assertEquals(KeyLocation.RIGHT,
                JNativeHookKeyMapping.toKeyLocation(NativeKeyEvent.KEY_LOCATION_RIGHT));
        assertEquals(KeyLocation.STANDARD,
                JNativeHookKeyMapping.toKeyLocation(NativeKeyEvent.KEY_LOCATION_STANDARD));
    }
}
