package org.repeato.schedule;

import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.Optional;

/**
 * Berechnet den nächsten Ausführungszeitpunkt eines {@link ScheduleEntry} ab einem
 * gegebenen Zeitpunkt (`docs/plan.md` §13, §18) — reine Funktion, kein Zustand.
 */
public class ScheduleCalculator {

    /**
     * Hat der Eintrag alles, was seine Wiederholungsart braucht? Der Dialog stellt das sicher,
     * eine von Hand bearbeitete {@code schedule.json} nicht (`docs/plan.md` §38).
     */
    public static boolean isComplete(ScheduleEntry entry) {
        return entry.time != null && switch (entry) {
            case OnceSchedule once -> once.date != null;
            case DailySchedule ignored -> true;
            case WeeklySchedule weekly -> weekly.daysOfWeek != null && !weekly.daysOfWeek.isEmpty();
        };
    }

    public Optional<ZonedDateTime> nextOccurrence(ScheduleEntry entry, ZonedDateTime from) {
        return switch (entry) {
            case OnceSchedule once -> {
                ZonedDateTime at = from.with(once.date).with(once.time);
                yield at.isBefore(from) ? Optional.empty() : Optional.of(at);
            }
            case DailySchedule daily -> {
                ZonedDateTime today = from.with(daily.time);
                yield Optional.of(today.isBefore(from) ? today.plusDays(1) : today);
            }
            case WeeklySchedule weekly -> nextWeeklyOccurrence(weekly, from);
        };
    }

    /** Leer ohne ausgewählten Wochentag — möglich, wenn {@code schedule.json} von Hand bearbeitet wurde. */
    private Optional<ZonedDateTime> nextWeeklyOccurrence(WeeklySchedule weekly, ZonedDateTime from) {
        if (weekly.daysOfWeek == null) {
            return Optional.empty();
        }
        ZonedDateTime candidate = from.with(weekly.time);
        for (int offset = 0; offset <= 7; offset++) {
            ZonedDateTime day = candidate.plusDays(offset);
            DayOfWeek dayOfWeek = day.getDayOfWeek();
            if (weekly.daysOfWeek.contains(dayOfWeek) && !day.isBefore(from)) {
                return Optional.of(day);
            }
        }
        return Optional.empty();
    }
}
