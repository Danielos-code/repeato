package org.repeato.ui;

import org.repeato.model.MacroReference;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.ScheduleStore;
import org.repeato.schedule.Scheduler;
import org.repeato.store.Store;
import org.repeato.store.TreeEntry;
import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.LinkButton;
import org.repeato.ui.widgets.WrapLayout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Zeitplan-Verwaltung für ein einzelnes Makro (`docs/plan.md` §13) — erreichbar über das
 * Kontextmenü des Makro-Knotens im Baum. Optisch an die übrigen S-UI-Dialoge angeglichen
 * (`docs/plan.md` §26, Slice S-UI8) — Strukturmuster von {@link ActionEditDialog}
 * (Fußzeile statt {@code JToolBar}), reines Swing, kein Kern-Code (Architekturregel 1),
 * deshalb nur manuell abnehmbar.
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
        this.macroPath = MacroReference.of(macroEntry.relativePath());

        List<ScheduleEntry> all = loadAll();
        this.otherMacrosEntries = all.stream().filter(e -> !e.macroPath.equals(macroPath)).toList();
        model.setEntries(all.stream().filter(e -> e.macroPath.equals(macroPath)).toList());
        model.setMacrosRoot(macroStore.macrosRoot());

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowHeight(28);

        JPanel tableWrapper = new JPanel(new BorderLayout());
        tableWrapper.setBorder(RepeatoTheme.dialogPadding());
        tableWrapper.add(new JScrollPane(table), BorderLayout.CENTER);

        setContentPane(new JPanel(new BorderLayout()));
        getContentPane().add(tableWrapper, BorderLayout.CENTER);
        getContentPane().add(footer(), BorderLayout.SOUTH);

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        setSize(520, 320);
        setMinimumSize(new Dimension(360, 260));
        setLocationRelativeTo(owner);
    }

    private Component footer() {
        JButton editButton = new JButton("Bearbeiten…");
        editButton.addActionListener(e -> onEdit());
        JButton newButton = new JButton("Neu…");
        newButton.putClientProperty("FlatLaf.style",
                "background:" + RepeatoTheme.ACCENT_HEX + ";foreground:#ffffff;focusWidth:0;borderWidth:0");
        newButton.addActionListener(e -> onNew());

        JPanel primaryRow = new JPanel(new WrapLayout(FlowLayout.RIGHT, RepeatoTheme.BUTTON_ROW_GAP, 0));
        primaryRow.add(editButton);
        primaryRow.add(newButton);
        Tooltips.attach(HelpTexts.SCHEDULE_EDIT, editButton);
        Tooltips.attach(HelpTexts.SCHEDULE_NEW, newButton);

        JButton deleteLink = LinkButton.of("Löschen", RepeatoTheme.DANGER);
        deleteLink.addActionListener(e -> onDelete());

        JPanel linkRow = new JPanel(new WrapLayout(FlowLayout.LEFT, 14, 0));
        linkRow.add(deleteLink);
        linkRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, RepeatoTheme.divider()),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)));

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBorder(RepeatoTheme.footerPadding());
        footer.add(primaryRow, BorderLayout.NORTH);
        footer.add(linkRow, BorderLayout.SOUTH);
        return footer;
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
