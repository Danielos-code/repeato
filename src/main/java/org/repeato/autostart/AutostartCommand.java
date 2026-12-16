package org.repeato.autostart;

/**
 * Wie der Autostart-Eintrag Repeato startet (`docs/plan.md` §34). Eine per {@code jpackage}
 * installierte App hat kein {@code java} im {@code PATH} — die Runtime liegt gebündelt im
 * Installationsordner —, deshalb wird dann direkt der native Starter aufgerufen. Ohne Starter
 * (Entwickler-Start per {@code java -jar}) bleibt es beim Jar-Aufruf.
 *
 * @param launcherPath Pfad des {@code jpackage}-Starters oder {@code null}
 * @param jarPath      Pfad des laufenden Jars
 */
public record AutostartCommand(String launcherPath, String jarPath) {

    /** Leerer Starter-Pfad zählt als nicht vorhanden. */
    public AutostartCommand {
        if (launcherPath != null && launcherPath.isBlank()) {
            launcherPath = null;
        }
    }

    /** Wert der {@code Exec=}-Zeile einer {@code .desktop}-Datei. */
    public String linuxExec() {
        return launcherPath != null ? quote(launcherPath) : "java -jar " + quote(jarPath);
    }

    /** Zeile einer {@code .bat}-Datei; {@code javaw}, damit kein Konsolenfenster aufblitzt. */
    public String windowsBatLine() {
        String target = launcherPath != null ? quote(launcherPath) : "javaw -jar " + quote(jarPath);
        return "start \"\" " + target + "\r\n";
    }

    private static String quote(String path) {
        return "\"" + path + "\"";
    }
}
