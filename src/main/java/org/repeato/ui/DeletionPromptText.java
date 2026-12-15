package org.repeato.ui;

import org.repeato.deletion.DeletionImpact;
import org.repeato.model.MacroReference;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Text der Lösch-Rückfrage (`docs/plan.md` §29). Getrennt vom Dialog, damit die Formulierung
 * samt Einzahl/Mehrzahl und Kürzung der Aufruferliste ohne Bildschirm testbar ist.
 */
final class DeletionPromptText {

    static final int MAX_LISTED_CALLERS = 10;

    private DeletionPromptText() {
    }

    static String message(DeletionImpact impact, boolean unsavedChangesLost) {
        List<String> paragraphs = new ArrayList<>();
        paragraphs.add(headline(impact));

        int schedules = impact.schedulesToRemove().size();
        if (schedules == 1) {
            paragraphs.add("1 Zeitplan wird ebenfalls entfernt.");
        } else if (schedules > 1) {
            paragraphs.add(schedules + " Zeitpläne werden ebenfalls entfernt.");
        }

        List<Path> callers = impact.externalCallers();
        if (!callers.isEmpty()) {
            StringBuilder text = new StringBuilder(impact.isCategory()
                    ? "Diese Makros rufen eines davon auf und starten danach nicht mehr:"
                    : "Diese Makros rufen es auf und starten danach nicht mehr:");
            callers.stream().limit(MAX_LISTED_CALLERS)
                    .forEach(p -> text.append("\n  • ").append(MacroReference.displayName(MacroReference.of(p))));
            if (callers.size() > MAX_LISTED_CALLERS) {
                text.append("\n  … und ").append(callers.size() - MAX_LISTED_CALLERS).append(" weitere");
            }
            paragraphs.add(text.toString());
        }

        if (unsavedChangesLost) {
            paragraphs.add("Ungespeicherte Änderungen am geöffneten Makro gehen verloren.");
        }
        return String.join("\n\n", paragraphs);
    }

    private static String headline(DeletionImpact impact) {
        String name = impact.target().name();
        if (!impact.isCategory()) {
            return "Makro „" + name + "“ in den Papierkorb verschieben?";
        }
        int count = impact.affectedMacros().size();
        String folderNote = "\nDer ganze Ordner geht mit, auch Unterkategorien und von Hand abgelegte Dateien.";
        if (count == 0) {
            return "Leere Kategorie „" + name + "“ in den Papierkorb verschieben?" + folderNote;
        }
        return "Kategorie „" + name + "“ mit " + count + (count == 1 ? " Makro" : " Makros")
                + " in den Papierkorb verschieben?" + folderNote;
    }
}
