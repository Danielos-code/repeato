package org.repeato.player;

/**
 * Einspeisbare Zeitquelle statt direktem {@code Thread.sleep} (`docs/plan.md` §18) — Tests
 * ersetzen sie durch eine Attrappe, die Aufrufe protokolliert statt real zu warten.
 * {@code sleep} muss auf {@code interrupt()} reagieren, damit der Not-Aus auch aus einer
 * langen Wartezeit sofort greift (`docs/plan.md` §9).
 */
public interface TimeSource {

    void sleep(long millis) throws InterruptedException;

    /**
     * Monotone Uhr in ms, für Fristen wie den Such-Timeout von {@code CLICK_ELEMENT}
     * (`docs/plan.md` §36). Nur Differenzen sind aussagekräftig.
     */
    default long millis() {
        return System.nanoTime() / 1_000_000;
    }
}
