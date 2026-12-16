package org.repeato.platform;

import java.util.Locale;
import java.util.Map;

/**
 * Entscheidet, ob beim Start der Hinweis „Repeato braucht eine Xorg-Sitzung" erscheint
 * (`docs/plan.md` §34). Unter Wayland öffnet sich das Fenster, Aufnahme und Wiedergabe tun
 * aber stillschweigend nichts (§2) — mit dem {@code .deb} landet Repeato leicht auf einem
 * Standard-Ubuntu mit Wayland-Sitzung.
 */
public final class WaylandHint {

    private WaylandHint() {
    }

    /**
     * @param osName    Wert von {@code os.name}
     * @param env       Umgebungsvariablen
     * @param dismissed Nutzer hat „nicht mehr anzeigen" gewählt
     */
    public static boolean shouldShow(String osName, Map<String, String> env, boolean dismissed) {
        if (dismissed || !osName.toLowerCase(Locale.ROOT).contains("linux")) {
            return false;
        }
        return isWaylandSession(env);
    }

    /**
     * {@code XDG_SESSION_TYPE} ist maßgeblich; fehlt es (z. B. Start aus einer Shell ohne
     * systemd-Sitzung), verrät {@code WAYLAND_DISPLAY} die Wayland-Sitzung.
     */
    private static boolean isWaylandSession(Map<String, String> env) {
        String sessionType = env.getOrDefault("XDG_SESSION_TYPE", "").strip();
        if (!sessionType.isEmpty()) {
            return sessionType.equalsIgnoreCase("wayland");
        }
        return !env.getOrDefault("WAYLAND_DISPLAY", "").isBlank();
    }
}
