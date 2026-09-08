package org.repeato.autostart;

/**
 * Legt einen plattformspezifischen Autostart-Eintrag an oder entfernt ihn wieder
 * (`docs/plan.md` §13) — ohne Administratorrechte, ohne Registry, im Dateimanager wieder
 * entfernbar. Reiner Adapter, keine Kernlogik (Architekturregel 4).
 */
public interface AutostartInstaller {

    boolean isEnabled();

    void enable() throws java.io.IOException;

    void disable() throws java.io.IOException;
}
