package org.repeato.ui;

/**
 * Wiederholungs-Statuszeile der Kompakt-Karte (S-UI6, `docs/plan.md` §26, Mockup 1g) — liest
 * den zum Aktivieren aktuellen Wert von {@code repeatSpinner}/{@code infiniteCheckBox}, zeigt
 * ihn aber nur an, editierbar bleibt das dem Vollfenster vorbehalten.
 */
final class CompactStatusText {

    private CompactStatusText() {
    }

    static String repeatSummary(int repeatCount, boolean infinite) {
        if (infinite) {
            return "endlos";
        }
        return repeatCount + "× Wiederholung" + (repeatCount == 1 ? "" : "en");
    }
}
