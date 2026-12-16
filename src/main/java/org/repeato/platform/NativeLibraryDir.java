package org.repeato.platform;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Entpackordner für JNativeHooks native Bibliothek (`docs/plan.md` §34). JNativeHook entpackt
 * standardmäßig neben das JAR — in einer installierten App ({@code /opt/repeato/lib/app})
 * gehört der Ordner root, das Entpacken scheitert. Dann geht es stattdessen nach
 * {@code ~/.repeato/native/<version>}: JNativeHook überschreibt eine vorhandene Datei nie,
 * der Versionsordner verhindert, dass nach einem Update die alte Bibliothek geladen wird.
 */
public final class NativeLibraryDir {

    /** System-Property, über die JNativeHook den Entpackordner liest. */
    public static final String PROPERTY = "jnativehook.lib.path";

    private NativeLibraryDir() {
    }

    /**
     * @param appVersion   {@code jpackage.app-version} — nur in installierten Apps gesetzt
     * @param repeatoHome  {@code ~/.repeato}
     * @param existing     bereits gesetzter Wert von {@link #PROPERTY}, hat Vorrang
     * @return zu setzender Ordner, leer = JNativeHook-Standard beibehalten (Entwicklerbetrieb)
     */
    public static Optional<Path> resolve(String appVersion, Path repeatoHome, String existing) {
        boolean installed = appVersion != null && !appVersion.isBlank();
        boolean overridden = existing != null && !existing.isBlank();
        if (!installed || overridden) {
            return Optional.empty();
        }
        return Optional.of(repeatoHome.resolve("native").resolve(appVersion.strip()));
    }
}
