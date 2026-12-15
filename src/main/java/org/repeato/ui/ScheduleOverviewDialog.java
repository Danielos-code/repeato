package org.repeato.ui;

import org.repeato.model.MacroReference;
import org.repeato.autostart.AutostartInstaller;
import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.ScheduleStore;
import org.repeato.schedule.Scheduler;
import org.repeato.settings.Settings;
import org.repeato.store.Store;
import org.repeato.store.TreeEntry;
import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.SegmentedControl;
import org.repeato.ui.widgets.ToggleSwitch;
import org.repeato.ui.widgets.WrapLayout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Globale Zeitplan-Übersicht über alle Makros hinweg (Mockup 1e, `docs/plan.md` §26 S-UI7) —
 * eigenständiger, nativ dekorierter {@link JDialog} nach dem Strukturmuster von {@link
 * SettingsDialog}/{@link ActionEditDialog}. Reines Swing, kein Kern-Code (Architekturregel 1),
 * deshalb nur manuell abnehmbar.
 *
 * <p>Ergänzt, nicht ersetzt, die bestehende Pro-Makro-Verwaltung ({@link ScheduleDialog},
 * weiterhin über das Baum-Kontextmenü erreichbar) — ein Doppelklick auf eine Zeile hier öffnet
 * genau diesen Dialog für das jeweilige Makro; die Übersicht selbst bekommt bewusst keine
 * eigene Bearbeiten/Löschen-Logik, um {@code ScheduleDialog} als einzige Stelle für Voll-CRUD
 * zu behalten. Jede Änderung (Aktiv-Umschalter, „Hinzufügen") schreibt sofort über {@link
 * ScheduleStore#save} durch, wie {@code ScheduleDialog} es auch tut.
 *
 * <p><b>Zwei Abweichungen vom Mockup, mit Begründung (`docs/plan.md` §26 S-UI7):</b> Der
 * zusätzliche „Makro planen"-Knopf oben rechts fehlt — die untere „Neuer Zeitplan"-Leiste
 * deckt exakt dieselbe Aktion bereits vollständig ab. Und: „wöchentlich" legt in der unteren
 * Leiste keinen Eintrag direkt an (kein Platz für eine Wochentage-Auswahl in der kompakten
 * Leiste), sondern öffnet stattdessen den bestehenden {@link ScheduleEntryEditDialog}
 * vorbelegt mit dem gewählten Makro.
 */
final class ScheduleOverviewDialog extends JDialog {

    private static final Logger log = LoggerFactory.getLogger(ScheduleOverviewDialog.class);

    private final Frame ownerFrame;
    private final Store macroStore;
    private final ScheduleStore scheduleStore;
    private final Scheduler scheduler;
    private final Predicate<Boolean> autostartToggle;

    private final ScheduleOverviewTableModel model = new ScheduleOverviewTableModel();
    private final JTable table = new JTable(model);
    private final JLabel countLabel = new JLabel();
    private final JComboBox<TreeEntry.MacroEntry> macroCombo = new JComboBox<>();
    private final SegmentedControl typeControl = new SegmentedControl(List.of("einmalig", "täglich", "wöchentlich"), 1);
    private final JSpinner hourSpinner = new JSpinner(new SpinnerNumberModel(9, 0, 23, 1));
    private final JSpinner minuteSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 59, 1));

    ScheduleOverviewDialog(Frame owner, Store macroStore, ScheduleStore scheduleStore, Scheduler scheduler,
                            Settings settings, Optional<AutostartInstaller> autostartInstaller,
                            Predicate<Boolean> autostartToggle) {
        super(owner, "Zeitplan", true);
        this.ownerFrame = owner;
        this.macroStore = macroStore;
        this.scheduleStore = scheduleStore;
        this.scheduler = scheduler;
        this.autostartToggle = autostartToggle;

        populateMacroCombo();
        table.setFillsViewportHeight(true);
        table.setRowHeight(28);
        installRenderers();
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = table.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        openScheduleDialogFor(model.getEntry(row));
                    }
                }
            }
        });
        model.addTableModelListener(e -> {
            if (e.getType() == TableModelEvent.UPDATE && e.getColumn() == ScheduleOverviewTableModel.COLUMN_ACTIVE) {
                persistAndReload(model.snapshot());
            }
        });

        setContentPane(new JPanel(new BorderLayout()));
        getContentPane().add(header(settings, autostartInstaller), BorderLayout.NORTH);
        getContentPane().add(new JScrollPane(table), BorderLayout.CENTER);
        getContentPane().add(newScheduleBar(), BorderLayout.SOUTH);

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        reloadEntries();
        setSize(780, 420);
        setMinimumSize(new Dimension(480, 360));
        setLocationRelativeTo(owner);
    }

    // --- Kopfzeile ------------------------------------------------------------------------

    private JComponent header(Settings settings, Optional<AutostartInstaller> autostartInstaller) {
        countLabel.setFont(countLabel.getFont().deriveFont(Font.BOLD, RepeatoTheme.HEADING_SIZE));
        countLabel.setForeground(RepeatoTheme.textPrimary());

        JLabel switchLabel = new JLabel("Mit Windows starten");
        switchLabel.setFont(switchLabel.getFont().deriveFont(12.5f));
        switchLabel.setForeground(RepeatoTheme.textSecondary());
        ToggleSwitch autostartSwitch = new ToggleSwitch(settings.autostartEnabled);
        autostartSwitch.setEnabled(autostartInstaller.isPresent());
        autostartSwitch.addActionListener(e -> {
            boolean enable = autostartSwitch.isSelected();
            if (!autostartToggle.test(enable)) {
                autostartSwitch.setSelected(!enable);
            }
        });

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, RepeatoTheme.BUTTON_ROW_GAP, 0));
        right.add(switchLabel);
        right.add(autostartSwitch);
        Tooltips.attach(HelpTexts.SCHEDULE_AUTOSTART, switchLabel, autostartSwitch);

        JPanel row = new JPanel(new BorderLayout());
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, RepeatoTheme.divider()),
                RepeatoTheme.footerPadding()));
        row.add(countLabel, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private void refreshHeaderCount() {
        long distinctMacros = model.snapshot().stream().map(entry -> entry.macroPath).distinct().count();
        countLabel.setText(distinctMacros + (distinctMacros == 1 ? " geplantes Makro" : " geplante Makros"));
    }

    // --- Tabelle --------------------------------------------------------------------------

    private void installRenderers() {
        TableCellRenderer mutedRenderer = new MutedRowRenderer();
        for (int column = 0; column < ScheduleOverviewTableModel.COLUMN_ACTIVE; column++) {
            table.getColumnModel().getColumn(column).setCellRenderer(mutedRenderer);
        }
        table.getColumnModel().getColumn(ScheduleOverviewTableModel.COLUMN_ACTIVE).setCellRenderer(new ActiveCellRenderer());
        table.getColumnModel().getColumn(ScheduleOverviewTableModel.COLUMN_ACTIVE).setCellEditor(new ActiveCellEditor());
    }

    /** Blasst eine ganze Zeile aus, wenn der Eintrag pausiert ist (`entry.active == false`, Mockup 1e). */
    private final class MutedRowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                         boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            boolean active = model.getEntry(row).active;
            component.setForeground(active ? RepeatoTheme.textSecondary() : RepeatoTheme.textTertiary());
            return component;
        }
    }

    private static final class ActiveCellRenderer implements TableCellRenderer {
        private final ToggleSwitch toggle = new ToggleSwitch();

        ActiveCellRenderer() {
            Tooltips.attach(HelpTexts.SCHEDULE_ACTIVE, toggle);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                         boolean hasFocus, int row, int column) {
            toggle.setSelected(Boolean.TRUE.equals(value));
            return toggle;
        }
    }

    private static final class ActiveCellEditor extends AbstractCellEditor implements TableCellEditor {
        private final ToggleSwitch toggle = new ToggleSwitch();

        ActiveCellEditor() {
            toggle.addActionListener(e -> stopCellEditing());
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            toggle.setSelected(Boolean.TRUE.equals(value));
            return toggle;
        }

        @Override
        public Object getCellEditorValue() {
            return toggle.isSelected();
        }
    }

    private void openScheduleDialogFor(ScheduleEntry entry) {
        Path relativePath = Path.of(entry.macroPath);
        TreeEntry.MacroEntry macroEntry = new TreeEntry.MacroEntry(Store.baseName(relativePath), relativePath);
        new ScheduleDialog(ownerFrame, macroEntry, scheduleStore, macroStore, scheduler).setVisible(true);
        reloadEntries();
    }

    // --- „Neuer Zeitplan"-Leiste ------------------------------------------------------------

    private void populateMacroCombo() {
        try {
            for (TreeEntry.MacroEntry macroEntry : TreeEntry.flattenMacros(macroStore.listTree())) {
                macroCombo.addItem(macroEntry);
            }
        } catch (IOException e) {
            log.warn("Makrobaum konnte für die Zeitplan-Übersicht nicht gelesen werden", e);
        }
    }

    private JComponent newScheduleBar() {
        macroCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                            boolean isSelected, boolean cellHasFocus) {
                Component component = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof TreeEntry.MacroEntry macroEntry) {
                    setText(macroEntry.name());
                }
                return component;
            }
        });

        JButton addButton = new JButton("Hinzufügen");
        addButton.putClientProperty("FlatLaf.style",
                "background:" + RepeatoTheme.ACCENT_HEX + ";foreground:#ffffff;focusWidth:0;borderWidth:0");
        addButton.addActionListener(e -> onAddClicked());

        // Uhrzeit als Gruppe, damit Stunde und Minute beim Umbrechen nicht getrennt werden.
        JPanel timeGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        timeGroup.setOpaque(false);
        timeGroup.add(hourSpinner);
        timeGroup.add(new JLabel(":"));
        timeGroup.add(minuteSpinner);

        JPanel fieldsRow = new JPanel(new WrapLayout(FlowLayout.LEFT, 10, 6));
        fieldsRow.add(macroCombo);
        fieldsRow.add(typeControl.getComponent());
        fieldsRow.add(timeGroup);
        fieldsRow.add(addButton);
        Tooltips.attach(HelpTexts.SCHEDULE_MACRO, macroCombo);
        Tooltips.attach(HelpTexts.SCHEDULE_TYPE, typeControl.getComponent());
        Tooltips.attach(HelpTexts.SCHEDULE_TIME, hourSpinner, minuteSpinner);
        Tooltips.attach(HelpTexts.SCHEDULE_ADD, addButton);

        JLabel heading = new JLabel("NEUER ZEITPLAN");
        heading.setFont(heading.getFont().deriveFont(Font.PLAIN, 10.5f));
        heading.setForeground(RepeatoTheme.textMuted());

        JPanel bar = new JPanel();
        bar.setLayout(new javax.swing.BoxLayout(bar, javax.swing.BoxLayout.Y_AXIS));
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, RepeatoTheme.divider()),
                RepeatoTheme.footerPadding()));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        fieldsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.add(heading);
        bar.add(javax.swing.Box.createVerticalStrut(8));
        bar.add(fieldsRow);
        return bar;
    }

    private void onAddClicked() {
        TreeEntry.MacroEntry selectedMacro = (TreeEntry.MacroEntry) macroCombo.getSelectedItem();
        if (selectedMacro == null) {
            return;
        }
        String macroPath = MacroReference.of(selectedMacro.relativePath());
        int type = typeControl.getSelectedIndex();

        if (type == 2) {
            Optional<ScheduleEntry> created = ScheduleEntryEditDialog.edit(this, null, macroPath);
            created.ifPresent(this::addEntry);
            return;
        }

        LocalTime time = LocalTime.of((int) hourSpinner.getValue(), (int) minuteSpinner.getValue());
        ScheduleEntry entry;
        if (type == 0) {
            OnceSchedule once = new OnceSchedule();
            once.id = UUID.randomUUID().toString();
            once.macroPath = macroPath;
            once.time = time;
            once.date = LocalDate.now(); // keine Datumsauswahl in der kompakten Leiste, von Hand nachträglich änderbar
            entry = once;
        } else {
            DailySchedule daily = new DailySchedule();
            daily.id = UUID.randomUUID().toString();
            daily.macroPath = macroPath;
            daily.time = time;
            entry = daily;
        }
        addEntry(entry);
    }

    private void addEntry(ScheduleEntry entry) {
        List<ScheduleEntry> combined = new ArrayList<>(model.snapshot());
        combined.add(entry);
        persistAndReload(combined);
    }

    // --- Persistenz -------------------------------------------------------------------------

    private void reloadEntries() {
        try {
            model.setEntries(scheduleStore.load());
            refreshHeaderCount();
        } catch (IOException e) {
            log.warn("Zeitplan konnte nicht geladen werden", e);
            JOptionPane.showMessageDialog(this, "Zeitplan konnte nicht geladen werden: " + e.getMessage(),
                    "Fehler", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void persistAndReload(List<ScheduleEntry> combined) {
        try {
            scheduleStore.save(combined);
            scheduler.reload();
            model.setEntries(combined);
            refreshHeaderCount();
        } catch (IOException e) {
            log.warn("Zeitplan konnte nicht gespeichert werden", e);
            JOptionPane.showMessageDialog(this, "Zeitplan konnte nicht gespeichert werden: " + e.getMessage(),
                    "Fehler", JOptionPane.ERROR_MESSAGE);
        }
    }
}
