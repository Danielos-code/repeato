package org.repeato.store;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Ein Knoten im Makrobaum, wie ihn {@link Store#listTree()} liefert. Spiegelt genau die
 * Ordnerstruktur unter dem Makroverzeichnis (`docs/plan.md` §12) — kein Index, keine
 * zusätzliche Sortierlogik jenseits von Name.
 */
public sealed interface TreeEntry {

    String name();

    Path relativePath();

    record Category(String name, Path relativePath, List<TreeEntry> children) implements TreeEntry {
    }

    record MacroEntry(String name, Path relativePath) implements TreeEntry {
    }

    /**
     * Flacht einen Baum aus {@link Store#listTree()} zur Liste aller enthaltenen Makros ab,
     * Kategorien rekursiv aufgelöst. Gemeinsam genutzt von {@code MainFrame} (Schritt-Zahlen
     * im Baum) und {@code ScheduleOverviewDialog} (Makro-Auswahl der Zeitplan-Übersicht), die
     * beide dieselbe Traversierung brauchten.
     */
    static List<MacroEntry> flattenMacros(List<TreeEntry> entries) {
        List<MacroEntry> result = new ArrayList<>();
        for (TreeEntry entry : entries) {
            if (entry instanceof MacroEntry macroEntry) {
                result.add(macroEntry);
            } else if (entry instanceof Category category) {
                result.addAll(flattenMacros(category.children()));
            }
        }
        return result;
    }
}
