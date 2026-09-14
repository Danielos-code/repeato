package org.repeato.ui;

import org.junit.jupiter.api.Test;
import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.WeeklySchedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Gemeinsame Klartext-Beschreibung eines Zeitplan-Eintrags (S-UI3, `docs/plan.md` §26) —
 * genutzt vom Vorwarnfenster (Mockup 1d) und von {@link ScheduleTableModel}.
 */
class ScheduleTextTest {

    @Test
    void beschreibtTaeglich() {
        DailySchedule daily = new DailySchedule();
        daily.time = LocalTime.parse("07:30");

        assertEquals("täglich 07:30", ScheduleText.describe(daily));
    }

    @Test
    void beschreibtWoechentlichMitKurzenTagesnamen() {
        WeeklySchedule weekly = new WeeklySchedule();
        weekly.time = LocalTime.parse("06:00");
        weekly.daysOfWeek = Set.of(DayOfWeek.WEDNESDAY, DayOfWeek.MONDAY);

        assertEquals("wöchentlich Mo., Mi. · 06:00", ScheduleText.describe(weekly));
    }

    @Test
    void beschreibtEinmaligMitDatum() {
        OnceSchedule once = new OnceSchedule();
        once.time = LocalTime.parse("06:00");
        once.date = LocalDate.of(2026, 9, 16);

        assertEquals("einmalig 16.09.2026 06:00", ScheduleText.describe(once));
    }

    /** Ein wöchentlicher Eintrag ohne Tage ist über die UI nicht anlegbar, aber von Hand editierbar. */
    @Test
    void beschreibtWoechentlichOhneTageOhneLeerenTrenner() {
        WeeklySchedule weekly = new WeeklySchedule();
        weekly.time = LocalTime.parse("06:00");
        weekly.daysOfWeek = Set.of();

        assertEquals("wöchentlich 06:00", ScheduleText.describe(weekly));
    }

    /** Von Hand editierbare Zeitplan-Datei (`docs/plan.md` §12/§13): fehlende Felder dürfen nicht "null" anzeigen. */
    @Test
    void vertraegtFehlendeTageUndFehlendesDatum() {
        WeeklySchedule weekly = new WeeklySchedule();
        weekly.time = LocalTime.parse("06:00");
        weekly.daysOfWeek = null;
        OnceSchedule once = new OnceSchedule();
        once.time = LocalTime.parse("06:00");
        once.date = null;

        assertEquals("wöchentlich 06:00", ScheduleText.describe(weekly));
        assertEquals("", ScheduleText.describeWhen(weekly));
        assertEquals("einmalig 06:00", ScheduleText.describe(once));
        assertEquals("", ScheduleText.describeWhen(once));
    }

    @Test
    void liefertTypbezeichnungFuerDieTabelle() {
        assertEquals("TÄGLICH", ScheduleText.typeLabel(new DailySchedule()));
        assertEquals("WÖCHENTLICH", ScheduleText.typeLabel(new WeeklySchedule()));
        assertEquals("EINMALIG", ScheduleText.typeLabel(new OnceSchedule()));
    }

    @Test
    void liefertWannSpalteFuerDieTabelle() {
        OnceSchedule once = new OnceSchedule();
        once.date = LocalDate.of(2026, 9, 16);
        WeeklySchedule weekly = new WeeklySchedule();
        weekly.daysOfWeek = Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);

        assertEquals("2026-09-16", ScheduleText.describeWhen(once));
        assertEquals("Mo., Mi.", ScheduleText.describeWhen(weekly));
        assertEquals("", ScheduleText.describeWhen(new DailySchedule()));
    }
}
