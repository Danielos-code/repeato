package org.repeato.recorder;

import org.repeato.element.ElementLevel;

import java.util.List;

/**
 * Ermittelt zu einem Klick das getroffene Bedienelement (`docs/plan.md` §36, S22). Die Suche
 * läuft neben der Aufnahme her: {@link #start} kehrt sofort zurück, damit der Hook-Callback
 * keine Zeitstempel verfälscht.
 */
public interface ElementProbe {

    Pending start(int x, int y);

    interface Pending {
        /** Wartet auf das Ergebnis, höchstens bis zum Ende des Zeitbudgets; {@code null} ohne Selektor. */
        List<ElementLevel> await();
    }

    /** Erkennung ausgeschaltet oder nicht verfügbar. */
    ElementProbe NONE = (x, y) -> () -> null;
}
