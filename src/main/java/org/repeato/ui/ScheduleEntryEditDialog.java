package org.repeato.ui;

import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.WeeklySchedule;

import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Neu-/Bearbeiten-Dialog für einen einzelnen Zeitplan-Eintrag (`docs/plan.md` §13) — reines
 * Swing, kein Kern-Code (Architekturregel 1), deshalb nur manuell abnehmbar. Vorbild:
 * {@link ActionEditDialog}, hier aber mit wählbarem Typ statt eines vorgegebenen.
 *
 * <p>Anders als {@code ActionEditDialog} (mutiert in-place) liefert dieser Dialog ein neues
 * {@link ScheduleEntry}-Objekt zurück, weil sich der Typ (einmalig/täglich/wöchentlich) beim
 * Bearbeiten ändern kann — eine bestehende Instanz ließe sich dafür nicht einfach umbauen.
 */
final class ScheduleEntryEditDialog {

    private ScheduleEntryEditDialog() {
    }

    /** {@code existing} ist {@code null} bei "Neu…". Liefert leer bei Abbruch oder ungültiger Eingabe. */
    static Optional<ScheduleEntry> edit(Component parent, ScheduleEntry existing, String macroPath) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;

        JRadioButton onceRadio = new JRadioButton("Einmalig");
        JRadioButton dailyRadio = new JRadioButton("Täglich");
        JRadioButton weeklyRadio = new JRadioButton("Wöchentlich");
        ButtonGroup group = new ButtonGroup();
        group.add(onceRadio);
        group.add(dailyRadio);
        group.add(weeklyRadio);
        JPanel typePanel = new JPanel(new GridLayout(1, 3));
        typePanel.add(onceRadio);
        typePanel.add(dailyRadio);
        typePanel.add(weeklyRadio);
        row = addField(panel, gbc, row, "Typ:", typePanel);

        LocalTime initialTime = existing != null ? existing.time : LocalTime.of(9, 0);
        JSpinner hourSpinner = new JSpinner(new SpinnerNumberModel(initialTime.getHour(), 0, 23, 1));
        JSpinner minuteSpinner = new JSpinner(new SpinnerNumberModel(initialTime.getMinute(), 0, 59, 1));
        JPanel timePanel = new JPanel(new GridLayout(1, 3));
        timePanel.add(hourSpinner);
        timePanel.add(new JLabel(" : ", JLabel.CENTER));
        timePanel.add(minuteSpinner);
        row = addField(panel, gbc, row, "Uhrzeit:", timePanel);

        LocalDate initialDate = existing instanceof OnceSchedule once ? once.date : LocalDate.now();
        JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "dd.MM.yyyy"));
        dateSpinner.setValue(Date.from(initialDate.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        row = addField(panel, gbc, row, "Datum (einmalig):", dateSpinner);

        Set<DayOfWeek> initialDays = existing instanceof WeeklySchedule weekly ? weekly.daysOfWeek : Set.of();
        Map<DayOfWeek, JCheckBox> dayCheckBoxes = new EnumMap<>(DayOfWeek.class);
        JPanel daysPanel = new JPanel(new GridLayout(1, 7));
        for (DayOfWeek day : DayOfWeek.values()) {
            JCheckBox checkBox = new JCheckBox(shortName(day));
            checkBox.setSelected(initialDays.contains(day));
            dayCheckBoxes.put(day, checkBox);
            daysPanel.add(checkBox);
        }
        addField(panel, gbc, row, "Wochentage:", daysPanel);

        if (existing instanceof OnceSchedule) {
            onceRadio.setSelected(true);
        } else if (existing instanceof WeeklySchedule) {
            weeklyRadio.setSelected(true);
        } else {
            dailyRadio.setSelected(true);
        }

        int choice = JOptionPane.showConfirmDialog(parent, panel, "Zeitplan-Eintrag",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return Optional.empty();
        }

        LocalTime time = LocalTime.of((int) hourSpinner.getValue(), (int) minuteSpinner.getValue());
        String id = existing != null ? existing.id : UUID.randomUUID().toString();

        if (weeklyRadio.isSelected()) {
            Set<DayOfWeek> selectedDays = new HashSet<>();
            dayCheckBoxes.forEach((day, checkBox) -> {
                if (checkBox.isSelected()) {
                    selectedDays.add(day);
                }
            });
            if (selectedDays.isEmpty()) {
                JOptionPane.showMessageDialog(parent, "Bitte mindestens einen Wochentag wählen.",
                        "Zeitplan-Eintrag", JOptionPane.WARNING_MESSAGE);
                return Optional.empty();
            }
            WeeklySchedule weekly = new WeeklySchedule();
            weekly.id = id;
            weekly.macroPath = macroPath;
            weekly.time = time;
            weekly.daysOfWeek = selectedDays;
            return Optional.of(weekly);
        }
        if (onceRadio.isSelected()) {
            OnceSchedule once = new OnceSchedule();
            once.id = id;
            once.macroPath = macroPath;
            once.time = time;
            once.date = ((Date) dateSpinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            return Optional.of(once);
        }
        DailySchedule daily = new DailySchedule();
        daily.id = id;
        daily.macroPath = macroPath;
        daily.time = time;
        return Optional.of(daily);
    }

    private static String shortName(DayOfWeek day) {
        return day.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.GERMAN);
    }

    private static int addField(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(field, gbc);
        return row + 1;
    }
}
