package org.repeato.player;

import org.repeato.model.Macro;

import java.io.IOException;

/**
 * Lädt das Ziel eines {@code RUN_MACRO}-Verweises (`docs/plan.md` §27). Der Player kennt den
 * Store bewusst nicht (Architekturregeln 1/4) — die Ablage bedient diese Schnittstelle.
 *
 * <p>Ein fehlendes Ziel meldet {@link java.nio.file.NoSuchFileException}, ein ungültiger
 * Verweis {@link IllegalArgumentException}.
 */
@FunctionalInterface
public interface MacroResolver {

    Macro resolve(String macroPath) throws IOException;

    /** Für Player ohne Makro-Ablage: jeder Aufruf scheitert in der Vorprüfung. */
    MacroResolver NONE = macroPath -> {
        throw new IOException("keine Makro-Ablage angebunden");
    };
}
