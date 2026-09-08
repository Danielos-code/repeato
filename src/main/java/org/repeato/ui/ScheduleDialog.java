package org.repeato.ui;

import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.ScheduleStore;
import org.repeato.schedule.Scheduler;
import org.repeato.store.Store;
import org.repeato.store.TreeEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolBar;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Frame;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Zeitplan-Verwaltung für ein einzelnes Makro (`docs/plan.md` §13) — erreichbar über das
 * Kontextmenü des Makro-Knotens im Baum. Erste echte {@link JDialog}-Subklasse im Projekt
 * (bisherige Dialoge nutzen {@link JOptionPane}, siehe {@link ActionEditDialog}); für eine
 * Liste mit Neu/Bearbeiten/Löschen passt das hier nicht mehr.
 *
 * <p>Jede Änderung schreibt sofort über {@link ScheduleStore#save} durch — anders als der
 * Schritt-Editor (der ein explizites „Speichern" braucht, weil ein versehentliches Löschen
 * sonst sofort die Makrodatei überschreiben würde) ist das hier unkritisch: jede
 * Einzeländerung ist für sich schon eine bewusste, abgeschlossene Aktion, wie Umbenennen/
 * Verschieben im Baum, die ebenfalls sofort committen.
 */
final class ScheduleDialog extends JDialog {

    private static final Logger log = LoggerFactory.getLogger(ScheduleDialog.class);

    private final ScheduleStore scheduleStore;
    private final Scheduler scheduler;
    private final String macroPath;
    private final List<ScheduleEntry> otherMacrosEntries;
    private final ScheduleTableModel model = new ScheduleTableModel();
    private final JTable table = new JTable(model);

    ScheduleDialog(Frame owner, TreeEntry.MacroEntry macroEntry, ScheduleStore scheduleStore,
                   Store macroStore, Scheduler scheduler) {
        super(owner, "Zeitplan – " + macroEntry.name(), true);
        this.scheduleStore = scheduleStore;
        this.scheduler = scheduler;
        this.macroPath = macroEntry.relativePath().toString().replace('\\', '/');

        List<ScheduleEntry> all = loadAll();
        this.otherMacrosEntries = all.stream().filter(e -> !e.macroPath.equals(macroPath)).toList();
        model.setEntries(all.stream().filter(e -> e.macroPath.equals(macroPath)).toList());
        model.setMacrosRoot(macroStore.macrosRoot());

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        JButton newButton = new JButton("Neu…");
        newButton.addActionListener(e -> onNew());
        JButton editButton = new JButton("Bearbeiten…");
        editButton.addActionListener(e -> onEdit());
        JButton deleteButton = new JButton("Löschen");
        deleteButton.addActionListener(e -> onDelete());

        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        toolBar.add(newButton);
        toolBar.add(editButton);
        toolBar.add(deleteButton);

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(toolBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        setContentPane(panel);

        setSize(520, 320);
        setLocationRelativeTo(owner);
    }

    private List<ScheduleEntry> loadAll() {
        try {
            return scheduleStore.load();
        } catch (IOException e) {
            log.warn("Zeitplan konnte nicht geladen werden", e);
            JOptionPane.showMessageDialog(this, "Zeitplan konnte nicht geladen werden: " + e.getMessage(),
                    "Fehler", JOptionPane.ERROR_MESSAGE);
            return new ArrayList<>();
        }
    }

    private void onNew() {
        Optional<ScheduleEntry> created = ScheduleEntryEditDialog.edit(this, null, macroPath);
        created.ifPresent(entry -> {
            model.addOrUpdate(entry);
            persist();
        });
    }

    private void onEdit() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        Optional<ScheduleEntry> edited = ScheduleEntryEditDialog.edit(this, model.getEntry(row), macroPath);
        edited.ifPresent(entry -> {
            model.addOrUpdate(entry);
            persist();
        });
    }

    private void onDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        model.delete(row);
        persist();
    }

    private void persist() {
        List<ScheduleEntry> combined = new ArrayList<>(otherMacrosEntries);
        combined.addAll(model.snapshot());
        try {
            scheduleStore.save(combined);
            scheduler.reload();
        } catch (IOException e) {
            log.warn("Zeitplan konnte nicht gespeichert werden", e);
            JOptionPane.showMessageDialog(this, "Zeitplan konnte nicht gespeichert werden: " + e.getMessage(),
                    "Fehler", JOptionPane.ERROR_MESSAGE);
        }
    }
}
