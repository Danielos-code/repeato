package org.repeato.recorder;

/**
 * Einspeisbare Zeitquelle für Zeitstempel und die Maus-Abtastschwelle bei der Aufnahme
 * (`docs/plan.md` §18) — Tests ersetzen sie durch eine Attrappe mit synthetischer Zeit,
 * damit weder {@link Recorder} noch {@link Compactor} echte Wartezeit brauchen.
 */
public interface Clock {

    long millis();
}
