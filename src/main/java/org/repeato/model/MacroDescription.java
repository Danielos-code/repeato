package org.repeato.model;

/** Normalisierung der Makro-Beschreibung aus Dialog-Eingaben (`docs/plan.md` §29). */
public final class MacroDescription {

    private MacroDescription() {
    }

    /** Trimmt; leer oder {@code null} → {@code null}, damit das Feld in der Datei ganz entfällt. */
    public static String normalize(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        return input.trim();
    }
}
