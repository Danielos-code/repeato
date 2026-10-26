package org.repeato.ui;

/**
 * Rückfrage und Statuszeile beim Löschen eines Makros (`docs/plan.md` §28) — aus
 * {@code MainFrame} herausgezogen, damit Einzahl/Mehrzahl und der Papierkorb-Hinweis
 * testbar sind.
 */
final class DeleteMacroText {

    private DeleteMacroText() {
    }

    static String confirmation(String name, boolean trashAvailable, int scheduleCount, boolean discardsChanges) {
        StringBuilder text = new StringBuilder("Makro „" + name + "“ löschen?\n\n");
        text.append(trashAvailable
                ? "Es wird samt Screenshots in den Papierkorb verschoben."
                : "Es wird samt Screenshots endgültig gelöscht — kein Papierkorb verfügbar.");
        if (scheduleCount > 0) {
            text.append('\n').append(scheduleEntries(scheduleCount))
                    .append(scheduleCount == 1 ? " wird" : " werden").append(" ebenfalls entfernt.");
        }
        if (discardsChanges) {
            text.append("\nUngespeicherte Änderungen gehen verloren.");
        }
        return text.toString();
    }

    static String status(String name, boolean trashed, int removedScheduleCount) {
        String text = (trashed ? "In den Papierkorb verschoben: " : "Endgültig gelöscht: ") + name;
        return removedScheduleCount > 0
                ? text + " (" + scheduleEntries(removedScheduleCount) + " entfernt)"
                : text;
    }

    private static String scheduleEntries(int count) {
        return count + (count == 1 ? " Zeitplan-Eintrag" : " Zeitplan-Einträge");
    }
}
