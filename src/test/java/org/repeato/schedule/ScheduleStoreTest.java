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

    // --- Makro löschen (`docs/plan.md` §28) ----------------------------------------------

    private static DailySchedule daily(String id, String macroPath) {
        DailySchedule daily = new DailySchedule();
        daily.id = id;
        daily.macroPath = macroPath;
        daily.time = LocalTime.parse("09:00");
        return daily;
    }

    @Test
    void findetEintraegeEinesMakrosUnabhaengigVomPfadtrenner(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);
        store.save(List.of(
                daily("a", "Buchhaltung\\rechnung.macro.json"),
                daily("b", "Buchhaltung/rechnung.macro.json"),
                daily("c", "Buchhaltung/andere.macro.json"),
                daily("d", "rechnung.macro.json")));

        List<ScheduleEntry> found = store.entriesForMacro(Path.of("Buchhaltung", "rechnung.macro.json"));

        assertEquals(List.of("a", "b"), found.stream().map(e -> e.id).toList());
    }

    @Test
    void entferntNurDieEintraegeDesMakrosUndMeldetDieAnzahl(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);
        store.save(List.of(
                daily("a", "Buchhaltung/rechnung.macro.json"),
                daily("c", "Buchhaltung/andere.macro.json"),
                daily("b", "Buchhaltung/rechnung.macro.json")));

        int removed = store.removeForMacro(Path.of("Buchhaltung", "rechnung.macro.json"));

        assertEquals(2, removed);
        assertEquals(List.of("c"), store.load().stream().map(e -> e.id).toList());
    }

    @Test
    void schreibtNichtsWennKeinEintragBetroffenIst(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);

        int removed = store.removeForMacro(Path.of("rechnung.macro.json"));

        assertEquals(0, removed);
        assertTrue(Files.notExists(tmp.resolve("schedule.json")));
    }

    // --- Makro umbenennen/verschieben ----------------------------------------------------

    @Test
    void lenktEintraegeAufDenNeuenPfadUmUnabhaengigVomAltenTrenner(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);
        store.save(List.of(
                daily("a", "Buchhaltung\\rechnung.macro.json"),
                daily("b", "Buchhaltung/andere.macro.json"),
                daily("c", "Buchhaltung/rechnung.macro.json")));

        int retargeted = store.retarget(Path.of("Buchhaltung", "rechnung.macro.json"),
                Path.of("Archiv", "2026", "rechnung-alt.macro.json"));

        assertEquals(2, retargeted);
        assertEquals(List.of("Archiv/2026/rechnung-alt.macro.json", "Buchhaltung/andere.macro.json",
                        "Archiv/2026/rechnung-alt.macro.json"),
                store.load().stream().map(e -> e.macroPath).toList());
    }

    @Test
    void umlenkenBehaeltIdZeitUndAktivStatus(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);
        DailySchedule pausiert = daily("a", "rechnung.macro.json");
        pausiert.active = false;
        store.save(List.of(pausiert));

        store.retarget(Path.of("rechnung.macro.json"), Path.of("neu.macro.json"));

        ScheduleEntry loaded = store.load().get(0);
        assertEquals("a", loaded.id);
        assertEquals(LocalTime.parse("09:00"), loaded.time);
        assertEquals(false, loaded.active);
    }

    @Test
    void umlenkenSchreibtNichtsWennKeinEintragBetroffenIst(@TempDir Path tmp) throws IOException {
        ScheduleStore store = new ScheduleStore(tmp);

        int retargeted = store.retarget(Path.of("alt.macro.json"), Path.of("neu.macro.json"));

        assertEquals(0, retargeted);
        assertTrue(Files.notExists(tmp.resolve("schedule.json")));
    }
}
