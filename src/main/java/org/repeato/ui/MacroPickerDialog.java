package org.repeato.ui;

import org.repeato.model.MacroReference;
import org.repeato.ui.theme.RepeatoTheme;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Optional;

/**
 * Auswahl des Ziel-Makros für „Makro-Aufruf einfügen…“ (`docs/plan.md` §27) — reines Swing,
 * nur manuell abnehmbar. Strukturmuster {@link ScheduleEntryEditDialog}: eigenständiger,
 * nativ dekorierter {@link JDialog}, {@code Esc} schließt wie „Abbrechen“, Doppelklick
 * übernimmt wie „Einfügen“.
 */
final class MacroPickerDialog extends JDialog {

    private final JList<String> list;
    private Optional<String> result = Optional.empty();

    private MacroPickerDialog(Window owner, List<String> macroRefs) {
        super(owner, "Makro-Aufruf einfügen", ModalityType.APPLICATION_MODAL);

        list = new JList<>(macroRefs.toArray(String[]::new));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new ReferenceRenderer());
        if (!macroRefs.isEmpty()) {
            list.setSelectedIndex(0);
        }
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && list.getSelectedValue() != null) {
                    closeWith(Optional.of(list.getSelectedValue()));
                }
            }
        });

        JLabel hint = new JLabel("Welches Makro soll an dieser Stelle laufen?");
        hint.setFont(hint.getFont().deriveFont(Font.BOLD, RepeatoTheme.SUBHEAD_SIZE));
        hint.setForeground(RepeatoTheme.textPrimary());
        hint.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(340, 240));

        JPanel body = new JPanel(new BorderLayout());
        body.setBorder(RepeatoTheme.dialogPadding());
        body.add(hint, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);

        setContentPane(new JPanel(new BorderLayout()));
        getContentPane().add(body, BorderLayout.CENTER);
        getContentPane().add(footer(), BorderLayout.SOUTH);

        getRootPane().registerKeyboardAction(e -> closeWith(Optional.empty()),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private Component footer() {
        JButton cancelButton = new JButton("Abbrechen");
        cancelButton.addActionListener(e -> closeWith(Optional.empty()));
        JButton insertButton = new JButton("Einfügen");
        insertButton.putClientProperty("FlatLaf.style",
                "background:" + RepeatoTheme.ACCENT_HEX + ";foreground:#ffffff;focusWidth:0;borderWidth:0");
        insertButton.setEnabled(list.getModel().getSize() > 0);
        insertButton.addActionListener(e -> closeWith(Optional.ofNullable(list.getSelectedValue())));
        getRootPane().setDefaultButton(insertButton);
        Tooltips.attach(HelpTexts.MACRO_PICKER_INSERT, insertButton);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, RepeatoTheme.BUTTON_ROW_GAP, 0));
        row.setBorder(RepeatoTheme.footerPadding());
        row.add(cancelButton);
        row.add(insertButton);
        return row;
    }

    private void closeWith(Optional<String> result) {
        this.result = result;
        setVisible(false);
        dispose();
    }

    /** Zeigt Verweise als Kategoriepfad plus Name ohne Endung, wie im Baum. */
    static final class ReferenceRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            Object shown = value instanceof String ref ? MacroReference.displayName(ref) : value;
            return super.getListCellRendererComponent(list, shown, index, isSelected, cellHasFocus);
        }
    }

    /** @return der gewählte Verweis, leer bei Abbruch */
    static Optional<String> pick(Window owner, List<String> macroRefs) {
        MacroPickerDialog dialog = new MacroPickerDialog(owner, macroRefs);
        dialog.setVisible(true);
        return dialog.result;
    }
}
