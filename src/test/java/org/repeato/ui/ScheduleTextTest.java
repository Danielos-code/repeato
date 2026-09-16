package org.repeato.ui;

import org.junit.jupiter.api.Test;
import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.WeeklySchedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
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

    @Test
    void liefertZeitplanTypZusammenfassungOhneUhrzeit() {
        DailySchedule daily = new DailySchedule();
        OnceSchedule once = new OnceSchedule();
        WeeklySchedule weeklyWithDays = new WeeklySchedule();
        weeklyWithDays.daysOfWeek = Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);
        WeeklySchedule weeklyWithoutDays = new WeeklySchedule();
        weeklyWithoutDays.daysOfWeek = Set.of();

        assertEquals("täglich", ScheduleText.repeatSummary(daily));
        assertEquals("einmalig", ScheduleText.repeatSummary(once));
        assertEquals("wöchentlich · Mo., Mi.", ScheduleText.repeatSummary(weeklyWithDays));
        assertEquals("wöchentlich", ScheduleText.repeatSummary(weeklyWithoutDays));
    }

    // Referenz: 2026-09-16 ist ein Mittwoch, laufende Woche daher 14.09.–20.09.2026.
    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    private final ZonedDateTime now = ZonedDateTime.of(2026, 9, 16, 10, 0, 0, 0, ZONE);

    @Test
    void relativeDateNenntHeuteGesternMorgen() {
        assertEquals("heute", ScheduleText.relativeDate(now, now));
        assertEquals("gestern", ScheduleText.relativeDate(now.minusDays(1), now));
        assertEquals("morgen", ScheduleText.relativeDate(now.plusDays(1), now));
    }

    @Test
    void relativeDateNenntWochentagInnerhalbDerLaufendenWoche() {
        assertEquals("Fr. 18.09.", ScheduleText.relativeDate(now.plusDays(2), now));
        assertEquals("Mo. 14.09.", ScheduleText.relativeDate(now.minusDays(2), now));
    }

    @Test
    void relativeDateNenntNurDasDatumAusserhalbDerLaufendenWoche() {
        assertEquals("21.09.", ScheduleText.relativeDate(now.plusDays(5), now));
        assertEquals("11.09.", ScheduleText.relativeDate(now.minusDays(5), now));
    }
}
