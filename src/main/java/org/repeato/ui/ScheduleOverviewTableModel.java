package org.repeato.ui;

import org.repeato.schedule.ScheduleCalculator;
import org.repeato.schedule.ScheduleClock;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.SystemScheduleClock;
import org.repeato.store.Store;

import javax.swing.table.AbstractTableModel;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Tabellenmodell der globalen Zeitplan-Übersicht (Mockup 1e, `docs/plan.md` §26 S-UI7) — alle
 * Einträge aller Makros in einer Tabelle, anders als {@link ScheduleTableModel} (ein Makro je
 * Dialog). Reines Datenmodell, vollständig ohne Bildschirm testbar (analog {@link
 * ScheduleTableModel}/{@link ActionTableModel}).
 */
public class ScheduleOverviewTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Makro", "Wiederholung", "Nächster Lauf", "Letzter Lauf", "Aktiv"};
    private static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm");

    /** Für {@link ScheduleOverviewDialog}, das nach einem Edit auf dieser Spalte persistiert. */
    static final int COLUMN_ACTIVE = 4;

    private final ScheduleClock clock;
    private final ScheduleCalculator calculator = new ScheduleCalculator();
    private List<ScheduleEntry> entries = new ArrayList<>();

    public ScheduleOverviewTableModel() {
        this(new SystemScheduleClock());
    }

    ScheduleOverviewTableModel(ScheduleClock clock) {
        this.clock = clock;
    }

    public void setEntries(List<ScheduleEntry> entries) {
        this.entries = new ArrayList<>(entries);
        fireTableDataChanged();
    }

    public ScheduleEntry getEntry(int row) {
        return entries.get(row);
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
    public Class<?> getColumnClass(int column) {
        return column == COLUMN_ACTIVE ? Boolean.class : String.class;
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return column == COLUMN_ACTIVE;
    }

    @Override
    public Object getValueAt(int row, int column) {
        ScheduleEntry entry = entries.get(row);
        return switch (column) {
            case 0 -> Store.baseName(Path.of(entry.macroPath));
            case 1 -> ScheduleText.repeatSummary(entry);
            case 2 -> describeNextRun(entry);
            case 3 -> describeLastRun(entry);
            case 4 -> entry.active;
            default -> "";
        };
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
        if (column != COLUMN_ACTIVE) {
            return;
        }
        entries.get(row).active = (Boolean) value;
        fireTableCellUpdated(row, column);
    }

    private String describeNextRun(ScheduleEntry entry) {
        if (!ScheduleCalculator.isComplete(entry)) {
            return ScheduleText.INCOMPLETE;
        }
        ZonedDateTime now = clock.now();
        Optional<ZonedDateTime> next = calculator.nextOccurrence(entry, now);
        return next.map(occurrence -> ScheduleText.relativeDate(occurrence, now) + " " + entry.time)
                .orElse("abgelaufen");
    }

    private String describeLastRun(ScheduleEntry entry) {
        if (entry.lastRunAt == null) {
            return "—";
        }
        ZonedDateTime now = clock.now();
        ZonedDateTime lastRun = entry.lastRunAt.toZonedDateTime();
        return ScheduleText.relativeDate(lastRun, now) + " " + TIME_ONLY.format(lastRun) + " ✓";
    }
}
