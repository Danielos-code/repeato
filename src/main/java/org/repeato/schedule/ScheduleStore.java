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

    /** Einträge, die auf das Makro {@code macroRelativePath} zeigen (`docs/plan.md` §28). */
    public synchronized List<ScheduleEntry> entriesForMacro(Path macroRelativePath) throws IOException {
        return load().stream().filter(e -> pointsTo(e, macroRelativePath)).toList();
    }

    /** Entfernt alle Einträge des Makros; schreibt nur, wenn sich etwas ändert. Liefert die Anzahl. */
    public synchronized int removeForMacro(Path macroRelativePath) throws IOException {
        List<ScheduleEntry> entries = load();
        List<ScheduleEntry> kept = new ArrayList<>(entries);
        kept.removeIf(e -> pointsTo(e, macroRelativePath));
        int removed = entries.size() - kept.size();
        if (removed > 0) {
            save(kept);
        }
        return removed;
    }

    /**
     * Lenkt die Einträge eines umbenannten/verschobenen Makros auf den neuen Pfad um — sonst
     * zeigen sie ins Leere und der {@link Scheduler} überspringt sie stillschweigend. Schreibt
     * nur, wenn sich etwas ändert. Liefert die Anzahl.
     */
    public synchronized int retarget(Path oldMacroRelativePath, Path newMacroRelativePath) throws IOException {
        List<ScheduleEntry> entries = load();
        String newMacroPath = normalize(newMacroRelativePath.toString());
        int retargeted = 0;
        for (ScheduleEntry entry : entries) {
            if (pointsTo(entry, oldMacroRelativePath)) {
                entry.macroPath = newMacroPath;
                retargeted++;
            }
        }
        if (retargeted > 0) {
            save(entries);
        }
        return retargeted;
    }

    /**
     * Vergleich über normalisierte Trenner, weil {@code macroPath} je nach Plattform, auf der
     * der Eintrag angelegt wurde, Backslash oder {@code /} enthält.
     */
    private static boolean pointsTo(ScheduleEntry entry, Path macroRelativePath) {
        return normalize(entry.macroPath).equals(normalize(macroRelativePath.toString()));
    }

    private static String normalize(String macroPath) {
        return macroPath.replace('\\', '/');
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
