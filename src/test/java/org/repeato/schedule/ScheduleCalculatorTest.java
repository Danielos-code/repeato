package org.repeato.schedule;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleCalculatorTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");

    private final ScheduleCalculator calculator = new ScheduleCalculator();

    private ZonedDateTime at(String isoLocalDateTime) {
        return ZonedDateTime.of(java.time.LocalDateTime.parse(isoLocalDateTime), ZONE);
    }

    @Test
    void einmaligerStartInDerZukunftLiefertGenauDiesenZeitpunkt() {
        OnceSchedule schedule = new OnceSchedule();
        schedule.date = LocalDate.parse("2026-09-10");
        schedule.time = LocalTime.parse("14:30");

        Optional<ZonedDateTime> next = calculator.nextOccurrence(schedule, at("2026-09-08T09:00:00"));

        assertEquals(at("2026-09-10T14:30:00"), next.orElseThrow());
    }

    @Test
    void einmaligerStartInDerVergangenheitLiefertNichts() {
        OnceSchedule schedule = new OnceSchedule();
        schedule.date = LocalDate.parse("2026-09-01");
        schedule.time = LocalTime.parse("14:30");

        Optional<ZonedDateTime> next = calculator.nextOccurrence(schedule, at("2026-09-08T09:00:00"));

        assertTrue(next.isEmpty());
    }

    @Test
    void taeglicherStartHeuteNochBevorstehendLiefertHeute() {
        DailySchedule schedule = new DailySchedule();
        schedule.time = LocalTime.parse("14:30");

        Optional<ZonedDateTime> next = calculator.nextOccurrence(schedule, at("2026-09-08T09:00:00"));

        assertEquals(at("2026-09-08T14:30:00"), next.orElseThrow());
    }

    @Test
    void taeglicherStartHeuteBereitsVorbeiLiefertMorgen() {
        DailySchedule schedule = new DailySchedule();
        schedule.time = LocalTime.parse("08:00");

        Optional<ZonedDateTime> next = calculator.nextOccurrence(schedule, at("2026-09-08T09:00:00"));

        assertEquals(at("2026-09-09T08:00:00"), next.orElseThrow());
    }

    @Test
    void woechentlicherStartWaehltDenNaechstenPassendenWochentag() {
        // 2026-09-08 ist ein Dienstag
        WeeklySchedule schedule = new WeeklySchedule();
        schedule.time = LocalTime.parse("10:00");
        schedule.daysOfWeek = Set.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);

        Optional<ZonedDateTime> next = calculator.nextOccurrence(schedule, at("2026-09-08T09:00:00"));

        // nächster Freitag ab Dienstag 2026-09-08 ist der 2026-09-11
        assertEquals(at("2026-09-11T10:00:00"), next.orElseThrow());
    }

    @Test
    void woechentlicherStartAmHeutigenTagAberUhrzeitSchonVorbeiSpringtEineWocheWeiter() {
        // 2026-09-08 ist ein Dienstag
        WeeklySchedule schedule = new WeeklySchedule();
        schedule.time = LocalTime.parse("08:00");
        schedule.daysOfWeek = Set.of(DayOfWeek.TUESDAY);

        Optional<ZonedDateTime> next = calculator.nextOccurrence(schedule, at("2026-09-08T09:00:00"));

        assertEquals(at("2026-09-15T08:00:00"), next.orElseThrow());
    }

    @Test
    void woechentlicherStartAmHeutigenTagUhrzeitNochBevorstehendLiefertHeute() {
        WeeklySchedule schedule = new WeeklySchedule();
        schedule.time = LocalTime.parse("18:00");
        schedule.daysOfWeek = Set.of(DayOfWeek.TUESDAY);

        Optional<ZonedDateTime> next = calculator.nextOccurrence(schedule, at("2026-09-08T09:00:00"));

        assertEquals(at("2026-09-08T18:00:00"), next.orElseThrow());
    }

    /** Nur über eine von Hand bearbeitete {@code schedule.json} möglich — der Dialog verhindert es. */
    @Test
    void woechentlicherStartOhneWochentagLiefertNichts() {
        WeeklySchedule schedule = new WeeklySchedule();
        schedule.time = LocalTime.parse("18:00");
        schedule.daysOfWeek = Set.of();

        assertTrue(calculator.nextOccurrence(schedule, at("2026-09-08T09:00:00")).isEmpty());
    }

    @Test
    void woechentlicherStartMitFehlendemWochentagFeldLiefertNichts() {
        WeeklySchedule schedule = new WeeklySchedule();
        schedule.time = LocalTime.parse("18:00");
        schedule.daysOfWeek = null;

        assertTrue(calculator.nextOccurrence(schedule, at("2026-09-08T09:00:00")).isEmpty());
    }

    // --- Vollständigkeit (`docs/plan.md` §38) ----------------------------------------------------

    @Test
    void taeglicherEintragBrauchtNurEineUhrzeit() {
        DailySchedule entry = new DailySchedule();
        assertFalse(ScheduleCalculator.isComplete(entry));

        entry.time = LocalTime.parse("09:00");
        assertTrue(ScheduleCalculator.isComplete(entry));
    }

    @Test
    void einmaligerEintragBrauchtUhrzeitUndDatum() {
        OnceSchedule entry = new OnceSchedule();
        entry.time = LocalTime.parse("09:00");
        assertFalse(ScheduleCalculator.isComplete(entry));

        entry.date = LocalDate.parse("2026-09-08");
        assertTrue(ScheduleCalculator.isComplete(entry));

        entry.time = null;
        assertFalse(ScheduleCalculator.isComplete(entry));
    }

    @Test
    void woechentlicherEintragBrauchtUhrzeitUndMindestensEinenTag() {
        WeeklySchedule entry = new WeeklySchedule();
        entry.time = LocalTime.parse("09:00");
        assertFalse(ScheduleCalculator.isComplete(entry));

        entry.daysOfWeek = Set.of();
        assertFalse(ScheduleCalculator.isComplete(entry));

        entry.daysOfWeek = Set.of(DayOfWeek.MONDAY);
        assertTrue(ScheduleCalculator.isComplete(entry));
    }
}
