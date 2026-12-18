package org.repeato.element;

import java.util.List;

/**
 * Zugang zum Baum der Bedienelemente aller Programme (`docs/plan.md` §36) — Port im Kern,
 * neben {@code InputSink}/{@code InputSource} (Architekturregel 2). Unter Linux die
 * AT-SPI-Anbindung, sonst {@link #NONE}. Implementierungen übersetzen nur.
 */
public interface ElementTree {

    /** Ist der Accessibility-Bus erreichbar? Ohne ihn wird nie gesucht. */
    boolean isAvailable();

    /** Programme am Bus, jeweils mit Rolle {@code application}. */
    List<Element> applications();

    /**
     * Systemweiter Schalter {@code org.a11y.Status.IsEnabled}. Ist er aus, melden sich manche
     * Programme (Firefox) gar nicht am Bus (`docs/plan.md` §35, Befund 6).
     */
    boolean isAccessibilityEnabled();

    /** Schaltet die Barrierefreiheit systemweit ein oder aus; wirkt nur für danach gestartete Programme. */
    void setAccessibilityEnabled(boolean enabled);

    /** Kein Accessibility-Bus — Windows, Tests ohne Bus, Verbindungsfehler. */
    ElementTree NONE = new ElementTree() {
        @Override
        public boolean isAvailable() {
            return false;
        }

        @Override
        public List<Element> applications() {
            return List.of();
        }

        @Override
        public boolean isAccessibilityEnabled() {
            return false;
        }

        @Override
        public void setAccessibilityEnabled(boolean enabled) {
            // nichts einzuschalten
        }
    };
}
