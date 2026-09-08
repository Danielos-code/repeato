package org.repeato.ui;

import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.ScheduleCalculator;
import org.repeato.schedule.ScheduleClock;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.SystemScheduleClock;
import org.repeato.schedule.WeeklySchedule;

import javax.swing.table.AbstractTableModel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Zeitplan-Liste eines einzelnen Makros im {@code ScheduleDialog} (`docs/plan.md` §13) — analog
 * {@link ActionTableModel}: reines Datenmodell, vollständig ohne Bildschirm testbar.
 */
public class ScheduleTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Typ", "Zeit", "Wann", "Nächster Lauf", "Status"};
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private List<ScheduleEntry> entries = new ArrayList<>();
    private Path macrosRoot;
    private final ScheduleCalculator calculator = new ScheduleCalculator();
    private final ScheduleClock clock = new SystemScheduleClock();

    public void setEntries(List<ScheduleEntry> entries) {
        this.entries = new ArrayList<>(entries);
        fireTableDataChanged();
    }

    /** Für die Verwaist-Prüfung (`docs/plan.md` §13) — {@code null} bedeutet "keine Prüfung möglich". */
    public void setMacrosRoot(Path macrosRoot) {
        this.macrosRoot = macrosRoot;
    }

    public ScheduleEntry getEntry(int row) {
        return entries.get(row);
    }

    public void delete(int row) {
        entries.remove(row);
        fireTableRowsDeleted(row, row);
    }

    public void addOrUpdate(ScheduleEntry entry) {
        int existingIndex = indexOfId(entry.id);
        if (existingIndex >= 0) {
            entries.set(existingIndex, entry);
            fireTableRowsUpdated(existingIndex, existingIndex);
        } else {
            entries.add(entry);
            fireTableRowsInserted(entries.size() - 1, entries.size() - 1);
        }
    }

    private int indexOfId(String id) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).id.equals(id)) {
                return i;
            }
        }
        return -1;
    }

    /** Unabhängige Kopie der aktuellen Liste, zum Speichern über {@code ScheduleStore}. */
    public List<ScheduleEntry> snapshot() {
        return new ArrayList<>(entries);
    }

    @Override
    public int getRowCount() {
        return entries.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int row, int column) {
        ScheduleEntry entry = entries.get(row);
        return switch (column) {
            case 0 -> typeLabel(entry);
            case 1 -> entry.time.toString();
            case 2 -> describeWhen(entry);
            case 3 -> describeNextRun(entry);
            case 4 -> isOrphaned(entry) ? "verwaist" : "";
            default -> "";
        };
    }

    private String typeLabel(ScheduleEntry entry) {
        return switch (entry) {
            case OnceSchedule ignored -> "EINMALIG";
            case DailySchedule ignored -> "TÄGLICH";
            case WeeklySchedule ignored -> "WÖCHENTLICH";
        };
    }

    private String describeWhen(ScheduleEntry entry) {
        return switch (entry) {
            case OnceSchedule once -> once.date.toString();
            case DailySchedule ignored -> "";
            case WeeklySchedule weekly -> weekly.daysOfWeek.stream()
                    .sorted()
                    .map(day -> day.getDisplayName(TextStyle.SHORT, Locale.GERMAN))
                    .collect(Collectors.joining(", "));
        };
    }

    private String describeNextRun(ScheduleEntry entry) {
        Optional<ZonedDateTime> next = calculator.nextOccurrence(entry, clock.now());
        return next.map(TIME_FORMAT::format).orElse("abgelaufen");
    }

    /**
     * Reine Anzeige-Prüfung, kein Scheduler-Ereignis (`docs/plan.md` §13) — verweist der
     * Eintrag auf kein mehr vorhandenes Makro?
     */
    private boolean isOrphaned(ScheduleEntry entry) {
        if (macrosRoot == null) {
            return false;
        }
        return !Files.exists(macrosRoot.resolve(entry.macroPath));
    }
}
