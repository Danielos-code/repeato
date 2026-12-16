package org.repeato.platform;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Wann der Wayland-Hinweis beim Start erscheint (`docs/plan.md` §34). */
class WaylandHintTest {

    private static final String LINUX = "Linux";

    @Test
    void zeigtHinweisUnterWayland() {
        assertTrue(WaylandHint.shouldShow(LINUX, Map.of("XDG_SESSION_TYPE", "wayland"), false));
    }

    @Test
    void sitzungstypIstGrossKleinUnabhaengig() {
        assertTrue(WaylandHint.shouldShow(LINUX, Map.of("XDG_SESSION_TYPE", "Wayland"), false));
    }

    @Test
    void keinHinweisUnterXorg() {
        assertFalse(WaylandHint.shouldShow(LINUX,
                Map.of("XDG_SESSION_TYPE", "x11", "WAYLAND_DISPLAY", "wayland-0"), false));
    }

    @Test
    void ohneSitzungstypEntscheidetWaylandDisplay() {
        assertTrue(WaylandHint.shouldShow(LINUX, Map.of("WAYLAND_DISPLAY", "wayland-0"), false));
    }

    @Test
    void leeresWaylandDisplayZaehltNicht() {
        assertFalse(WaylandHint.shouldShow(LINUX, Map.of("XDG_SESSION_TYPE", " ", "WAYLAND_DISPLAY", ""), false));
    }

    @Test
    void ohneHinweiseAufDieSitzungKeinHinweis() {
        assertFalse(WaylandHint.shouldShow(LINUX, Map.of(), false));
    }

    @Test
    void keinHinweisWennNichtMehrAnzeigenGewaehlt() {
        assertFalse(WaylandHint.shouldShow(LINUX, Map.of("XDG_SESSION_TYPE", "wayland"), true));
    }

    @Test
    void keinHinweisAusserhalbVonLinux() {
        assertFalse(WaylandHint.shouldShow("Windows 11", Map.of("XDG_SESSION_TYPE", "wayland"), false));
    }
}
