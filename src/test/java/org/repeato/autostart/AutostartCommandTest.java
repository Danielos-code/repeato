package org.repeato.autostart;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Befehlsauswahl für den Autostart-Eintrag (`docs/plan.md` §34): Ein {@code jpackage}-Starter
 * wird direkt gestartet, weil eine installierte App kein {@code java} im {@code PATH} hat;
 * ohne Starter bleibt es beim {@code java -jar}-Weg.
 */
class AutostartCommandTest {

    @Test
    void linuxStartetDenJpackageStarterDirektWennVorhanden() {
        AutostartCommand command = new AutostartCommand("/opt/repeato/bin/Repeato", "/opt/repeato/lib/app/repeato.jar");

        assertEquals("\"/opt/repeato/bin/Repeato\"", command.linuxExec());
    }

    @Test
    void linuxNutztJavaJarOhneStarter() {
        AutostartCommand command = new AutostartCommand(null, "/home/a/repeato.jar");

        assertEquals("java -jar \"/home/a/repeato.jar\"", command.linuxExec());
    }

    @Test
    void leererStarterPfadZaehltAlsNichtVorhanden() {
        AutostartCommand command = new AutostartCommand("  ", "/home/a/repeato.jar");

        assertEquals("java -jar \"/home/a/repeato.jar\"", command.linuxExec());
    }

    @Test
    void linuxPfadMitLeerzeichenBleibtEinArgument() {
        AutostartCommand command = new AutostartCommand(null, "/home/a/Meine Programme/repeato.jar");

        assertEquals("java -jar \"/home/a/Meine Programme/repeato.jar\"", command.linuxExec());
    }

    @Test
    void windowsStartetDenJpackageStarterDirektWennVorhanden() {
        AutostartCommand command = new AutostartCommand(
                "C:\\Users\\a\\AppData\\Local\\Repeato\\Repeato.exe", "C:\\Users\\a\\AppData\\Local\\Repeato\\app\\repeato.jar");

        assertEquals("start \"\" \"C:\\Users\\a\\AppData\\Local\\Repeato\\Repeato.exe\"\r\n", command.windowsBatLine());
    }

    @Test
    void windowsNutztJavawJarOhneStarter() {
        AutostartCommand command = new AutostartCommand(null, "C:\\Tools\\Mein Ordner\\repeato.jar");

        assertEquals("start \"\" javaw -jar \"C:\\Tools\\Mein Ordner\\repeato.jar\"\r\n", command.windowsBatLine());
    }
}
