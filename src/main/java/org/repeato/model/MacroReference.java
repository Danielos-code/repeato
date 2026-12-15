package org.repeato.model;

import java.nio.file.Path;

/**
 * Schreibweise eines Makro-Verweises (`docs/plan.md` §27): Pfad relativ zum
 * Makroverzeichnis, immer {@code /} als Trenner, mit Endung — dieselbe Form wie
 * {@code macroPath} in Zeitplänen und {@code macro} in {@code RUN_MACRO}-Schritten.
 *
 * <p>Liegt im Modell statt im Store, damit Player und UI die Schreibweise nutzen können,
 * ohne die Ablage zu kennen. Das Auflösen eines Verweises zu einer Datei samt
 * Sicherheitsprüfung bleibt Sache des Stores.
 */
public final class MacroReference {

    /** Dateiendung jedes Makros; der Dateiname ohne sie ist die Identität (`docs/plan.md` §12). */
    public static final String EXTENSION = ".macro.json";

    private MacroReference() {
    }

    /** Verweis auf das Makro unter {@code relativePath} (relativ zum Makroverzeichnis). */
    public static String of(Path relativePath) {
        return normalize(relativePath.toString());
    }

    /** Einheitliche Form — von Hand geschriebene {@code \}-Trenner zählen als {@code /}. */
    public static String normalize(String reference) {
        return reference.replace('\\', '/');
    }

    /** Anzeigeform: Kategoriepfad plus Name ohne Endung, z. B. {@code Büro/Login}. */
    public static String displayName(String reference) {
        String normalized = normalize(reference);
        return normalized.endsWith(EXTENSION)
                ? normalized.substring(0, normalized.length() - EXTENSION.length())
                : normalized;
    }
}
