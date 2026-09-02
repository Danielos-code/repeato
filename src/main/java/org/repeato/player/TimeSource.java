package org.repeato.player;

/**
 * Einspeisbare Zeitquelle statt direktem {@code Thread.sleep} (`docs/plan.md` §18) — Tests
 * ersetzen sie durch eine Attrappe, die Aufrufe protokolliert statt real zu warten.
 * {@code sleep} muss auf {@code interrupt()} reagieren, damit der Not-Aus auch aus einer
 * langen Wartezeit sofort greift (`docs/plan.md` §9).
 */
public interface TimeSource {

    void sleep(long millis) throws InterruptedException;
}
