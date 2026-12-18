package org.repeato.ui;

import org.repeato.model.action.Action;
import org.repeato.model.action.ClickAction;
import org.repeato.model.action.ClickElementAction;
import org.repeato.model.action.DragAction;
import org.repeato.model.action.PointerAction;
import org.repeato.model.action.RunMacroAction;
import org.repeato.model.action.TypeTextAction;
import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.LinkButton;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Bearbeiten-Dialog für einen einzelnen Schritt (`docs/plan.md` §14), optisch an Mockup 1h
 * angeglichen (`docs/plan.md` §26, Slice S-UI4) — reines Swing, kein Kern-Code
 * (Architekturregel 1), deshalb nur manuell abnehmbar. Bleibt bewusst ein {@link JDialog}
 * mit nativem Rahmen statt eines eingebetteten Seitenpanels (Nutzer-Entscheidung, §26).
 *
 * <p>Editierbar ist immer {@code delay}; je nach Aktionstyp kommen {@code text}
 * ({@link TypeTextAction}) oder {@code x}/{@code y} ({@link PointerAction}, also CLICK,
 * MOUSE_DOWN, MOUSE_UP) dazu. DRAG und MOVE haben statt einfacher Koordinaten einen
 * verdichteten Pfad (`path[]`) aus der Pfadvereinfachung — den nur über UI-Endpunkte zu
 * ändern würde einen inkonsistenten Pfad erzeugen, deshalb bleibt dort nur das Delay-Feld
 * editierbar; der Pfad ist bei Bedarf von Hand im JSON änderbar. Der Aktionstyp selbst ist
 * nicht umschaltbar — das wäre eine neue Funktion, §26 ist ausdrücklich „nur Optik".
 *
 * <p>Mockup 1h zeigt zusätzlich „Position neu wählen" — das würde eine Bildschirm-Aufnahme
 * für eine neue Koordinate voraussetzen (neue Funktionalität, nicht in `docs/plan.md` §26
 * S-UI4 aufgeführt) und ist deshalb bewusst weggelassen; die Koordinaten bleiben über die
 * X/Y-Felder von Hand änderbar.
 *
 * <p>Bei {@link RunMacroAction} ist das Ziel-Makro per Auswahlliste änderbar (`docs/plan.md`
 * §27); ein kaputter Verweis bleibt in der Liste sichtbar, damit er nicht stillschweigend
 * auf ein anderes Ziel springt.
 *
 * <p>Bei {@link ClickElementAction} wird der Selektor nur angezeigt; „In normalen Klick
 * umwandeln“ übernimmt die Änderungen im Dialog und ersetzt den Schritt durch einen
 * {@code CLICK} (`docs/plan.md` §36).
 */
final class ActionEditDialog extends JDialog {

    /** Was der Nutzer im Dialog ausgelöst hat — {@link #edit} wertet das im Aufrufer aus. */
    enum Result { SAVED, DUPLICATE, MOVE_UP, MOVE_DOWN, DELETE, CONVERT_TO_CLICK, CANCELLED }

    private static final int FIELD_WIDTH_PX = 340;
    private static final int SCREENSHOT_HEIGHT_PX = 90;

    private final Action action;
    private Result result = Result.CANCELLED;

    private JSpinner delaySpinner;
    private JTextArea textArea;
    private JSpinner xSpinner;
    private JSpinner ySpinner;
    private JComboBox<String> targetCombo;
    private final List<String> macroRefs;

    private ActionEditDialog(Frame owner, Action action, int index, int stepCount, Icon thumbnail,
                             List<String> macroRefs) {
        super(owner, "Schritt bearbeiten", true);
        this.action = action;
        this.macroRefs = macroRefs;

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(RepeatoTheme.dialogPadding());
        body.add(header(index, action));
        body.add(Box.createVerticalStrut(14));
        body.add(fieldColumn("Aktionstyp", readOnlyField(ActionTableModel.typeLabel(action))));
        body.add(Box.createVerticalStrut(12));
        if (action instanceof ClickElementAction clickElement) {
            body.add(selectorField(clickElement));
            body.add(Box.createVerticalStrut(12));
        }
        body.add(actionFields(action));
        if (action instanceof ClickAction || action instanceof DragAction) {
            body.add(Box.createVerticalStrut(12));
            body.add(screenshotBox(thumbnail));
        }

        setContentPane(new JPanel(new BorderLayout()));
        getContentPane().add(body, BorderLayout.CENTER);
        getContentPane().add(footer(index, stepCount), BorderLayout.SOUTH);

        getRootPane().registerKeyboardAction(e -> closeWith(Result.CANCELLED),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private Component header(int index, Action action) {
        JLabel caption = new JLabel(String.format("SCHRITT %02d", index + 1));
        caption.setFont(RepeatoTheme.monospace(11));
        caption.setForeground(RepeatoTheme.textFaint());

        JLabel type = new JLabel(ActionTableModel.typeLabel(action));
        type.setFont(type.getFont().deriveFont(Font.BOLD, RepeatoTheme.SUBHEAD_SIZE));
        type.setForeground(RepeatoTheme.textPrimary());

        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(caption);
        row.add(Box.createHorizontalStrut(10));
        row.add(type);
        row.add(Box.createHorizontalGlue());
        return row;
    }

    private Component actionFields(Action action) {
        delaySpinner = new JSpinner(new SpinnerNumberModel(action.delay, 0, Integer.MAX_VALUE, 50));

        if (action instanceof TypeTextAction typeText) {
            textArea = new JTextArea(typeText.text != null ? typeText.text : "", 5, 30);
            textArea.setLineWrap(true);
            textArea.setWrapStyleWord(true);
            return fieldAboveDelay("Text", Tooltips.with(HelpTexts.STEP_TEXT, new JScrollPane(textArea)));
        }
        if (action instanceof RunMacroAction run) {
            List<String> choices = new ArrayList<>(macroRefs);
            if (run.macro != null && !choices.contains(run.macro)) {
                choices.add(0, run.macro);
            }
            targetCombo = new JComboBox<>(choices.toArray(String[]::new));
            targetCombo.setRenderer(new MacroPickerDialog.ReferenceRenderer());
            targetCombo.setSelectedItem(run.macro);
            return fieldAboveDelay("Ziel-Makro", Tooltips.with(HelpTexts.STEP_TARGET_MACRO, targetCombo));
        }
        if (action instanceof PointerAction pointer) {
            xSpinner = new JSpinner(new SpinnerNumberModel(pointer.x, -1e6, 1e6, 1));
            ySpinner = new JSpinner(new SpinnerNumberModel(pointer.y, -1e6, 1e6, 1));
            JPanel row = new JPanel(new GridLayout(1, 3, 10, 0));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.add(Tooltips.with(HelpTexts.STEP_COORDINATE, fieldColumn("X", xSpinner)));
            row.add(Tooltips.with(HelpTexts.STEP_COORDINATE, fieldColumn("Y", ySpinner)));
            row.add(delayColumn());
            return row;
        }
        return delayColumn();
    }

    /**
     * Selektor eines {@code CLICK_ELEMENT} nur zur Ansicht (`docs/plan.md` §36) — Bearbeiten
     * ist Roadmap-Stufe 3; bis dahin geht es von Hand im JSON.
     */
    private Component selectorField(ClickElementAction clickElement) {
        JTextArea selector = new JTextArea(SelectorText.format(clickElement.element));
        selector.setEditable(false);
        selector.setFocusable(false);
        selector.setFont(RepeatoTheme.monospace(12));
        selector.setBackground(RepeatoTheme.surfaceSubtle());
        selector.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        return Tooltips.with(HelpTexts.STEP_SELECTOR, fieldColumn("Element", selector));
    }

    /** Typspezifisches Hauptfeld, darunter die Pause — für Schritte mit genau einem großen Feld. */
    private Component fieldAboveDelay(String label, JComponent field) {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(fieldColumn(label, field));
        column.add(Box.createVerticalStrut(12));
        column.add(delayColumn());
        return column;
    }

    /** Pause-Feld samt Hilfe-Tooltip — gehört zu jedem Schritttyp. */
    private JPanel delayColumn() {
        return Tooltips.with(HelpTexts.STEP_DELAY, fieldColumn("Pause (ms)", delaySpinner));
    }

    private Component screenshotBox(Icon thumbnail) {
        JLabel label = new JLabel();
        label.setHorizontalAlignment(SwingConstants.CENTER);
        if (thumbnail != null) {
            label.setIcon(thumbnail);
        } else {
            label.setText("kein Screenshot vorhanden");
            label.setFont(RepeatoTheme.monospace(11));
            label.setForeground(RepeatoTheme.textMuted());
        }
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setPreferredSize(new Dimension(FIELD_WIDTH_PX, SCREENSHOT_HEIGHT_PX));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, SCREENSHOT_HEIGHT_PX));
        label.setBorder(BorderFactory.createDashedBorder(RepeatoTheme.textFaint()));
        label.setBackground(RepeatoTheme.surfaceSubtle());
        label.setOpaque(true);
        return label;
    }

    private Component footer(int index, int stepCount) {
        JButton cancelButton = new JButton("Abbrechen");
        cancelButton.addActionListener(e -> closeWith(Result.CANCELLED));
        JButton saveButton = new JButton("Speichern");
        saveButton.putClientProperty("FlatLaf.style",
                "background:" + RepeatoTheme.ACCENT_HEX + ";foreground:#ffffff;focusWidth:0;borderWidth:0");
        saveButton.addActionListener(e -> {
            applyEdits();
            closeWith(Result.SAVED);
        });

        JPanel primaryRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, RepeatoTheme.BUTTON_ROW_GAP, 0));
        primaryRow.add(cancelButton);
        primaryRow.add(saveButton);

        JButton duplicateLink = LinkButton.of("Duplizieren", RepeatoTheme.textMuted());
        duplicateLink.addActionListener(e -> closeWith(Result.DUPLICATE));
        JButton moveUpLink = LinkButton.of("Nach oben", RepeatoTheme.textMuted());
        moveUpLink.setEnabled(index > 0);
        moveUpLink.addActionListener(e -> closeWith(Result.MOVE_UP));
        JButton moveDownLink = LinkButton.of("Nach unten", RepeatoTheme.textMuted());
        moveDownLink.setEnabled(index < stepCount - 1);
        moveDownLink.addActionListener(e -> closeWith(Result.MOVE_DOWN));
        JButton deleteLink = LinkButton.of("Löschen", RepeatoTheme.DANGER);
        deleteLink.addActionListener(e -> closeWith(Result.DELETE));

        JPanel linkRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        if (action instanceof ClickElementAction) {
            JButton convertLink = LinkButton.of("In normalen Klick umwandeln", RepeatoTheme.textMuted());
            convertLink.setToolTipText(HelpTexts.STEP_CONVERT_TO_CLICK);
            convertLink.addActionListener(e -> {
                applyEdits();
                closeWith(Result.CONVERT_TO_CLICK);
            });
            linkRow.add(convertLink);
        }
        linkRow.add(duplicateLink);
        linkRow.add(moveUpLink);
        linkRow.add(moveDownLink);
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

    private JTextField readOnlyField(String text) {
        JTextField field = new JTextField(text);
        field.setEditable(false);
        field.setFocusable(false);
        return field;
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

    private void applyEdits() {
        action.delay = (int) delaySpinner.getValue();
        if (action instanceof TypeTextAction typeText) {
            typeText.text = textArea.getText();
        } else if (action instanceof RunMacroAction run && targetCombo.getSelectedItem() != null) {
            run.macro = (String) targetCombo.getSelectedItem();
        } else if (action instanceof PointerAction pointer) {
            pointer.x = (double) xSpinner.getValue();
            pointer.y = (double) ySpinner.getValue();
        }
    }

    private void closeWith(Result result) {
        this.result = result;
        setVisible(false);
        dispose();
    }

    /**
     * Zeigt den Dialog modal und liefert, was der Nutzer ausgelöst hat. Bei {@link Result#SAVED}
     * ist {@code action} bereits in-place aktualisiert; bei den übrigen Ergebnissen außer
     * {@link Result#CANCELLED} obliegt die eigentliche Aktion (Duplizieren/Verschieben/Löschen)
     * dem Aufrufer, der dafür bereits über {@link ActionTableModel} verfügt.
     *
     * @param macroRefs mögliche Ziele für einen {@link RunMacroAction}-Schritt, sonst ungenutzt
     */
    static Result edit(Frame owner, Action action, int index, int stepCount, Icon thumbnail,
                       List<String> macroRefs) {
        ActionEditDialog dialog = new ActionEditDialog(owner, action, index, stepCount, thumbnail, macroRefs);
        dialog.setVisible(true);
        return dialog.result;
    }
}
