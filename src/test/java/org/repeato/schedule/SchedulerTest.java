package org.repeato.schedule;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.repeato.store.Store;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchedulerTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    private static final Duration MISSED_THRESHOLD = Duration.ofMinutes(2);

    private Path root;
    private ScheduleStore scheduleStore;
    private Store macroStore;
    private FakeScheduleClock clock;
    private RecordingListener listener;

    @BeforeEach
    void setUp(@TempDir Path tmp) throws IOException {
        root = tmp;
        scheduleStore = new ScheduleStore(root);
        macroStore = new Store(root);
        macroStore.ensureInitialized();
        clock = new FakeScheduleClock();
        listener = new RecordingListener();
    }

    private ZonedDateTime at(String isoLocalDateTime) {
        return ZonedDateTime.of(java.time.LocalDateTime.parse(isoLocalDateTime), ZONE);
    }

    private void createMacroFile(String relativePath) throws IOException {
        Path absolute = macroStore.macrosRoot().resolve(relativePath);
        Files.createDirectories(absolute.getParent());
        Files.writeString(absolute, "{}");
    }

    private DailySchedule dailyEntry(String id, String macroPath, LocalTime time) {
        DailySchedule entry = new DailySchedule();
        entry.id = id;
        entry.macroPath = macroPath;
        entry.time = time;
        return entry;
    }

    @Test
    void ersterTickNachDemErstenStartLoestNochNichtsAusUndSetztNurDieBaseline() throws IOException {
        createMacroFile("Test.macro.json");
        scheduleStore.save(List.of(dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"))));
        clock.set(at("2026-09-08T08:00:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);

        scheduler.reload();
        scheduler.tick();

        assertTrue(listener.due.isEmpty());
        assertTrue(listener.missed.isEmpty());
    }

    @Test
    void faelligerLaufInnerhalbDesTickIntervallsLoestOnDueAus() throws IOException {
        createMacroFile("Test.macro.json");
        scheduleStore.save(List.of(dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"))));
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();

        assertEquals(1, listener.due.size());
        assertEquals("d1", listener.due.get(0).id);
        assertTrue(listener.missed.isEmpty());
    }

    @Test
    void grosseLueckeSeitDemLetztenTickWirdAlsVerpasstGemeldetUndNichtNachgeholt() throws IOException {
        createMacroFile("Test.macro.json");
        scheduleStore.save(List.of(dailyEntry("d1", "Test.macro.json", LocalTime.parse("03:00"))));
        clock.set(at("2026-09-07T20:00:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick(); // Baseline, App war "an"

        // App war lange zu — der nächste Tick findet erst am nächsten Vormittag statt
        clock.set(at("2026-09-08T09:00:00"));
        scheduler.tick();

        assertTrue(listener.due.isEmpty());
        assertEquals(1, listener.missed.size());
        assertEquals("d1", listener.missed.get(0).id);
    }

    @Test
    void verwaisterEintragLoestOnOrphanedStattOnDueAus() throws IOException {
        // Makro existiert bewusst nicht
        scheduleStore.save(List.of(dailyEntry("d1", "Fehlt.macro.json", LocalTime.parse("09:00"))));
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();

        assertTrue(listener.due.isEmpty());
        assertTrue(listener.missed.isEmpty());
        assertEquals(1, listener.orphaned.size());
        assertEquals("d1", listener.orphaned.get(0).id);
    }

    @Test
    void abgelaufenerEinmaligerEintragFeuertNurEinmal() throws IOException {
        createMacroFile("Test.macro.json");
        OnceSchedule once = new OnceSchedule();
        once.id = "o1";
        once.macroPath = "Test.macro.json";
        once.date = java.time.LocalDate.parse("2026-09-08");
        once.time = LocalTime.parse("09:00");
        scheduleStore.save(List.of(once));
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();
        clock.set(at("2026-09-08T09:20:00"));
        scheduler.tick();

        assertEquals(1, listener.due.size());
    }

    @Test
    void pausierterEintragLoestGarNichtsAus() throws IOException {
        createMacroFile("Test.macro.json");
        DailySchedule entry = dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"));
        entry.active = false;
        scheduleStore.save(List.of(entry));
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();

        assertTrue(listener.due.isEmpty());
        assertTrue(listener.missed.isEmpty());
        assertTrue(listener.orphaned.isEmpty());
    }

    @Test
    void onDueSetztLastRunAtUndPersistiertDurch() throws IOException {
        createMacroFile("Test.macro.json");
        scheduleStore.save(List.of(dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"))));
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();

        assertEquals(1, listener.due.size());
        assertEquals(at("2026-09-08T09:00:00").toOffsetDateTime(), listener.due.get(0).lastRunAt);

        List<ScheduleEntry> persisted = scheduleStore.load();
        assertEquals(at("2026-09-08T09:00:00").toOffsetDateTime(), persisted.get(0).lastRunAt);
    }

    @Test
    void reloadUebernimmtVomDialogGeaenderteEintraege() throws IOException {
        scheduleStore.save(List.of());
        clock.set(at("2026-09-08T08:00:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        createMacroFile("Test.macro.json");
        scheduleStore.save(List.of(dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"))));
        scheduler.reload();

        clock.set(at("2026-09-08T09:00:05"));
        scheduler.tick();

        assertEquals(1, listener.due.size());
    }

    // --- Laufzeitfehler dürfen den Zeitplaner nicht beenden (`docs/plan.md` §37, KI-2) --------

    /** {@code time} fehlt, z. B. nach Bearbeitung der {@code schedule.json} von Hand. */
    private DailySchedule brokenEntry(String id) {
        return dailyEntry(id, "Test.macro.json", null);
    }

    @Test
    void defekterEintragVerhindertDieUebrigenNicht() throws IOException {
        createMacroFile("Test.macro.json");
        scheduleStore.save(List.of(brokenEntry("kaputt"),
                dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"))));
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();

        assertEquals(List.of("d1"), listener.due.stream().map(e -> e.id).toList());
        assertEquals(List.of("kaputt"), listener.failed.stream().map(e -> e.id).toList());
    }

    @Test
    void defekterEintragWirdErstNachReloadErneutGemeldet() throws IOException {
        scheduleStore.save(List.of(brokenEntry("kaputt")));
        clock.set(at("2026-09-08T08:00:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();
        scheduler.tick();
        scheduler.tick();
        assertEquals(1, listener.failed.size());

        scheduler.reload();
        scheduler.tick();

        assertEquals(2, listener.failed.size());
    }

    @Test
    void fehlerImListenerBeendetDenZeitplanerNicht() throws IOException {
        createMacroFile("Test.macro.json");
        scheduleStore.save(List.of(dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"))));
        listener.throwOnDue = true;
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();
        assertEquals(1, listener.failed.size());

        listener.throwOnDue = false;
        clock.set(at("2026-09-09T08:59:50"));
        scheduler.tick();
        clock.set(at("2026-09-09T09:00:10"));
        scheduler.tick();

        assertEquals(1, listener.due.size());
    }

    @Test
    void fehlerBeimMeldenBeendetDenZeitplanerNicht() throws IOException {
        createMacroFile("Test.macro.json");
        scheduleStore.save(List.of(brokenEntry("kaputt"),
                dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"))));
        listener.throwOnFailed = true;
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(scheduleStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();

        assertEquals(1, listener.due.size());
    }

    @Test
    void laufzeitfehlerBeimSpeichernDesZeitstempelsBeendetDenZeitplanerNicht() throws IOException {
        createMacroFile("Test.macro.json");
        ScheduleStore failingStore = new ScheduleStore(root) {
            @Override
            public synchronized void saveLastCheckedAt(java.time.Instant instant) {
                throw new IllegalStateException("Testfehler");
            }
        };
        failingStore.save(List.of(dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"))));
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(failingStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();

        assertEquals(1, listener.due.size());
    }

    @Test
    void nichtSpeicherbarerZeitplanVerhindertDenFaelligenLaufNicht() throws IOException {
        createMacroFile("Test.macro.json");
        scheduleStore.save(List.of(dailyEntry("d1", "Test.macro.json", LocalTime.parse("09:00"))));
        ScheduleStore readOnlyStore = new ScheduleStore(root) {
            @Override
            public synchronized void save(List<ScheduleEntry> entries) throws IOException {
                throw new IOException("Testfehler");
            }
        };
        clock.set(at("2026-09-08T08:59:00"));
        Scheduler scheduler = new Scheduler(readOnlyStore, macroStore, clock, listener, MISSED_THRESHOLD);
        scheduler.reload();
        scheduler.tick();

        clock.set(at("2026-09-08T09:00:10"));
        scheduler.tick();

        assertEquals(1, listener.due.size());
    }

    private static final class RecordingListener implements Scheduler.Listener {
        final List<ScheduleEntry> due = new ArrayList<>();
        final List<ScheduleEntry> missed = new ArrayList<>();
        final List<ScheduleEntry> orphaned = new ArrayList<>();
        final List<ScheduleEntry> failed = new ArrayList<>();
        boolean throwOnDue;
        boolean throwOnFailed;

        @Override
        public void onDue(ScheduleEntry entry, Path macroRelativePath) {
            if (throwOnDue) {
                throw new IllegalStateException("Testfehler");
            }
            due.add(entry);
        }

        @Override
        public void onMissed(ScheduleEntry entry, ZonedDateTime scheduledFor) {
            missed.add(entry);
        }

        @Override
        public void onOrphaned(ScheduleEntry entry) {
            orphaned.add(entry);
        }

        @Override
        public void onFailed(ScheduleEntry entry, RuntimeException cause) {
            failed.add(entry);
            if (throwOnFailed) {
                throw new IllegalStateException("Testfehler");
            }
        }
    }
}
