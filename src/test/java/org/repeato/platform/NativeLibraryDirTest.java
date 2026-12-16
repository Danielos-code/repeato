package org.repeato.platform;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Wohin JNativeHook seine native Bibliothek entpackt (`docs/plan.md` §34): Standard ist der
 * Ordner des JARs — in einer installierten App ({@code /opt/repeato/lib/app}) nicht beschreibbar.
 */
class NativeLibraryDirTest {

    private static final Path HOME = Path.of("/home/a/.repeato");

    @Test
    void installierteAppEntpacktInVersionsordnerUnterRepeatoHome() {
        assertEquals(Optional.of(HOME.resolve("native/0.3.0")), NativeLibraryDir.resolve("0.3.0", HOME, null));
    }

    @Test
    void ohneAppVersionBleibtEsBeimJNativeHookStandard() {
        assertEquals(Optional.empty(), NativeLibraryDir.resolve(null, HOME, null));
    }

    @Test
    void leereAppVersionZaehltAlsNichtInstalliert() {
        assertEquals(Optional.empty(), NativeLibraryDir.resolve(" ", HOME, null));
    }

    @Test
    void vorhandeneEinstellungWirdRespektiert() {
        assertEquals(Optional.empty(), NativeLibraryDir.resolve("0.3.0", HOME, "/eigener/pfad"));
    }

    @Test
    void leereVorhandeneEinstellungZaehltNicht() {
        assertEquals(Optional.of(HOME.resolve("native/0.3.0")), NativeLibraryDir.resolve("0.3.0", HOME, ""));
    }
}
