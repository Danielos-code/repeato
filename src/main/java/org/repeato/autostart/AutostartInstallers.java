package org.repeato.autostart;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

/**
 * Wählt den passenden {@link AutostartInstaller} für die aktuelle Plattform
 * (`docs/plan.md` §13) — leer, wenn weder Windows noch Linux erkannt wird (z. B. macOS, für
 * das §13 keinen Autostart-Weg vorsieht).
 */
public final class AutostartInstallers {

    private static final Logger log = LoggerFactory.getLogger(AutostartInstallers.class);

    private AutostartInstallers() {
    }

    public static Optional<AutostartInstaller> forCurrentPlatform() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        // jpackage-Starter setzen diese Property auf ihren eigenen Pfad (`docs/plan.md` §34).
        AutostartCommand command = new AutostartCommand(System.getProperty("jpackage.app-path"), runningJarPath());
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            if (appData == null) {
                return Optional.empty();
            }
            Path startupFolder = Path.of(appData, "Microsoft", "Windows", "Start Menu", "Programs", "Startup");
            return Optional.of(new WindowsAutostartInstaller(startupFolder, command));
        }
        if (os.contains("nux") || os.contains("nix")) {
            Path home = Path.of(System.getProperty("user.home"));
            return Optional.of(new LinuxAutostartInstaller(home, command));
        }
        return Optional.empty();
    }

    /**
     * Pfad des laufenden Jars über die {@code CodeSource} der eigenen Klasse — bekannte
     * Einschränkung: verschiebt sich das Jar, muss Autostart neu aktiviert werden.
     */
    private static String runningJarPath() {
        try {
            return Path.of(AutostartInstallers.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI()).toString();
        } catch (URISyntaxException | NullPointerException e) {
            // Rückfall: Ohne CodeSource bleibt nur der Jar-Name, der im Arbeitsverzeichnis des
            // Autostarts liegen muss. Der Start der App scheitert daran nicht.
            log.warn("Pfad des laufenden Jars nicht ermittelbar, Autostart nutzt \"repeato.jar\"", e);
            return "repeato.jar";
        }
    }
}
