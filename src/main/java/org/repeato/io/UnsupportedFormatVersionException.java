package org.repeato.io;

import java.io.IOException;

/**
 * Eine Makrodatei trägt eine {@code formatVersion}, die höher ist als die von dieser
 * Programmversion unterstützte. Laden wird verweigert statt geraten (`docs/plan.md` §5).
 */
public class UnsupportedFormatVersionException extends IOException {

    public UnsupportedFormatVersionException(int found, int supported) {
        super("Nicht unterstützte Formatversion " + found + " (diese Programmversion unterstützt bis "
                + "Version " + supported + "). Die Datei wurde vermutlich mit einer neueren "
                + "Repeato-Version erstellt.");
    }
}
