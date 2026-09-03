package org.repeato.recorder;

/**
 * Einspeisbare {@link Clock}-Attrappe für Recorder-/Compactor-Tests: liefert einen manuell
 * gesetzten Zeitstempel statt der echten Systemzeit (`docs/plan.md` §18).
 */
final class FakeClock implements Clock {

    private long now;

    void set(long millis) {
        this.now = millis;
    }

    void advance(long millis) {
        this.now += millis;
    }

    @Override
    public long millis() {
        return now;
    }
}
