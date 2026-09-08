package org.repeato.schedule;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleCodecTest {

    private final ScheduleCodec codec = new ScheduleCodec();

    @Test
    void rundlaufMitAllenDreiTypenBleibtVerlustfrei() throws IOException {
        Schedule schedule = new Schedule();
        schedule.formatVersion = ScheduleCodec.CURRENT_FORMAT_VERSION;

        OnceSchedule once = new OnceSchedule();
        once.id = "once-1";
        once.macroPath = "Kategorie/Test.macro.json";
        once.time = LocalTime.parse("09:00");
        once.date = LocalDate.parse("2026-09-10");

        DailySchedule daily = new DailySchedule();
        daily.id = "daily-1";
        daily.macroPath = "Test.macro.json";
        daily.time = LocalTime.parse("18:30");

        WeeklySchedule weekly = new WeeklySchedule();
        weekly.id = "weekly-1";
        weekly.macroPath = "Test.macro.json";
        weekly.time = LocalTime.parse("07:15");
        weekly.daysOfWeek = Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);

        schedule.entries = List.of(once, daily, weekly);

        String json = codec.writeToString(schedule);
        Schedule read = codec.readFromString(json);

        assertEquals(3, read.entries.size());
        OnceSchedule readOnce = assertInstanceOf(OnceSchedule.class, read.entries.get(0));
        assertEquals(once.date, readOnce.date);
        assertEquals(once.time, readOnce.time);
        assertEquals(once.macroPath, readOnce.macroPath);

        DailySchedule readDaily = assertInstanceOf(DailySchedule.class, read.entries.get(1));
        assertEquals(daily.time, readDaily.time);

        WeeklySchedule readWeekly = assertInstanceOf(WeeklySchedule.class, read.entries.get(2));
        assertEquals(weekly.daysOfWeek, readWeekly.daysOfWeek);
    }

    @Test
    void zuNeueFormatVersionWirftAussagekraeftigeException() {
        String json = "{\"formatVersion\": 999, \"entries\": []}";

        assertTrue(org.junit.jupiter.api.Assertions.assertThrows(
                org.repeato.io.UnsupportedFormatVersionException.class,
                () -> codec.readFromString(json)).getMessage().contains("999"));
    }
}
