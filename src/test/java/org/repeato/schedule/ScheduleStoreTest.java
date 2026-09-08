package org.repeato.schedule;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleStoreTest {

    @Test
    void leereListeWennNochKeineDateiExistiert(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);

        List<ScheduleEntry> entries = store.load();

        assertTrue(entries.isEmpty());
    }

    @Test
    void speichertUndLaedtEintraegeUnveraendert(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);
        DailySchedule daily = new DailySchedule();
        daily.id = "d1";
        daily.macroPath = "Test.macro.json";
        daily.time = LocalTime.parse("09:00");

        store.save(List.of(daily));
        List<ScheduleEntry> loaded = store.load();

        assertEquals(1, loaded.size());
        assertEquals("d1", loaded.get(0).id);
        assertTrue(Files.exists(tmp.resolve("schedule.json")));
    }

    @Test
    void leererLastCheckedAtWennNochNieGespeichert(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);

        assertTrue(store.loadLastCheckedAt().isEmpty());
    }

    @Test
    void lastCheckedAtBleibtBeimRundlaufUnveraendertUndIstUnabhaengigVonDenEintraegen(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);
        Instant checkedAt = Instant.parse("2026-09-08T07:00:00Z");

        store.saveLastCheckedAt(checkedAt);
        DailySchedule daily = new DailySchedule();
        daily.id = "d1";
        daily.macroPath = "Test.macro.json";
        daily.time = LocalTime.parse("09:00");
        store.save(List.of(daily));

        Optional<Instant> loaded = store.loadLastCheckedAt();
        assertEquals(checkedAt, loaded.orElseThrow());
        assertEquals(1, store.load().size());
    }
}
