package org.repeato.ui;

import org.repeato.element.ElementTree;
import org.repeato.model.CoordinateMode;
import org.repeato.settings.HotkeyText;
import org.repeato.settings.Settings;
import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.Paints;
import org.repeato.ui.widgets.SegmentedControl;
import org.repeato.ui.widgets.ToggleSwitch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * Einstellungen-Dialog (`docs/plan.md` §15, S9), optisch an Mockup 1f angeglichen
 * (`docs/plan.md` §26, Slice S-UI5) — eigenständiger, nativ dekorierter {@link JDialog} nach
 * dem Strukturmuster von {@link ActionEditDialog} statt des bisherigen
 * {@code JOptionPane}-Wrappers. Reines Swing, kein Kern-Code (Architekturregel 1), deshalb
 * nur manuell abnehmbar.
 *
 * <p>Links eine Kategorie-Navigation (Allgemein, Hotkeys, Wiedergabe, Darstellung,
 * Erweitert), rechts die Felder der gewählten Kategorie. Die Zuordnung der 15 Felder auf die
 * fünf Kategorien legt das Mockup nicht fest (es zeigt nur einen statischen Screenshot mit
 * „Allgemein" aktiv) — Details in `docs/plan.md` §26, Abschnitt „S-UI5".
 *
 * <p><b>Bewusste Korrektur gegenüber S9:</b> Theme steckt jetzt auch hier (bisher explizit
 * ausgeschlossen, um kein zweites Steuerelement für denselben Wert zu haben). Mit Mockup 1f
 * bekommt Theme hier einen Platz — {@link MainFrame#openSettingsDialog()} hält den
 * bestehenden „Dunkles Thema"-Menüpunkt danach mit {@code settings.theme} synchron, es bleibt
 * exakt eine Quelle der Wahrheit.
 *
 * <p>Zwei Abweichungen vom Mockup, mit dem Nutzer geklärt: der Theme-Schalter hat nur
 * Hell/Dunkel (kein „System" — bräuchte OS-Theme-Erkennung, neue Funktionalität), und der
 * Schalter „Beim Schließen im Tray behalten" fehlt (Verhalten ist fest verdrahtet, ein
 * Schalter dafür wäre irreführend). Die Koordinatenmodus-Karten sind auf die tatsächlich
 * existierenden Modi ummünzt (`SCREEN_RELATIVE`/`ABSOLUTE`) — `WINDOW_RELATIVE` aus dem
 * Mockup gibt es nicht (`docs/plan.md` §6, bewusst „Future, nicht im MVP").
 */
final class SettingsDialog extends JDialog {

    private static final Logger log = LoggerFactory.getLogger(SettingsDialog.class);

    /**
     * Eine Kategorie der linken Navigation, mit ihrem eigenen Feld-Aufbau verknüpft — ersetzt
     * eine frühere Fassung mit getrennter Namensliste und String-{@code switch}, bei der ein
     * neuer Name in der Liste ohne passenden {@code case} erst zur Laufzeit aufgefallen wäre.
     */
    private enum Category {
        ALLGEMEIN("Allgemein", SettingsDialog::buildAllgemein),
        HOTKEYS("Hotkeys", SettingsDialog::buildHotkeys),
        WIEDERGABE("Wiedergabe", SettingsDialog::buildWiedergabe),
        DARSTELLUNG("Darstellung", SettingsDialog::buildDarstellung),
        ERWEITERT("Erweitert", SettingsDialog::buildErweitert);

        final String label;
        final BiConsumer<SettingsDialog, JPanel> builder;

        Category(String label, BiConsumer<SettingsDialog, JPanel> builder) {
            this.label = label;
            this.builder = builder;
        }
    }

    private static final int SIDEBAR_WIDTH_PX = 150;
    private static final int CONTENT_WIDTH_PX = 380;

    private final Settings settings;
    private final ElementTree elementTree;
    private boolean saved;

    private JTextField macrosDirectoryField;
    private JTextField toggleRecordingField;
    private JTextField startPlaybackField;
    private JTextField stopField;
    private ModeCard screenRelativeCard;
    private ModeCard absoluteCard;
    private CoordinateMode selectedCoordinateMode;
    private JSpinner repeatPauseSpinner;
    private ToggleSwitch delayCapEnabledSwitch;
    private JSpinner delayCapSpinner;
    private JSpinner countdownManualSpinner;
    private JSpinner countdownScheduledSpinner;
    private JSpinner typeTextIntervalSpinner;
    private SegmentedControl themeControl;
    private ToggleSwitch compactModeSwitch;
    private ToggleSwitch screenshotsEnabledSwitch;
    private JSpinner screenshotWidthSpinner;
    private JSpinner screenshotHeightSpinner;
    private JSpinner mouseSampleIntervalSpinner;
    private JSpinner mouseSampleDistanceSpinner;
    /** Nur unter Linux mit erreichbarem Accessibility-Bus, sonst {@code null} (`docs/plan.md` §36). */
    private ToggleSwitch accessibilitySwitch;
    private boolean accessibilityBefore;

    private SettingsDialog(Frame owner, Settings settings, ElementTree elementTree) {
        super(owner, "Einstellungen", true);
        this.settings = settings;
        this.elementTree = elementTree;
        this.selectedCoordinateMode = settings.defaultCoordinateMode;

        CardLayout contentLayout = new CardLayout();
        JPanel contentPanel = new JPanel(contentLayout);
        for (Category category : Category.values()) {
            contentPanel.add(buildCategory(category), category.label);
        }

        JPanel columns = new JPanel(new BorderLayout());
        columns.add(buildSidebar(contentLayout, contentPanel), BorderLayout.WEST);
        columns.add(contentPanel, BorderLayout.CENTER);

        setContentPane(new JPanel(new BorderLayout()));
        getContentPane().add(columns, BorderLayout.CENTER);
        getContentPane().add(footer(), BorderLayout.SOUTH);

        getRootPane().registerKeyboardAction(e -> closeWith(false),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    // --- Sidebar ------------------------------------------------------------------------

    private Component buildSidebar(CardLayout contentLayout, JPanel contentPanel) {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(RepeatoTheme.surfaceSubtle());
        sidebar.setOpaque(true);
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, RepeatoTheme.divider()),
                BorderFactory.createEmptyBorder(14, 8, 14, 8)));
        sidebar.add(Box.createRigidArea(new Dimension(SIDEBAR_WIDTH_PX, 0)));

        List<NavRow> rows = new ArrayList<>();
        for (Category category : Category.values()) {
            NavRow row = new NavRow(category.label);
            row.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    for (NavRow other : rows) {
                        other.setActive(other == row);
                    }
                    contentLayout.show(contentPanel, category.label);
                }
            });
            rows.add(row);
            sidebar.add(row);
        }
        rows.get(0).setActive(true);
        return sidebar;
    }

    // --- Kategorie-Inhalte ----------------------------------------------------------------

    private JComponent buildCategory(Category category) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(RepeatoTheme.dialogPadding());
        panel.add(Box.createRigidArea(new Dimension(CONTENT_WIDTH_PX, 0)));
        category.builder.accept(this, panel);
        return panel;
    }

    private void buildAllgemein(JPanel panel) {
        macrosDirectoryField = new JTextField(
                settings.macrosDirectory != null ? settings.macrosDirectory : "", 20);
        addField(panel, "Speicherort der Makros", macrosDirectoryPanel(), HelpTexts.SETTINGS_MACROS_DIRECTORY);
        addColumn(panel, note("leer = Standard, wirkt erst nach Neustart"));
        addStrut(panel, 20);

        addColumn(panel, sectionHeading("Koordinatenmodus"));
        addStrut(panel, 9);
        screenRelativeCard = new ModeCard("Bildschirmrelativ", "robust bei mehreren Bildschirmen");
        absoluteCard = new ModeCard("Absolut (Bildschirm)", "exakte Pixelpositionen");
        screenRelativeCard.addMouseListener(coordinateModeClick(CoordinateMode.SCREEN_RELATIVE));
        absoluteCard.addMouseListener(coordinateModeClick(CoordinateMode.ABSOLUTE));
        screenRelativeCard.setSelected(selectedCoordinateMode == CoordinateMode.SCREEN_RELATIVE);
        absoluteCard.setSelected(selectedCoordinateMode == CoordinateMode.ABSOLUTE);
        Tooltips.attach(HelpTexts.SETTINGS_COORDINATES_SCREEN_RELATIVE, screenRelativeCard);
        Tooltips.attach(HelpTexts.SETTINGS_COORDINATES_ABSOLUTE, absoluteCard);

        JPanel cardsRow = new JPanel(new GridLayout(1, 2, 10, 0));
        cardsRow.add(screenRelativeCard);
        cardsRow.add(absoluteCard);
        addColumn(panel, cardsRow);
    }

    private MouseAdapter coordinateModeClick(CoordinateMode mode) {
        return new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selectedCoordinateMode = mode;
                screenRelativeCard.setSelected(mode == CoordinateMode.SCREEN_RELATIVE);
                absoluteCard.setSelected(mode == CoordinateMode.ABSOLUTE);
            }
        };
    }

    private void buildHotkeys(JPanel panel) {
        toggleRecordingField = new JTextField(HotkeyText.format(settings.hotkeyToggleRecording), 16);
        addField(panel, "Hotkey Aufnahme", toggleRecordingField, HelpTexts.SETTINGS_HOTKEY_RECORD);
        addStrut(panel, 12);
        startPlaybackField = new JTextField(HotkeyText.format(settings.hotkeyStartPlayback), 16);
        addField(panel, "Hotkey Wiedergabe", startPlaybackField, HelpTexts.SETTINGS_HOTKEY_PLAY);
        addStrut(panel, 12);
        stopField = new JTextField(HotkeyText.format(settings.hotkeyStop), 16);
        addField(panel, "Hotkey Stopp", stopField, HelpTexts.SETTINGS_HOTKEY_STOP);
        addStrut(panel, 6);
        addColumn(panel, note("kommagetrennte Tastennamen, z. B. CTRL,ALT,R"));
    }

    private void buildWiedergabe(JPanel panel) {
        repeatPauseSpinner = new JSpinner(new SpinnerNumberModel(settings.repeatPauseMs, 0, 60_000, 100));
        addField(panel, "Pause zwischen Wiederholungen (ms)", repeatPauseSpinner, HelpTexts.SETTINGS_REPEAT_PAUSE);
        addStrut(panel, 14);

        delayCapEnabledSwitch = new ToggleSwitch(settings.delayCapEnabled);
        addSwitch(panel, "Delay-Kappung aktiv", delayCapEnabledSwitch, HelpTexts.SETTINGS_DELAY_CAP);
        addStrut(panel, 8);
        delayCapSpinner = new JSpinner(new SpinnerNumberModel(settings.delayCapMs, 0, 60_000, 100));
        delayCapSpinner.setEnabled(settings.delayCapEnabled);
        delayCapEnabledSwitch.addActionListener(e -> delayCapSpinner.setEnabled(delayCapEnabledSwitch.isSelected()));
        addField(panel, "Maximalwert (ms)", delayCapSpinner, HelpTexts.SETTINGS_DELAY_CAP_MAX);
        addStrut(panel, 14);

        countdownManualSpinner = new JSpinner(new SpinnerNumberModel(settings.countdownSecondsManual, 0, 60, 1));
        addField(panel, "Countdown manuell (s)", countdownManualSpinner, HelpTexts.SETTINGS_COUNTDOWN_MANUAL);
        addStrut(panel, 12);
        countdownScheduledSpinner = new JSpinner(new SpinnerNumberModel(settings.countdownSecondsScheduled, 0, 300, 1));
        addField(panel, "Countdown Zeitplan (s)", countdownScheduledSpinner, HelpTexts.SETTINGS_COUNTDOWN_SCHEDULED);
        addStrut(panel, 12);

        typeTextIntervalSpinner = new JSpinner(new SpinnerNumberModel(settings.typeTextIntervalMs, 0, 1000, 5));
        addField(panel, "Tippintervall (ms)", typeTextIntervalSpinner, HelpTexts.SETTINGS_TYPE_TEXT_INTERVAL);

        if (elementTree.isAvailable()) {
            // Kein Repeato-Einstellungswert, sondern der systemweite Schalter org.a11y.Status.IsEnabled
            accessibilityBefore = elementTree.isAccessibilityEnabled();
            accessibilitySwitch = new ToggleSwitch(accessibilityBefore);
            addStrut(panel, 14);
            addSwitch(panel, "Bedienelemente erkennen", accessibilitySwitch, HelpTexts.SETTINGS_ACCESSIBILITY);
            addColumn(panel, note("schaltet die Barrierefreiheit systemweit um"));
        }
    }

    private void buildDarstellung(JPanel panel) {
        themeControl = new SegmentedControl(List.of("Hell", "Dunkel"), settings.isDarkTheme() ? 1 : 0);
        addSwitch(panel, "Theme", themeControl.getComponent(), HelpTexts.SETTINGS_THEME);
        addStrut(panel, 14);

        compactModeSwitch = new ToggleSwitch(settings.compactMode);
        addSwitch(panel, "Kompakt-Modus beim Start", compactModeSwitch, HelpTexts.SETTINGS_COMPACT_MODE);
    }

    private void buildErweitert(JPanel panel) {
        screenshotsEnabledSwitch = new ToggleSwitch(settings.screenshotsEnabled);
        addSwitch(panel, "Klick-Screenshots aktiv", screenshotsEnabledSwitch, HelpTexts.SETTINGS_SCREENSHOTS);
        addStrut(panel, 14);

        screenshotWidthSpinner = new JSpinner(new SpinnerNumberModel(settings.screenshotWidth, 20, 800, 10));
        addField(panel, "Ausschnittbreite (px)", screenshotWidthSpinner, HelpTexts.SETTINGS_SCREENSHOT_WIDTH);
        addStrut(panel, 12);
        screenshotHeightSpinner = new JSpinner(new SpinnerNumberModel(settings.screenshotHeight, 20, 800, 10));
        addField(panel, "Ausschnitthöhe (px)", screenshotHeightSpinner, HelpTexts.SETTINGS_SCREENSHOT_HEIGHT);
        addStrut(panel, 14);

        mouseSampleIntervalSpinner = new JSpinner(
                new SpinnerNumberModel((int) settings.mouseSampleIntervalMs, 1, 1000, 5));
        addField(panel, "Abtastintervall Maus (ms)", mouseSampleIntervalSpinner, HelpTexts.SETTINGS_MOUSE_SAMPLE_INTERVAL);
        addStrut(panel, 12);
        mouseSampleDistanceSpinner = new JSpinner(new SpinnerNumberModel(settings.mouseSampleDistancePx, 1, 100, 1));
        addField(panel, "Abtastdistanz Maus (px)", mouseSampleDistanceSpinner, HelpTexts.SETTINGS_MOUSE_SAMPLE_DISTANCE);
    }

    // --- Speichern ------------------------------------------------------------------------

    private Component footer() {
        JButton cancelButton = new JButton("Abbrechen");
        cancelButton.addActionListener(e -> closeWith(false));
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

    /** Validiert und übernimmt alle Felder; bleibt bei ungültiger Eingabe offen statt kommentarlos zu schließen. */
    private void onSaveClicked() {
        Optional<List<String>> toggleRecording = HotkeyText.parse(toggleRecordingField.getText());
        Optional<List<String>> startPlayback = HotkeyText.parse(startPlaybackField.getText());
        Optional<List<String>> stop = HotkeyText.parse(stopField.getText());
        if (toggleRecording.isEmpty() || startPlayback.isEmpty() || stop.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Ungültige Hotkey-Belegung — bitte bekannte, kommagetrennte Tastennamen angeben.",
                    "Einstellungen", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String macrosDirectory = macrosDirectoryField.getText().trim();
        settings.macrosDirectory = macrosDirectory.isEmpty() ? null : macrosDirectory;
        settings.hotkeyToggleRecording = toggleRecording.get();
        settings.hotkeyStartPlayback = startPlayback.get();
        settings.hotkeyStop = stop.get();
        settings.defaultCoordinateMode = selectedCoordinateMode;
        settings.repeatPauseMs = (int) repeatPauseSpinner.getValue();
        settings.delayCapEnabled = delayCapEnabledSwitch.isSelected();
        settings.delayCapMs = (int) delayCapSpinner.getValue();
        settings.countdownSecondsManual = (int) countdownManualSpinner.getValue();
        settings.countdownSecondsScheduled = (int) countdownScheduledSpinner.getValue();
        settings.typeTextIntervalMs = (int) typeTextIntervalSpinner.getValue();
        settings.theme = themeControl.getSelectedIndex() == 1 ? "DARK" : "LIGHT";
        settings.compactMode = compactModeSwitch.isSelected();
        settings.screenshotsEnabled = screenshotsEnabledSwitch.isSelected();
        settings.screenshotWidth = (int) screenshotWidthSpinner.getValue();
        settings.screenshotHeight = (int) screenshotHeightSpinner.getValue();
        settings.mouseSampleIntervalMs = (int) mouseSampleIntervalSpinner.getValue();
        settings.mouseSampleDistancePx = (int) mouseSampleDistanceSpinner.getValue();
        applyAccessibilitySwitch();

        closeWith(true);
    }

    /** Schaltet die systemweite Barrierefreiheit nur bei einer Änderung um (`docs/plan.md` §36). */
    private void applyAccessibilitySwitch() {
        if (accessibilitySwitch == null || accessibilitySwitch.isSelected() == accessibilityBefore) {
            return;
        }
        boolean enable = accessibilitySwitch.isSelected();
        try {
            elementTree.setAccessibilityEnabled(enable);
        } catch (RuntimeException e) {
            log.warn("Barrierefreiheit ließ sich nicht umschalten", e);
            JOptionPane.showMessageDialog(this, ErrorText.describe("Die Barrierefreiheit ließ sich nicht umschalten: ", e),
                    "Einstellungen", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (enable) {
            JOptionPane.showMessageDialog(this, HelpTexts.ACCESSIBILITY_RESTART_HINT,
                    "Bedienelemente erkennen", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void closeWith(boolean saved) {
        this.saved = saved;
        setVisible(false);
        dispose();
    }

    /** Zeigt den Dialog modal; liefert {@code true}, wenn mit „Speichern" bestätigt und gültig war. */
    static boolean edit(Frame owner, Settings settings, ElementTree elementTree) {
        SettingsDialog dialog = new SettingsDialog(owner, settings, elementTree);
        dialog.setVisible(true);
        return dialog.saved;
    }

    // --- Gemeinsame Feld-Bausteine ---------------------------------------------------------

    /**
     * Fügt eine Zeile/Spalte in eine vertikale {@code BoxLayout}-Kette ein. Ohne die
     * Höhenbegrenzung würde ein einfaches {@code JPanel} (unbegrenzte {@code maximumSize})
     * jeden Überschuss an Höhe verschlucken, den {@link CardLayout} zuteilt, wenn die aktive
     * Kategorie kürzer ist als die längste — sichtbar als ins Riesenhafte gestreckte Felder.
     */
    private static void addColumn(JPanel panel, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
        panel.add(component);
    }

    /** Beschriftetes Feld samt Hilfe-Tooltip (S15, `docs/plan.md` §30) auf Beschriftung und Feld. */
    private static void addField(JPanel panel, String label, JComponent field, String help) {
        addColumn(panel, Tooltips.with(help, fieldColumn(label, field)));
    }

    /** Schalterzeile samt Hilfe-Tooltip (S15, `docs/plan.md` §30) auf Beschriftung und Schalter. */
    private static void addSwitch(JPanel panel, String label, JComponent control, String help) {
        addColumn(panel, Tooltips.with(help, switchRow(label, control)));
    }

    private static void addStrut(JPanel panel, int height) {
        panel.add(Box.createVerticalStrut(height));
    }

    private static JPanel fieldColumn(String label, JComponent field) {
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

    private static JComponent switchRow(String label, JComponent control) {
        JLabel labelComponent = new JLabel(label);
        labelComponent.setFont(labelComponent.getFont().deriveFont(13f));
        labelComponent.setForeground(RepeatoTheme.textSecondary());

        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(labelComponent);
        row.add(Box.createHorizontalGlue());
        row.add(control);
        return row;
    }

    private static JLabel sectionHeading(String text) {
        JLabel heading = new JLabel(text);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 12.5f));
        heading.setForeground(RepeatoTheme.textPrimary());
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        return heading;
    }

    private static JLabel note(String text) {
        JLabel note = new JLabel(text);
        note.setFont(note.getFont().deriveFont(Font.ITALIC, 11f));
        note.setForeground(RepeatoTheme.textMuted());
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        return note;
    }

    private static String toHex(Color color) {
        return String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }

    /** Textfeld + „Durchsuchen…"-Button für das Makro-Arbeitsverzeichnis (`docs/plan.md` §23, S10). */
    private JPanel macrosDirectoryPanel() {
        JButton browseButton = new JButton("Durchsuchen…");
        browseButton.putClientProperty("FlatLaf.style",
                "background:" + toHex(RepeatoTheme.surfaceSubtle())
                        + ";foreground:" + RepeatoTheme.textPrimaryHex() + ";borderWidth:0;focusWidth:0");
        browseButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            String current = macrosDirectoryField.getText().trim();
            if (!current.isEmpty()) {
                chooser.setCurrentDirectory(new File(current));
            }
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                macrosDirectoryField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        JPanel macrosDirectoryPanel = new JPanel(new BorderLayout(4, 0));
        macrosDirectoryPanel.add(macrosDirectoryField, BorderLayout.CENTER);
        macrosDirectoryPanel.add(browseButton, BorderLayout.EAST);
        return macrosDirectoryPanel;
    }

    // --- Lokale Widgets ---------------------------------------------------------------------

    /** Eine Zeile in der Kategorie-Navigation — aktiver Zustand wird über {@link #setActive} umgeschaltet. */
    private static final class NavRow extends JPanel {
        private boolean active;
        private final JLabel label;

        NavRow(String text) {
            setLayout(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            label = new JLabel(text);
            label.setFont(label.getFont().deriveFont(13f));
            add(label, BorderLayout.CENTER);
        }

        void setActive(boolean active) {
            this.active = active;
            label.setForeground(active ? RepeatoTheme.ACCENT : RepeatoTheme.textPrimary());
            label.setFont(label.getFont().deriveFont(active ? Font.BOLD : Font.PLAIN));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (active) {
                Paints.antialiased(g, g2 -> {
                    g2.setColor(RepeatoTheme.selectionTint());
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), RepeatoTheme.RADIUS_INPUT, RepeatoTheme.RADIUS_INPUT);
                });
            }
            super.paintComponent(g);
        }
    }

    /** Eine auswählbare Koordinatenmodus-Karte — blauer Rahmen/Tönung wenn ausgewählt, sonst neutral. */
    private static final class ModeCard extends JPanel {
        private boolean selected;
        private final JLabel titleLabel;

        ModeCard(String title, String subtitle) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(11, 12, 11, 12));

            titleLabel = new JLabel(title);
            titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 12.5f));
            titleLabel.setForeground(RepeatoTheme.textPrimary());
            titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel subtitleLabel = new JLabel(subtitle);
            subtitleLabel.setFont(subtitleLabel.getFont().deriveFont(11.5f));
            subtitleLabel.setForeground(RepeatoTheme.textTertiary());
            subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            add(titleLabel);
            add(Box.createVerticalStrut(4));
            add(subtitleLabel);
        }

        void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Paints.antialiased(g, g2 -> {
                g2.setColor(selected ? RepeatoTheme.selectionTint() : RepeatoTheme.surface());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), RepeatoTheme.RADIUS_BUTTON, RepeatoTheme.RADIUS_BUTTON);
                g2.setColor(selected ? RepeatoTheme.ACCENT : RepeatoTheme.divider());
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RepeatoTheme.RADIUS_BUTTON, RepeatoTheme.RADIUS_BUTTON);
            });
            super.paintComponent(g);
        }
    }
}
