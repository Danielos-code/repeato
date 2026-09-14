package org.repeato.ui;

/**
 * Formatiert eine Dauer als {@code mm:ss} für die Aufnahme-Leiste und das Vorwarnfenster
 * (S-UI3, `docs/plan.md` §26, Mockups 1c/1d). Bewusst ohne Stunden-Feld: Aufnahmen laufen
 * selten über eine Stunde, und eine weiterzählende Minutenzahl ist an dieser Stelle leichter
 * zu lesen als ein drittes Feld, das fast immer {@code 00} zeigt.
 */
final class DurationText {

    private DurationText() {
    }

    static String mmss(long millis) {
        long totalSeconds = Math.max(0, millis) / 1000;
        return String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60);
    }
}
