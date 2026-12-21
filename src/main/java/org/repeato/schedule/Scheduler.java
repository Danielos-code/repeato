package org.repeato.schedule;

import org.repeato.store.Store;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Kernlogik des Zeitplans (`docs/plan.md` §13) — komplett ohne Swing (Architekturregel 1).
 * Entscheidet bei jedem {@link #tick()}, ob ein Eintrag fällig, verpasst oder verwaist ist.
 * Die Unterscheidung fällig/verpasst hängt allein davon ab, wie lange der letzte Tick her ist
 * ({@code lastCheckedAt}, persistiert über {@link ScheduleStore}) — normale Tick-Abstände
 * (Sekunden) sind fällig, große Lücken (App war zu, Rechner hat geschlafen) sind verpasst und
 * werden **nicht** nachgeholt, nur einmalig gemeldet.
 */
public class Scheduler {

    private static final Logger log = LoggerFactory.getLogger(Scheduler.class);

    /** Reagiert auf Scheduler-Ereignisse — von der UI implementiert (Vorwarnfenster, Logging). */
    public interface Listener {
        void onDue(ScheduleEntry entry, Path macroRelativePath);

        void onMissed(ScheduleEntry entry, ZonedDateTime scheduledFor);

        void onOrphaned(ScheduleEntry entry);

        /** Der Eintrag ließ sich nicht prüfen oder starten — höchstens einmal je {@link #reload()}. */
        void onFailed(ScheduleEntry entry, RuntimeException cause);
    }

    private final ScheduleStore scheduleStore;
    private final Store macroStore;
    private final ScheduleClock clock;
    private final Listener listener;
    private final Duration missedThreshold;
    private final ScheduleCalculator calculator = new ScheduleCalculator();

    private List<ScheduleEntry> entries = List.of();
    private Instant lastCheckedAt;

    /** Schon gemeldete defekte Einträge; über die Instanz, weil eine {@code id} von Hand fehlen kann. */
    private final Set<ScheduleEntry> reportedFailures = Collections.newSetFromMap(new IdentityHashMap<>());

    public Scheduler(ScheduleStore scheduleStore, Store macroStore, ScheduleClock clock,
                      Listener listener, Duration missedThreshold) {
        this.scheduleStore = scheduleStore;
        this.macroStore = macroStore;
        this.clock = clock;
        this.listener = listener;
        this.missedThreshold = missedThreshold;
    }

    /** Liest den Zeitplan neu ein — beim Start und nach jeder Änderung im {@code ScheduleDialog}. */
    public synchronized void reload() throws IOException {
        entries = scheduleStore.load();
        reportedFailures.clear();
        lastCheckedAt = scheduleStore.loadLastCheckedAt().orElse(null);
    }

    /**
     * Einmal aufzurufen pro Prüfintervall. Kein interner Thread — der Aufrufer (in `Main`) treibt
     * die Taktung über einen einfachen {@code ScheduledExecutorService}. Der beendet eine Aufgabe
     * nach einer Exception ohne Meldung, deshalb bleiben Laufzeitfehler hier (`docs/plan.md` §37).
     */
    public synchronized void tick() {
        ZonedDateTime now = clock.now();
        if (lastCheckedAt != null) {
            ZonedDateTime from = lastCheckedAt.atZone(now.getZone());
            for (ScheduleEntry entry : entries) {
                checkEntrySafely(entry, from, now);
            }
        }
        lastCheckedAt = now.toInstant();
        try {
            scheduleStore.saveLastCheckedAt(lastCheckedAt);
        } catch (IOException | RuntimeException e) {
            log.warn("Zeitstempel des letzten Zeitplan-Checks konnte nicht gespeichert werden", e);
        }
    }

    /** Ein defekter Eintrag darf weder die übrigen Einträge noch die folgenden Ticks verhindern. */
    private void checkEntrySafely(ScheduleEntry entry, ZonedDateTime from, ZonedDateTime now) {
        try {
            checkEntry(entry, from, now);
        } catch (RuntimeException e) {
            if (reportedFailures.add(entry)) {
                log.warn("Zeitplan-Eintrag {} ({}) ist fehlerhaft und wird übersprungen", entry.id, entry.macroPath, e);
                notifyFailed(entry, e);
            }
        }
    }

    private void notifyFailed(ScheduleEntry entry, RuntimeException cause) {
        try {
            listener.onFailed(entry, cause);
        } catch (RuntimeException e) {
            log.warn("Fehlerhafter Zeitplan-Eintrag {} konnte nicht gemeldet werden", entry.id, e);
        }
    }

    private void checkEntry(ScheduleEntry entry, ZonedDateTime from, ZonedDateTime now) {
        if (!entry.active) {
            return;
        }
        Optional<ZonedDateTime> occurrence = calculator.nextOccurrence(entry, from);
        if (occurrence.isEmpty() || occurrence.get().isAfter(now)) {
            return;
        }
        ZonedDateTime scheduledFor = occurrence.get();
        if (!macroExists(entry)) {
            log.warn("Zeitplan-Eintrag {} verweist auf ein fehlendes Makro: {}", entry.id, entry.macroPath);
            listener.onOrphaned(entry);
            return;
        }
        Duration gap = Duration.between(scheduledFor, now);
        if (gap.compareTo(missedThreshold) > 0) {
            log.info("Verpasster Zeitplan-Lauf {} (geplant für {}) wird übersprungen, nicht nachgeholt",
                    entry.id, scheduledFor);
            listener.onMissed(entry, scheduledFor);
        } else {
            entry.lastRunAt = scheduledFor.toOffsetDateTime();
            persistEntries();
            listener.onDue(entry, Path.of(entry.macroPath));
        }
    }

    private void persistEntries() {
        try {
            scheduleStore.save(entries);
        } catch (IOException e) {
            log.warn("Zeitplan konnte nach einem ausgelösten Lauf nicht aktualisiert werden (lastRunAt)", e);
        }
    }

    private boolean macroExists(ScheduleEntry entry) {
        return Files.exists(macroStore.macrosRoot().resolve(entry.macroPath));
    }
}
