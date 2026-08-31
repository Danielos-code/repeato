package org.repeato.coordinates;

import org.repeato.model.ScreenInfo;

/**
 * Ergebnis der Bildschirmzuordnung bei der Wiedergabe. {@code fallbackToPrimary} zeigt an,
 * dass der aufgezeichnete Bildschirm nicht wiedergefunden wurde und stattdessen der
 * Primärmonitor verwendet wird — der Aufrufer ist dafür verantwortlich, das sichtbar zu
 * machen (Log/Statuszeile, `docs/plan.md` §6).
 */
public record ScreenResolution(ScreenInfo screen, boolean fallbackToPrimary) {
}
