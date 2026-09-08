package org.repeato.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.ScheduleEntry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleTableModelTest {

    @Test
    void zeigtTypUndZeitJeZeile() {
        DailySchedule daily = new DailySchedule();
        daily.id = "d1";
        daily.macroPath = "Test.macro.json";
        daily.time = LocalTime.parse("09:00");
        ScheduleTableModel model = new ScheduleTableModel();

        model.setEntries(List.of(daily));

        assertEquals(1, model.getRowCount());
        assertEquals("TÄGLICH", model.getValueAt(0, 0));
        assertEquals("09:00", model.getValueAt(0, 1));
    }

    @Test
    void markiertVerwaisteEintraegeAlsSolche(@TempDir Path macrosRoot) {
        DailySchedule daily = new DailySchedule();
        daily.id = "d1";
        daily.macroPath = "Fehlt.macro.json";
        daily.time = LocalTime.parse("09:00");
        ScheduleTableModel model = new ScheduleTableModel();
        model.setMacrosRoot(macrosRoot);

        model.setEntries(List.of(daily));

        assertEquals("verwaist", model.getValueAt(0, 4));
    }

    @Test
    void keineVerwaisungWennMakroExistiert(@TempDir Path macrosRoot) throws IOException {
        Files.writeString(macrosRoot.resolve("Test.macro.json"), "{}");
        DailySchedule daily = new DailySchedule();
        daily.id = "d1";
        daily.macroPath = "Test.macro.json";
        daily.time = LocalTime.parse("09:00");
        ScheduleTableModel model = new ScheduleTableModel();
        model.setMacrosRoot(macrosRoot);

        model.setEntries(List.of(daily));

        assertEquals("", model.getValueAt(0, 4));
    }

    @Test
    void abgelaufenerEinmaligerEintragZeigtAbgelaufenStattNaechstemLauf() {
        OnceSchedule once = new OnceSchedule();
        once.id = "o1";
        once.macroPath = "Test.macro.json";
        once.date = LocalDate.parse("2000-01-01");
        once.time = LocalTime.parse("09:00");
        ScheduleTableModel model = new ScheduleTableModel();

        model.setEntries(List.of(once));

        assertEquals("abgelaufen", model.getValueAt(0, 3));
    }

    @Test
    void deleteEntferntZeile() {
        DailySchedule daily = new DailySchedule();
        daily.id = "d1";
        daily.macroPath = "Test.macro.json";
        daily.time = LocalTime.parse("09:00");
        ScheduleTableModel model = new ScheduleTableModel();
        model.setEntries(List.of(daily));

        model.delete(0);

        assertEquals(0, model.getRowCount());
        assertTrue(model.snapshot().isEmpty());
    }

    @Test
    void getEntryLiefertDasZeilenobjekt() {
        DailySchedule daily = new DailySchedule();
        daily.id = "d1";
        daily.macroPath = "Test.macro.json";
        daily.time = LocalTime.parse("09:00");
        ScheduleTableModel model = new ScheduleTableModel();
        model.setEntries(List.of(daily));

        ScheduleEntry entry = model.getEntry(0);

        assertEquals("d1", entry.id);
    }
}
