package org.repeato.ui;

import org.repeato.model.CoordinateMode;
import org.repeato.settings.HotkeyText;
import org.repeato.settings.Settings;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.util.List;
import java.util.Optional;

/**
 * Einstellungen-Dialog (`docs/plan.md` §15, S9) — reines Swing, kein Kern-Code
 * (Architekturregel 1), deshalb nur manuell abnehmbar. Vorbild: {@link ActionEditDialog}
 * (in-place-Mutation von {@code settings} bei OK, unverändert bei Abbruch).
 *
 * <p>Theme (hell/dunkel) ist bewusst **nicht** hier enthalten — der bestehende
 * "Dunkles Thema"-Menüpunkt in {@link MainFrame} ist der schnelle Umschalter dafür und
 * schreibt bereits nach {@code settings.theme}; ein zweites Steuerelement für denselben Wert
 * würde nur auseinanderlaufen können.
 */
final class SettingsDialog {

    private SettingsDialog() {
    }

    /** Zeigt den Dialog; liefert {@code true}, wenn mit OK bestätigt und gültig war. */
    static boolean edit(Component parent, Settings settings) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;

        JTextField macrosDirectoryField = new JTextField(
                settings.macrosDirectory != null ? settings.macrosDirectory : "", 20);
        row = addField(panel, gbc, row, "Arbeitsverzeichnis Makros:",
                buildMacrosDirectoryPanel(macrosDirectoryField, panel));
        row = addNote(panel, gbc, row, "leer = Standard, wirkt erst nach Neustart");

        JTextField toggleRecordingField = new JTextField(HotkeyText.format(settings.hotkeyToggleRecording), 16);
        row = addField(panel, gbc, row, "Hotkey Aufnahme:", toggleRecordingField);
        JTextField startPlaybackField = new JTextField(HotkeyText.format(settings.hotkeyStartPlayback), 16);
        row = addField(panel, gbc, row, "Hotkey Wiedergabe:", startPlaybackField);
        JTextField stopField = new JTextField(HotkeyText.format(settings.hotkeyStop), 16);
        row = addField(panel, gbc, row, "Hotkey Stopp:", stopField);
        row = addNote(panel, gbc, row, "kommagetrennte Tastennamen, z. B. CTRL,ALT,R");

        JComboBox<CoordinateMode> coordinateModeBox = new JComboBox<>(CoordinateMode.values());
        coordinateModeBox.setSelectedItem(settings.defaultCoordinateMode);
        row = addField(panel, gbc, row, "Standard-Koordinatenmodus:", coordinateModeBox);

        JCheckBox screenshotsEnabledBox = new JCheckBox("Klick-Screenshots aktiv", settings.screenshotsEnabled);
        row = addField(panel, gbc, row, "Screenshots:", screenshotsEnabledBox);
        JSpinner screenshotWidthSpinner = new JSpinner(new SpinnerNumberModel(settings.screenshotWidth, 20, 800, 10));
        row = addField(panel, gbc, row, "Ausschnittbreite (px):", screenshotWidthSpinner);
        JSpinner screenshotHeightSpinner = new JSpinner(new SpinnerNumberModel(settings.screenshotHeight, 20, 800, 10));
        row = addField(panel, gbc, row, "Ausschnitthöhe (px):", screenshotHeightSpinner);

        JSpinner typeTextIntervalSpinner = new JSpinner(new SpinnerNumberModel(settings.typeTextIntervalMs, 0, 1000, 5));
        row = addField(panel, gbc, row, "Tippintervall (ms):", typeTextIntervalSpinner);

        JSpinner mouseSampleIntervalSpinner = new JSpinner(
                new SpinnerNumberModel((int) settings.mouseSampleIntervalMs, 1, 1000, 5));
        row = addField(panel, gbc, row, "Abtastintervall Maus (ms):", mouseSampleIntervalSpinner);
        JSpinner mouseSampleDistanceSpinner = new JSpinner(new SpinnerNumberModel(settings.mouseSampleDistancePx, 1, 100, 1));
        row = addField(panel, gbc, row, "Abtastdistanz Maus (px):", mouseSampleDistanceSpinner);

        JSpinner repeatPauseSpinner = new JSpinner(new SpinnerNumberModel(settings.repeatPauseMs, 0, 60_000, 100));
        row = addField(panel, gbc, row, "Pause zwischen Wiederholungen (ms):", repeatPauseSpinner);

        JCheckBox delayCapEnabledBox = new JCheckBox("aktiv", settings.delayCapEnabled);
        row = addField(panel, gbc, row, "Delay-Kappung:", delayCapEnabledBox);
        JSpinner delayCapSpinner = new JSpinner(new SpinnerNumberModel(settings.delayCapMs, 0, 60_000, 100));
        delayCapSpinner.setEnabled(settings.delayCapEnabled);
        delayCapEnabledBox.addActionListener(e -> delayCapSpinner.setEnabled(delayCapEnabledBox.isSelected()));
        row = addField(panel, gbc, row, "Maximalwert (ms):", delayCapSpinner);

        JSpinner countdownManualSpinner = new JSpinner(new SpinnerNumberModel(settings.countdownSecondsManual, 0, 60, 1));
        row = addField(panel, gbc, row, "Countdown manuell (s):", countdownManualSpinner);
        JSpinner countdownScheduledSpinner = new JSpinner(new SpinnerNumberModel(settings.countdownSecondsScheduled, 0, 300, 1));
        row = addField(panel, gbc, row, "Countdown Zeitplan (s):", countdownScheduledSpinner);

        int choice = JOptionPane.showConfirmDialog(parent, panel, "Einstellungen",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return false;
        }

        Optional<List<String>> toggleRecording = HotkeyText.parse(toggleRecordingField.getText());
        Optional<List<String>> startPlayback = HotkeyText.parse(startPlaybackField.getText());
        Optional<List<String>> stop = HotkeyText.parse(stopField.getText());
        if (toggleRecording.isEmpty() || startPlayback.isEmpty() || stop.isEmpty()) {
            JOptionPane.showMessageDialog(parent,
                    "Ungültige Hotkey-Belegung — bitte bekannte, kommagetrennte Tastennamen angeben.",
                    "Einstellungen", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        String macrosDirectory = macrosDirectoryField.getText().trim();
        settings.macrosDirectory = macrosDirectory.isEmpty() ? null : macrosDirectory;
        settings.hotkeyToggleRecording = toggleRecording.get();
        settings.hotkeyStartPlayback = startPlayback.get();
        settings.hotkeyStop = stop.get();
        settings.defaultCoordinateMode = (CoordinateMode) coordinateModeBox.getSelectedItem();
        settings.screenshotsEnabled = screenshotsEnabledBox.isSelected();
        settings.screenshotWidth = (int) screenshotWidthSpinner.getValue();
        settings.screenshotHeight = (int) screenshotHeightSpinner.getValue();
        settings.typeTextIntervalMs = (int) typeTextIntervalSpinner.getValue();
        settings.mouseSampleIntervalMs = (int) mouseSampleIntervalSpinner.getValue();
        settings.mouseSampleDistancePx = (int) mouseSampleDistanceSpinner.getValue();
        settings.repeatPauseMs = (int) repeatPauseSpinner.getValue();
        settings.delayCapEnabled = delayCapEnabledBox.isSelected();
        settings.delayCapMs = (int) delayCapSpinner.getValue();
        settings.countdownSecondsManual = (int) countdownManualSpinner.getValue();
        settings.countdownSecondsScheduled = (int) countdownScheduledSpinner.getValue();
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

    private static int addNote(JPanel panel, GridBagConstraints gbc, int row, String text) {
        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 1;
        JLabel note = new JLabel(text);
        note.setFont(note.getFont().deriveFont(Font.ITALIC, 11f));
        panel.add(note, gbc);
        return row + 1;
    }

    /** Textfeld + „Durchsuchen…"-Button für das Makro-Arbeitsverzeichnis (`docs/plan.md` §23, S10). */
    private static JPanel buildMacrosDirectoryPanel(JTextField macrosDirectoryField, Component dialogParent) {
        JButton browseButton = new JButton("Durchsuchen…");
        browseButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            String current = macrosDirectoryField.getText().trim();
            if (!current.isEmpty()) {
                chooser.setCurrentDirectory(new File(current));
            }
            if (chooser.showOpenDialog(dialogParent) == JFileChooser.APPROVE_OPTION) {
                macrosDirectoryField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        JPanel macrosDirectoryPanel = new JPanel(new BorderLayout(4, 0));
        macrosDirectoryPanel.add(macrosDirectoryField, BorderLayout.CENTER);
        macrosDirectoryPanel.add(browseButton, BorderLayout.EAST);
        return macrosDirectoryPanel;
    }
}
