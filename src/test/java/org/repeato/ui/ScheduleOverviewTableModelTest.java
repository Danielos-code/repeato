package org.repeato.ui;

import org.junit.jupiter.api.Test;
import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.WeeklySchedule;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tabellenmodell der globalen Zeitplan-Übersicht (Mockup 1e, S-UI7) — alle Einträge aller
 * Makros in einer Tabelle, anders als {@link ScheduleTableModel} (ein Makro je Dialog).
 */
class ScheduleOverviewTableModelTest {

    // Referenz: 2026-09-16 ist ein Mittwoch (siehe ScheduleTextTest).
    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");
    private final ZonedDateTime now = ZonedDateTime.of(2026, 9, 16, 10, 0, 0, 0, ZONE);

    private DailySchedule daily(String id, String macroPath, String time, boolean active) {
        DailySchedule entry = new DailySchedule();
        entry.id = id;
        entry.macroPath = macroPath;
        entry.time = LocalTime.parse(time);
        entry.active = active;
        return entry;
    }

    @Test
    void zeigtMakroWiederholungUndNaechstenLauf() {
        DailySchedule entry = daily("d1", "Kategorie/Wochenreport.macro.json", "18:00", true);
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);

        model.setEntries(List.of(entry));

        assertEquals(1, model.getRowCount());
        assertEquals("Wochenreport", model.getValueAt(0, 0));
        assertEquals("täglich", model.getValueAt(0, 1));
        assertEquals("heute 18:00", model.getValueAt(0, 2));
    }

    @Test
    void zeigtWoechentlicheZusammenfassungMitTagen() {
        WeeklySchedule weekly = new WeeklySchedule();
        weekly.id = "w1";
        weekly.macroPath = "Rechnungen.macro.json";
        weekly.time = LocalTime.parse("06:00");
        weekly.daysOfWeek = Set.of(java.time.DayOfWeek.MONDAY);
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);

        model.setEntries(List.of(weekly));

        assertEquals("wöchentlich · Mo.", model.getValueAt(0, 1));
        // Nächster Montag (21.09.) liegt außerhalb der laufenden Woche (14.–20.09.) -> kein Wochentags-Kürzel.
        assertEquals("21.09. 06:00", model.getValueAt(0, 2));
    }

    @Test
    void letzterLaufZeigtStrichWennNieGelaufen() {
        DailySchedule entry = daily("d1", "Test.macro.json", "09:00", true);
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);

        model.setEntries(List.of(entry));

        assertEquals("—", model.getValueAt(0, 3));
    }

    @Test
    void letzterLaufZeigtRelativesDatumMitHaekchen() {
        DailySchedule entry = daily("d1", "Test.macro.json", "07:30", true);
        entry.lastRunAt = OffsetDateTime.of(2026, 9, 15, 7, 30, 0, 0, java.time.ZoneOffset.ofHours(2));
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);

        model.setEntries(List.of(entry));

        assertEquals("gestern 07:30 ✓", model.getValueAt(0, 3));
    }

    @Test
    void letzterLaufRundetAufMinutenOhneSekundenAnzuzeigen() {
        DailySchedule entry = daily("d1", "Test.macro.json", "07:30", true);
        entry.lastRunAt = OffsetDateTime.of(2026, 9, 15, 7, 30, 49, 848_000_000, java.time.ZoneOffset.ofHours(2));
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);

        model.setEntries(List.of(entry));

        assertEquals("gestern 07:30 ✓", model.getValueAt(0, 3));
    }

    @Test
    void abgelaufenerEinmaligerEintragZeigtAbgelaufen() {
        OnceSchedule once = new OnceSchedule();
        once.id = "o1";
        once.macroPath = "Test.macro.json";
        once.date = LocalDate.parse("2000-01-01");
        once.time = LocalTime.parse("09:00");
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);

        model.setEntries(List.of(once));

        assertEquals("abgelaufen", model.getValueAt(0, 2));
    }

    @Test
    void aktivSpalteLiefertBooleanUndIstEditierbar() {
        DailySchedule entry = daily("d1", "Test.macro.json", "09:00", true);
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);
        model.setEntries(List.of(entry));

        assertEquals(Boolean.TRUE, model.getValueAt(0, 4));
        assertEquals(Boolean.class, model.getColumnClass(4));
        assertTrue(model.isCellEditable(0, 4));
        assertFalse(model.isCellEditable(0, 0));
    }

    @Test
    void setValueAtAufAktivMutiertDasZeilenobjekt() {
        DailySchedule entry = daily("d1", "Test.macro.json", "09:00", true);
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);
        model.setEntries(List.of(entry));

        model.setValueAt(Boolean.FALSE, 0, 4);

        assertFalse(entry.active);
        assertEquals(Boolean.FALSE, model.getValueAt(0, 4));
    }

    @Test
    void getEntryUndSnapshotLiefernDieZeilenobjekte() {
        DailySchedule entry = daily("d1", "Test.macro.json", "09:00", true);
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);
        model.setEntries(List.of(entry));

        assertEquals("d1", model.getEntry(0).id);
        List<ScheduleEntry> snapshot = model.snapshot();
        assertEquals(1, snapshot.size());
        assertEquals("d1", snapshot.get(0).id);
    }

    /** Nach Bearbeitung der {@code schedule.json} von Hand (`docs/plan.md` §38). */
    @Test
    void unvollstaendigeEintraegeWerdenAlsSolcheGezeigt() {
        DailySchedule withoutTime = daily("d1", "Test.macro.json", "09:00", true);
        withoutTime.time = null;
        WeeklySchedule withoutDays = new WeeklySchedule();
        withoutDays.id = "w1";
        withoutDays.macroPath = "Test.macro.json";
        withoutDays.time = LocalTime.parse("06:00");
        withoutDays.daysOfWeek = Set.of();
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);

        model.setEntries(List.of(withoutTime, withoutDays));

        assertEquals("unvollständig", model.getValueAt(0, 2));
        assertEquals("unvollständig", model.getValueAt(1, 2));
    }

    @Test
    void nurDieAktivSpalteIstAenderbar() {
        ScheduleOverviewTableModel model = new ScheduleOverviewTableModel(() -> now);
        model.setEntries(List.of(daily("d1", "Test.macro.json", "09:00", true)));

        model.setValueAt("anders", 0, 0);

        assertEquals("Test", model.getValueAt(0, 0));
        assertEquals(5, model.getColumnCount());
        assertEquals(String.class, model.getColumnClass(0));
        assertEquals("", model.getValueAt(0, 99));
    }
}
