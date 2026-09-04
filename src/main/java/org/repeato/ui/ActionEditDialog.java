package org.repeato.ui;

import org.repeato.model.action.Action;
import org.repeato.model.action.PointerAction;
import org.repeato.model.action.TypeTextAction;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Bearbeiten-Dialog für einen einzelnen Schritt (`docs/plan.md` §14) — reines Swing, kein
 * Kern-Code (Architekturregel 1), deshalb nur manuell abnehmbar.
 *
 * <p>Editierbar ist immer {@code delay}; je nach Aktionstyp kommen {@code text}
 * ({@link TypeTextAction}) oder {@code x}/{@code y} ({@link PointerAction}, also CLICK,
 * MOUSE_DOWN, MOUSE_UP) dazu. DRAG und MOVE haben statt einfacher Koordinaten einen
 * verdichteten Pfad (`path[]`) aus der Pfadvereinfachung — den nur über UI-Endpunkte zu
 * ändern würde einen inkonsistenten Pfad erzeugen, deshalb bleibt dort nur das Delay-Feld
 * editierbar; der Pfad ist bei Bedarf von Hand im JSON änderbar.
 *
 * <p>Die übergebene {@link Action} wird bei OK in-place mutiert, bei Abbruch unverändert
 * gelassen — der Aufrufer braucht deshalb keine Rückgabe außer dem Bestätigt-Flag.
 */
final class ActionEditDialog {

    private ActionEditDialog() {
    }

    /** Zeigt den Dialog; liefert {@code true}, wenn mit OK bestätigt wurde. */
    static boolean edit(Component parent, Action action) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;

        JSpinner delaySpinner = new JSpinner(new SpinnerNumberModel(action.delay, 0, Integer.MAX_VALUE, 50));
        row = addField(panel, gbc, row, "Delay (ms):", delaySpinner);

        JTextArea textArea = null;
        JSpinner xSpinner = null;
        JSpinner ySpinner = null;

        if (action instanceof TypeTextAction typeText) {
            textArea = new JTextArea(typeText.text != null ? typeText.text : "", 6, 30);
            row = addField(panel, gbc, row, "Text:", new JScrollPane(textArea));
        } else if (action instanceof PointerAction pointer) {
            xSpinner = new JSpinner(new SpinnerNumberModel(pointer.x, -1e6, 1e6, 1));
            row = addField(panel, gbc, row, "X:", xSpinner);
            ySpinner = new JSpinner(new SpinnerNumberModel(pointer.y, -1e6, 1e6, 1));
            row = addField(panel, gbc, row, "Y:", ySpinner);
        }

        int choice = JOptionPane.showConfirmDialog(parent, panel, "Schritt bearbeiten",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return false;
        }

        action.delay = (int) delaySpinner.getValue();
        if (action instanceof TypeTextAction typeText) {
            typeText.text = textArea.getText();
        } else if (action instanceof PointerAction pointer) {
            pointer.x = (double) xSpinner.getValue();
            pointer.y = (double) ySpinner.getValue();
        }
        return true;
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
