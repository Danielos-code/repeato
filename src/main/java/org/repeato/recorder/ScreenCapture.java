package org.repeato.recorder;

import java.awt.image.BufferedImage;

/**
 * Bildschirmaufnahme-Schnittstelle (Architekturregel 2, `docs/plan.md` §4/§11). Reine
 * Übersetzung, keine Entscheidungslogik (Architekturregel 4) — die einzige Implementierung
 * im Produktivbetrieb ist {@code RobotScreenCapture}, Tests laufen gegen eine Attrappe.
 */
public interface ScreenCapture {

    /**
     * Liefert einen Ausschnitt von {@code width}×{@code height} um den Mittelpunkt
     * ({@code centerX}, {@code centerY}) — physische Pixel, der Koordinatenraum von
     * {@code JNativeHook}/{@link Recorder} (`docs/plan.md` §6). Screenshots sind entbehrlich
     * (`docs/plan.md` §11): schlägt die Aufnahme fehl, wird {@code null} geliefert, nicht
     * geworfen.
     */
    BufferedImage capture(int centerX, int centerY, int width, int height);

    /** No-op für deaktivierte Screenshots und für Tests ohne Bildschirm. */
    ScreenCapture NONE = (centerX, centerY, width, height) -> null;
}
