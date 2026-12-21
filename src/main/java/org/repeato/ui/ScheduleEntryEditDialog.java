package org.repeato.ui;

import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.WeeklySchedule;
import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.SegmentedControl;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.KeyStroke;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Neu-/Bearbeiten-Dialog für einen einzelnen Zeitplan-Eintrag (`docs/plan.md` §13) — reines
 * Swing, kein Kern-Code (Architekturregel 1), deshalb nur manuell abnehmbar. Strukturmuster von
 * {@link ActionEditDialog} (eigenständiger, nativ dekorierter {@link JDialog} statt der
 * bisherigen {@link JOptionPane}-Hülle, `docs/plan.md` §26, Slice S-UI8).
 *
 * <p>Anders als {@code ActionEditDialog} (mutiert in-place) liefert dieser Dialog ein neues
 * {@link ScheduleEntry}-Objekt zurück, weil sich der Typ (einmalig/täglich/wöchentlich) beim
 * Bearbeiten ändern kann — eine bestehende Instanz ließe sich dafür nicht einfach umbauen.
 */
final class ScheduleEntryEditDialog extends JDialog {

    private final SegmentedControl typeControl = new SegmentedControl(List.of("Einmalig", "Täglich", "Wöchentlich"), 1);
    private final JSpinner hourSpinner;
    private final JSpinner minuteSpinner;
    private final JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
    private final Map<DayOfWeek, JCheckBox> dayCheckBoxes = new EnumMap<>(DayOfWeek.class);
    private final String macroPath;
    private final String existingId;
    private Optional<ScheduleEntry> result = Optional.empty();

    private ScheduleEntryEditDialog(Window owner, ScheduleEntry existing, String macroPath) {
        super(owner, "Zeitplan-Eintrag", ModalityType.APPLICATION_MODAL);
        this.macroPath = macroPath;
        this.existingId = existing != null ? existing.id : UUID.randomUUID().toString();

        // Fehlende Angaben (von Hand bearbeitete schedule.json) bekommen die Vorgaben eines neuen Eintrags
        LocalTime initialTime = existing != null && existing.time != null ? existing.time : LocalTime.of(9, 0);
        hourSpinner = new JSpinner(new SpinnerNumberModel(initialTime.getHour(), 0, 23, 1));
        minuteSpinner = new JSpinner(new SpinnerNumberModel(initialTime.getMinute(), 0, 59, 1));

        LocalDate initialDate = existing instanceof OnceSchedule once && once.date != null ? once.date : LocalDate.now();
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "dd.MM.yyyy"));
        dateSpinner.setValue(Date.from(initialDate.atStartOfDay(ZoneId.systemDefault()).toInstant()));

        Set<DayOfWeek> initialDays = existing instanceof WeeklySchedule weekly && weekly.daysOfWeek != null
                ? weekly.daysOfWeek : Set.of();
        for (DayOfWeek day : DayOfWeek.values()) {
            JCheckBox checkBox = new JCheckBox(shortName(day));
            checkBox.setSelected(initialDays.contains(day));
            dayCheckBoxes.put(day, checkBox);
        }

        if (existing instanceof OnceSchedule) {
            typeControl.setSelectedIndex(0);
        } else if (existing instanceof WeeklySchedule) {
            typeControl.setSelectedIndex(2);
        } else {
            typeControl.setSelectedIndex(1);
        }

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(RepeatoTheme.dialogPadding());
        body.add(Tooltips.with(HelpTexts.SCHEDULE_TYPE, fieldColumn("Typ", typeControl.getComponent())));
        body.add(Box.createVerticalStrut(12));
        body.add(Tooltips.with(HelpTexts.SCHEDULE_TIME, fieldColumn("Uhrzeit", timeRow())));
        body.add(Box.createVerticalStrut(12));
        body.add(Tooltips.with(HelpTexts.SCHEDULE_DATE, fieldColumn("Datum (einmalig)", dateSpinner)));
        body.add(Box.createVerticalStrut(12));
        body.add(Tooltips.with(HelpTexts.SCHEDULE_WEEKDAYS, fieldColumn("Wochentage (wöchentlich)", daysRow())));

        setContentPane(new JPanel(new BorderLayout()));
        getContentPane().add(body, BorderLayout.CENTER);
        getContentPane().add(footer(), BorderLayout.SOUTH);

        getRootPane().registerKeyboardAction(e -> closeWith(Optional.empty()),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private JComponent timeRow() {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(hourSpinner);
        row.add(Box.createHorizontalStrut(6));
        row.add(new JLabel(":"));
        row.add(Box.createHorizontalStrut(6));
        row.add(minuteSpinner);
        return row;
    }

    private JComponent daysRow() {
        JPanel row = new JPanel(new GridLayout(1, 7));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (DayOfWeek day : DayOfWeek.values()) {
            row.add(dayCheckBoxes.get(day));
        }
        return row;
    }

    private Component footer() {
        JButton cancelButton = new JButton("Abbrechen");
        cancelButton.addActionListener(e -> closeWith(Optional.empty()));
        JButton saveButton = new JButton("Speichern");
        saveButton.putClientProperty("FlatLaf.style",
                "background:" + RepeatoTheme.ACCENT_HEX + ";foreground:#ffffff;focusWidth:0;borderWidth:0");
        saveButton.addActionListener(e -> onSaveClicked());

        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, RepeatoTheme.BUTTON_ROW_GAP, 0));
        row.add(cancelButton);
        row.add(saveButton);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, RepeatoTheme.divider()),
                RepeatoTheme.footerPadding()));
        footer.add(row, BorderLayout.CENTER);
        return footer;
    }

    private JPanel fieldColumn(String label, JComponent field) {
        JLabel labelComponent = new JLabel(label.toUpperCase());
        labelComponent.setFont(labelComponent.getFont().deriveFont(Font.PLAIN, 11f));
        labelComponent.setForeground(RepeatoTheme.textMuted());
        labelComponent.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(labelComponent);
        column.add(Box.createVerticalStrut(4));
        column.add(field);
        return column;
    }

    private void onSaveClicked() {
        LocalTime time = LocalTime.of((int) hourSpinner.getValue(), (int) minuteSpinner.getValue());
        int type = typeControl.getSelectedIndex();

        if (type == 2) {
            Set<DayOfWeek> selectedDays = new HashSet<>();
            dayCheckBoxes.forEach((day, checkBox) -> {
                if (checkBox.isSelected()) {
                    selectedDays.add(day);
                }
            });
            if (selectedDays.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Bitte mindestens einen Wochentag wählen.",
                        "Zeitplan-Eintrag", JOptionPane.WARNING_MESSAGE);
                return;
            }
            WeeklySchedule weekly = new WeeklySchedule();
            weekly.id = existingId;
            weekly.macroPath = macroPath;
            weekly.time = time;
            weekly.daysOfWeek = selectedDays;
            closeWith(Optional.of(weekly));
            return;
        }
        if (type == 0) {
            OnceSchedule once = new OnceSchedule();
            once.id = existingId;
            once.macroPath = macroPath;
            once.time = time;
            once.date = ((Date) dateSpinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            closeWith(Optional.of(once));
            return;
        }
        DailySchedule daily = new DailySchedule();
        daily.id = existingId;
        daily.macroPath = macroPath;
        daily.time = time;
        closeWith(Optional.of(daily));
    }

    private void closeWith(Optional<ScheduleEntry> result) {
        this.result = result;
        setVisible(false);
        dispose();
    }

    private static String shortName(DayOfWeek day) {
        return day.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.GERMAN);
    }

    /** {@code existing} ist {@code null} bei "Neu…". Liefert leer bei Abbruch oder ungültiger Eingabe. */
    static Optional<ScheduleEntry> edit(Window owner, ScheduleEntry existing, String macroPath) {
        ScheduleEntryEditDialog dialog = new ScheduleEntryEditDialog(owner, existing, macroPath);
        dialog.setVisible(true);
        return dialog.result;
    }
}
