package org.repeato.schedule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Verwaltet {@code <root>/schedule.json} (`docs/plan.md` §13) — getrennt von den Makrodateien
 * unter {@code macros/}. Bewusst zustandslos: liest/schreibt immer die ganze Liste, wie
 * {@link org.repeato.store.Store} es für Makros tut; die Liste ist klein genug dafür.
 *
 * <p>Der {@code lastCheckedAt}-Zeitstempel für die Verpasst-Erkennung des {@link Scheduler}
 * liegt bewusst in einer eigenen Datei ({@code schedule-state.json}), nicht in {@code
 * schedule.json} selbst: Er wird bei jedem Tick geschrieben, während {@code schedule.json}
 * nur bei Nutzer-Änderungen im {@code ScheduleDialog} geschrieben wird — getrennte Dateien
 * vermeiden ein Read-Modify-Write zwischen UI-Thread und Scheduler-Thread auf derselben Datei.
 */
public class ScheduleStore {

    private final Path file;
    private final Path stateFile;
    private final ScheduleCodec codec = new ScheduleCodec();

    public ScheduleStore(Path root) {
        this.file = root.resolve("schedule.json");
        this.stateFile = root.resolve("schedule-state.json");
    }

    public synchronized List<ScheduleEntry> load() throws IOException {
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        return codec.read(file).entries;
    }

    public synchronized void save(List<ScheduleEntry> entries) throws IOException {
        Files.createDirectories(file.getParent());
        Schedule schedule = new Schedule();
        schedule.formatVersion = ScheduleCodec.CURRENT_FORMAT_VERSION;
        schedule.entries = entries;
        codec.write(file, schedule);
    }

    public synchronized Optional<Instant> loadLastCheckedAt() throws IOException {
        if (!Files.exists(stateFile)) {
            return Optional.empty();
        }
        return Optional.of(Instant.parse(Files.readString(stateFile).strip()));
    }

    public synchronized void saveLastCheckedAt(Instant instant) throws IOException {
        Files.createDirectories(stateFile.getParent());
        Files.writeString(stateFile, instant.toString());
    }
}
