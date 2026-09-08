package org.repeato.schedule;

import java.time.ZonedDateTime;

/**
 * Einspeisbare Uhr für den {@link Scheduler} (`docs/plan.md` §18) — bewusst ein drittes,
 * eigenes Zeit-Interface: {@link org.repeato.player.TimeSource} ist sleep-basiert (Wartezeiten),
 * {@link org.repeato.recorder.Clock} liefert nur {@code long millis()} für Zeitstempel-Differenzen.
 * Der Scheduler braucht Wochentag und Uhrzeit, also {@link ZonedDateTime}.
 */
public interface ScheduleClock {

    ZonedDateTime now();
}
