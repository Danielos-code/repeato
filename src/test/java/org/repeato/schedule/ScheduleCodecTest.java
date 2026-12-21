package org.repeato.schedule;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
        daily.active = false;
        daily.lastRunAt = OffsetDateTime.parse("2026-09-09T07:30:00+02:00");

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
        assertFalse(readDaily.active);
        assertEquals(daily.lastRunAt, readDaily.lastRunAt);

        WeeklySchedule readWeekly = assertInstanceOf(WeeklySchedule.class, read.entries.get(2));
        assertEquals(weekly.daysOfWeek, readWeekly.daysOfWeek);
        assertTrue(readWeekly.active);
        assertNull(readWeekly.lastRunAt);
    }

    @Test
    void alteDateiOhneActiveUndLastRunAtBekommtDefaults() throws IOException {
        String json = "{\"formatVersion\": 1, \"entries\": [{\"type\": \"DAILY\", \"id\": \"d1\", "
                + "\"macroPath\": \"Test.macro.json\", \"time\": \"09:00\"}]}";

        Schedule read = codec.readFromString(json);

        DailySchedule entry = assertInstanceOf(DailySchedule.class, read.entries.get(0));
        assertTrue(entry.active);
        assertNull(entry.lastRunAt);
    }

    @Test
    void zuNeueFormatVersionWirftAussagekraeftigeException() {
        String json = "{\"formatVersion\": 999, \"entries\": []}";

        assertTrue(org.junit.jupiter.api.Assertions.assertThrows(
                org.repeato.io.UnsupportedFormatVersionException.class,
                () -> codec.readFromString(json)).getMessage().contains("999"));
    }

    // --- Von Hand bearbeitete, unvollständige Dateien (`docs/plan.md` §38) --------------------

    @Test
    void leereDateiWirdVerstaendlichGemeldet() {
        for (String content : List.of("", "null")) {
            IOException ex = assertThrows(IOException.class, () -> codec.readFromString(content));
            assertEquals("Die Datei enthält keinen Zeitplan", ex.getMessage());
        }
    }

    @Test
    void fehlendeEintragslisteWirdLeer() throws IOException {
        assertEquals(List.of(), codec.readFromString("{\"entries\": null}").entries);
    }

    @Test
    void leereEintraegeWerdenUebergangen() throws IOException {
        Schedule read = codec.readFromString("{\"entries\": [null, {\"type\": \"DAILY\", \"id\": \"d1\"}]}");

        assertEquals(List.of("d1"), read.entries.stream().map(entry -> entry.id).toList());
    }
}
