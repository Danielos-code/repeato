package org.repeato.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import org.repeato.model.MacroReference;
import org.repeato.backend.AwtScreens;
import org.repeato.backend.DesktopTrash;
import org.repeato.backend.jnativehook.JNativeHookInputSource;
import org.repeato.backend.robot.RobotInputSink;
import org.repeato.backend.robot.RobotScreenCapture;
import org.repeato.control.ControlAction;
import org.repeato.control.ControlCenter;
import org.repeato.control.EchoSuppressingInputSink;
import org.repeato.control.EchoSuppressor;
import org.repeato.control.HotkeyDispatcher;
import org.repeato.control.StartGuard;
import org.repeato.deletion.DeletionImpact;
import org.repeato.io.MacroCodec;
import org.repeato.model.Macro;
import org.repeato.model.MacroDescription;
import org.repeato.model.ScreenInfo;
import org.repeato.model.action.Action;
import org.repeato.element.ElementTree;
import org.repeato.model.action.ClickElementAction;
import org.repeato.model.action.RunMacroAction;
import org.repeato.autostart.AutostartInstaller;
import org.repeato.player.PlaybackOptions;
import org.repeato.player.PlaybackResult;
import org.repeato.player.Player;
import org.repeato.player.SystemTimeSource;
import org.repeato.recorder.BackgroundElementProbe;
import org.repeato.recorder.Compactor;
import org.repeato.recorder.ElementProbe;
import org.repeato.recorder.RecordedEvent;
import org.repeato.recorder.Recorder;
import org.repeato.recorder.RecorderConfig;
import org.repeato.recorder.ScreenCapture;
import org.repeato.recorder.SystemClock;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.ScheduleStore;
import org.repeato.schedule.Scheduler;
import org.repeato.settings.HotkeyText;
import org.repeato.settings.Settings;
import org.repeato.settings.SettingsStore;
import org.repeato.store.ExternalChangeException;
import org.repeato.store.LoadedMacro;
import org.repeato.store.Store;
import org.repeato.store.Trash;
import org.repeato.store.TreeEntry;
import org.repeato.ui.theme.RepeatoLogo;
import org.repeato.ui.theme.RepeatoTheme;
import org.repeato.ui.widgets.SegmentedControl;
import org.repeato.ui.widgets.ToggleSwitch;
import org.repeato.ui.widgets.WrapLayout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.event.ListSelectionListener;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.AWTException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hauptfenster (`docs/plan.md` §14): Ordnerbaum links, Schrittliste mit Schritt-Editor
 * rechts, Werkzeugleiste oben, Statuszeile unten. Verdrahtet die bereits vorhandenen Kerne
 * aus S2/S3/S5 (Player, Recorder, Compactor, {@code ControlCenter}) gegen die produktiven
 * Backends (Robot, JNativeHook).
 *
 * <p>Der globale Hook wird genau einmal für die Lebensdauer der App registriert
 * ({@link #installGlobalHook()}) — nicht mehr pro Aufnahme wie vor S5 — weil die drei
 * globalen Hotkeys auch außerhalb einer Aufnahme reagieren müssen (`docs/plan.md` §10). Der
 * einzige je übergebene Listener ist der von {@link Main} gebaute {@code ControlCenter}; eine
 * laufende Aufnahme klinkt sich nur noch über {@code controlCenter.setRecorder(...)} ein.
 */
public class MainFrame extends JFrame {

    private static final Logger log = LoggerFactory.getLogger(MainFrame.class);

    /** Beschriftungen der Rückfrage vor dem Verwerfen — zugleich der Rückgabewert des Dialogs. */
    private static final String DISCARD_OPTION = "Verwerfen";
    private static final String KEEP_RECORDING_OPTION = "Weiter aufnehmen";

    private final Store store;
    private final JNativeHookInputSource globalHook;
    private final ControlCenter controlCenter;
    private final HotkeyDispatcher hotkeys;
    private final EchoSuppressor echo;

    private final MacroTreeModel treeModel = new MacroTreeModel(List.of());
    private final ActionTableModel actionTableModel = new ActionTableModel();
    private final JTree tree = new JTree(treeModel);
    private final JTable actionTable = buildActionTable();
    /** Schritt-Zahl pro Makro für die Baum-Anzeige (Mockup 1a) — bei {@link #refreshTree()} neu geladen. */
    private final Map<Path, Integer> macroStepCounts = new HashMap<>();
    private final JLabel headerLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel("Bereit");
    private final JButton recordButton = new JButton("● Aufnahme");
    private final JButton playButton = new JButton("▶ Wiedergabe");
    private final JButton stopButton = new JButton("■ Stopp");
    private final JButton pauseButton = new JButton("Pause");
    private final ToggleSwitch dryRunCheckBox = new ToggleSwitch();
    private final ToggleSwitch screenshotsCheckBox = new ToggleSwitch(true);
    private final JSpinner speedSpinner = new JSpinner(new SpinnerNumberModel(1.0, 0.25, 5.0, 0.25));
    private final SegmentedControl speedPresets = new SegmentedControl(List.of("0,5×", "1×", "2×", "4×"), 1);
    private final JSpinner repeatSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
    private final ToggleSwitch infiniteCheckBox = new ToggleSwitch();
    private final JButton editStepButton = new JButton("Bearbeiten…");
    private final JButton deleteStepButton = new JButton("Löschen");
    private final JButton moveStepUpButton = new JButton("▲");
    private final JButton moveStepDownButton = new JButton("▼");
    private final JButton saveStepsButton = new JButton("Speichern");
    private final JButton insertMacroCallButton = new JButton("Makro-Aufruf einfügen…");
    private final JLabel speedLabel = new JLabel("Geschwindigkeit:");
    private final JLabel repeatLabel = new JLabel("Wiederholungen:");

    private JSplitPane splitPane;
    private JToolBar mainToolBar;
    /** Für den Sync mit dem Einstellungen-Dialog (S-UI5) nach {@link #openSettingsDialog()}. */
    private JCheckBoxMenuItem darkThemeMenuItem;
    private JCheckBoxMenuItem compactModeMenuItem;
    private JCheckBoxMenuItem autostartMenuItem;
    private CompactBar compactBar;

    private LoadedMacro currentLoaded;
    private TrayIconController tray;
    private boolean dirty;
    private boolean suppressTreeSelection;

    private Recorder recorder;
    private boolean recording;
    private boolean globalHookActive;
    private volatile boolean countdownCancelled;

    private Player player;
    private boolean playing;
    private boolean paused;

    private final ScheduleStore scheduleStore;
    private final Scheduler scheduler;
    private final Trash trash = new DesktopTrash();
    private final SettingsStore settingsStore;
    private final Optional<AutostartInstaller> autostartInstaller;
    /** Bedienelemente für {@code CLICK_ELEMENT} (`docs/plan.md` §36). */
    private final ElementTree elementTree;
    /** Ein Thread genügt: Klicks folgen nacheinander, und jede Suche hat ihr Zeitbudget. */
    private final ExecutorService elementProbeExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "repeato-element-probe");
        thread.setDaemon(true);
        return thread;
    });
    private Settings settings;
    private ScheduledStartWindow activeScheduledStartWindow;
    private CountdownOverlay activeCountdown;
    private RecordingBar recordingBar;

    public MainFrame(Store store, JNativeHookInputSource globalHook, ControlCenter controlCenter,
                      HotkeyDispatcher hotkeys, EchoSuppressor echo, ScheduleStore scheduleStore,
                      Scheduler scheduler, SettingsStore settingsStore, Optional<AutostartInstaller> autostartInstaller,
                      Settings settings, ElementTree elementTree) {
        super("Repeato");
        // Dialoge mit diesem Fenster als Owner erben das Icon, deshalb nur hier gesetzt.
        setIconImages(RepeatoLogo.iconImages());
        this.store = store;
        this.globalHook = globalHook;
        this.controlCenter = controlCenter;
        this.hotkeys = hotkeys;
        this.echo = echo;
        this.scheduleStore = scheduleStore;
        this.scheduler = scheduler;
        this.settingsStore = settingsStore;
        this.autostartInstaller = autostartInstaller;
        this.settings = settings;
        this.elementTree = elementTree;
        screenshotsCheckBox.setSelected(settings.screenshotsEnabled);
        registerHotkeyHandlers();

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                onWindowClosing();
            }
        });

        setJMenuBar(buildMenuBar());
        add(buildToolBar(), BorderLayout.NORTH);
        add(buildSplitPane(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        playButton.setEnabled(false);
        stopButton.setEnabled(false);
        pauseButton.setEnabled(false);

        setSize(900, 600);
        setMinimumSize(new Dimension(480, 360));
        setLocationRelativeTo(null);

        refreshTree();
    }

    public void installTray() {
        tray = TrayIconController.install(this::openPrimaryWindow, this::exitApplication).orElse(null);
    }

    /**
     * Zeigt Kompakt-Karte oder Vollfenster, je nach {@code settings.compactMode} — der einzige
     * Weg, die App erstmals sichtbar zu machen (Programmstart, Tray „Öffnen"), damit beide
     * Aufrufer nicht selbst zwischen den beiden Darstellungen unterscheiden müssen (S-UI6,
     * `docs/plan.md` §26).
     */
    public void openPrimaryWindow() {
        if (settings.compactMode) {
            showCompactBar();
            compactBar.toFront();
        } else {
            setVisible(true);
            setExtendedState(Frame.NORMAL);
            toFront();
        }
    }

    /**
     * Registriert den globalen Hook einmalig für die Lebensdauer der App (`docs/plan.md`
     * §10) — auf der Wayland-Entwicklungsmaschine erwartungsgemäß nicht verfügbar, dann
     * bleiben Hotkeys und Aufnahme aus, statt die App abstürzen zu lassen.
     */
    public void installGlobalHook() {
        try {
            globalHook.start(controlCenter);
            globalHookActive = true;
        } catch (IllegalStateException e) {
            reportStatusFailure("Globale Hotkeys/Aufnahme nicht verfügbar: ", e);
        }
    }

    private void registerHotkeyHandlers() {
        hotkeys.on(ControlAction.TOGGLE_RECORDING,
                () -> SwingUtilities.invokeLater(() -> toggleRecording(StopSource.HOTKEY)));
        hotkeys.on(ControlAction.START_PLAYBACK, () -> SwingUtilities.invokeLater(this::startPlayback));
        hotkeys.on(ControlAction.STOP, () -> SwingUtilities.invokeLater(this::notAus));
    }

    // --- Aufbau -----------------------------------------------------------------------

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.add(buildSettingsMenu());
        menuBar.add(buildScheduleMenu());
        menuBar.add(buildViewMenu());
        return menuBar;
    }

    private JMenu buildViewMenu() {
        JMenu viewMenu = new JMenu("Ansicht");
        darkThemeMenuItem = new JCheckBoxMenuItem("Dunkles Thema", settings.isDarkTheme());
        darkThemeMenuItem.addActionListener(e -> onThemeToggled(darkThemeMenuItem.isSelected()));
        viewMenu.add(darkThemeMenuItem);
        compactModeMenuItem = new JCheckBoxMenuItem("Kompakter Modus", settings.compactMode);
        compactModeMenuItem.addActionListener(e -> onCompactModeToggled(compactModeMenuItem.isSelected()));
        viewMenu.add(compactModeMenuItem);
        Tooltips.attach(HelpTexts.MENU_DARK_THEME, darkThemeMenuItem);
        Tooltips.attach(HelpTexts.MENU_COMPACT_MODE, compactModeMenuItem);
        return viewMenu;
    }

    private JMenu buildSettingsMenu() {
        JMenu menu = new JMenu("Einstellungen");
        JMenuItem openSettings = new JMenuItem("Einstellungen…");
        openSettings.addActionListener(e -> openSettingsDialog());
        menu.add(openSettings);
        Tooltips.attach(HelpTexts.MENU_SETTINGS, openSettings);
        return menu;
    }

    /** Öffnet den Einstellungen-Dialog (S9, `docs/plan.md` §15) und wendet gültige Änderungen sofort an. */
    private void openSettingsDialog() {
        boolean darkBefore = settings.isDarkTheme();
        boolean compactBefore = settings.compactMode;

        if (!SettingsDialog.edit(this, settings, elementTree)) {
            return;
        }
        boolean saved = trySaveSettings();
        screenshotsCheckBox.setSelected(settings.screenshotsEnabled);
        hotkeys.rebind(settings.hotkeyBindings());
        updateHotkeyTooltips();

        boolean darkAfter = settings.isDarkTheme();
        if (darkAfter != darkBefore) {
            applyTheme(darkAfter);
        }
        darkThemeMenuItem.setSelected(darkAfter);
        if (settings.compactMode != compactBefore) {
            applyCompactMode(settings.compactMode);
        }
        compactModeMenuItem.setSelected(settings.compactMode);

        if (saved) {
            setStatus("Einstellungen gespeichert");
        }
    }

    /** Autostart/Tray-Häkchen (`docs/plan.md` §13, §15) — beide standardmäßig aus. */
    private JMenu buildScheduleMenu() {
        JMenu scheduleMenu = new JMenu("Zeitplan");

        JMenuItem overviewItem = new JMenuItem("Zeitplan-Übersicht…");
        overviewItem.addActionListener(e -> openScheduleOverviewDialog());
        scheduleMenu.add(overviewItem);
        scheduleMenu.addSeparator();

        autostartMenuItem = new JCheckBoxMenuItem("Autostart einrichten", settings.autostartEnabled);
        autostartMenuItem.setEnabled(autostartInstaller.isPresent());
        autostartMenuItem.addActionListener(e -> onAutostartToggled(autostartMenuItem));
        scheduleMenu.add(autostartMenuItem);

        JCheckBoxMenuItem minimizedItem = new JCheckBoxMenuItem("Minimiert im Tray starten", settings.startMinimizedToTray);
        minimizedItem.addActionListener(e -> onStartMinimizedToggled(minimizedItem));
        scheduleMenu.add(minimizedItem);
        Tooltips.attach(HelpTexts.MENU_SCHEDULE_OVERVIEW, overviewItem);
        Tooltips.attach(HelpTexts.MENU_AUTOSTART, autostartMenuItem);
        Tooltips.attach(HelpTexts.MENU_START_MINIMIZED, minimizedItem);

        return scheduleMenu;
    }

    private void openScheduleOverviewDialog() {
        new ScheduleOverviewDialog(this, store, scheduleStore, scheduler, settings, autostartInstaller,
                this::applyAutostart).setVisible(true);
    }

    private void onAutostartToggled(JCheckBoxMenuItem item) {
        boolean enable = item.isSelected();
        if (!applyAutostart(enable)) {
            item.setSelected(!enable);
        }
    }

    /**
     * Richtet Autostart ein/entfernt ihn und persistiert {@code settings.autostartEnabled} —
     * gemeinsam genutzt vom Menüpunkt „Autostart einrichten" und vom „Mit Windows starten"-
     * Schalter im {@link ScheduleOverviewDialog} (Mockup 1e, S-UI7), damit beide synchron
     * bleiben. Erfolg/Fehlschlag kommt als Rückgabewert zurück statt direkt an einem
     * {@link JCheckBoxMenuItem} zu hängen — der jeweilige Aufrufer macht seine eigene
     * Umschalt-Anzeige bei Fehlschlag selbst rückgängig.
     */
    private boolean applyAutostart(boolean enable) {
        try {
            if (enable) {
                autostartInstaller.orElseThrow().enable();
            } else {
                autostartInstaller.orElseThrow().disable();
            }
            settings.autostartEnabled = enable;
            settingsStore.save(settings);
            setStatus(enable ? "Autostart eingerichtet" : "Autostart entfernt");
            if (autostartMenuItem != null) {
                autostartMenuItem.setSelected(enable);
            }
            return true;
        } catch (IOException e) {
            reportFailure("Autostart konnte nicht geändert werden: ", e);
            return false;
        }
    }

    private void onStartMinimizedToggled(JCheckBoxMenuItem item) {
        settings.startMinimizedToTray = item.isSelected();
        trySaveSettings();
    }

    private JToolBar buildToolBar() {
        mainToolBar = new JToolBar();
        mainToolBar.setFloatable(false);
        mainToolBar.setLayout(new WrapLayout(FlowLayout.LEFT, 8, 2));
        recordButton.addActionListener(e -> toggleRecording(StopSource.OWN_UI));
        playButton.addActionListener(e -> startPlayback());
        stopButton.addActionListener(e -> onStopClicked());
        pauseButton.addActionListener(e -> togglePause());
        infiniteCheckBox.addActionListener(e -> repeatSpinner.setEnabled(!infiniteCheckBox.isSelected()));
        styleToolbarButtons();
        wireSpeedPresets();
        mainToolBar.add(recordButton);
        mainToolBar.add(playButton);
        mainToolBar.add(stopButton);
        mainToolBar.addSeparator();

        // Direkt in die Leiste statt in ein Unterpanel, damit bei schmalem Fenster jede Gruppe
        // einzeln in die nächste Zeile rutscht; Beschriftung und Feld bleiben zusammen.
        mainToolBar.add(pauseButton);
        mainToolBar.add(group(speedLabel, speedPresets.getComponent(), speedSpinner));
        mainToolBar.add(group(repeatLabel, repeatSpinner));
        mainToolBar.add(toggleWithLabel(infiniteCheckBox, "endlos", HelpTexts.INFINITE));
        mainToolBar.add(toggleWithLabel(dryRunCheckBox, "Dry-Run", HelpTexts.DRY_RUN));
        mainToolBar.add(toggleWithLabel(screenshotsCheckBox, "Screenshots", HelpTexts.SCREENSHOTS));
        attachToolbarHelp();
        return mainToolBar;
    }

    /** Hilfe-Tooltips der Werkzeugleiste (S15, `docs/plan.md` §30). */
    private void attachToolbarHelp() {
        updateHotkeyTooltips();
        Tooltips.attach(HelpTexts.PAUSE, pauseButton);
        Tooltips.attach(HelpTexts.SPEED, speedSpinner, speedPresets.getComponent(), speedLabel);
        Tooltips.attach(HelpTexts.REPEAT, repeatSpinner, repeatLabel);
    }

    /** Aufnahme/Wiedergabe/Stopp nennen ihr Tastenkürzel — nach jeder Hotkey-Änderung neu setzen. */
    private void updateHotkeyTooltips() {
        Tooltips.attach(TooltipText.withHotkey(HelpTexts.RECORD, settings.hotkeyToggleRecording), recordButton);
        Tooltips.attach(TooltipText.withHotkey(HelpTexts.PLAY, settings.hotkeyStartPlayback), playButton);
        Tooltips.attach(TooltipText.withHotkey(HelpTexts.STOP, settings.hotkeyStop), stopButton);
    }

    /** Hält Komponenten beim Umbrechen der Werkzeugleiste in einer Zeile zusammen. */
    private static JPanel group(Component... components) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        panel.setOpaque(false);
        for (Component c : components) {
            panel.add(c);
        }
        return panel;
    }

    /** Play/Stop im Akzent-/Neutral-Look, Aufnahme in Gefahrenfarbe (Mockup 1a, `docs/plan.md` §26). */
    private void styleToolbarButtons() {
        playButton.putClientProperty("FlatLaf.style",
                "background:" + RepeatoTheme.ACCENT_HEX + ";foreground:#ffffff;focusWidth:0;borderWidth:0");
        recordButton.putClientProperty("FlatLaf.style", "foreground:" + RepeatoTheme.DANGER_HEX);
        stopButton.putClientProperty("FlatLaf.style", "foreground:" + RepeatoTheme.DANGER_DARK_HEX);
    }

    /** Schnellauswahl für die Geschwindigkeit (Mockup 1a) — der Spinner bleibt für Werte dazwischen bestehen. */
    private void wireSpeedPresets() {
        double[] presetValues = {0.5, 1.0, 2.0, 4.0};
        speedPresets.onSelectionChanged(i -> speedSpinner.setValue(presetValues[i]));
        speedSpinner.addChangeListener(e -> {
            double value = (double) speedSpinner.getValue();
            int index = -1;
            for (int i = 0; i < presetValues.length; i++) {
                if (Double.compare(presetValues[i], value) == 0) {
                    index = i;
                }
            }
            speedPresets.setSelectedIndex(index);
        });
    }

    private JPanel toggleWithLabel(ToggleSwitch toggle, String label, String help) {
        JPanel panel = group(toggle, new JLabel(label));
        Tooltips.attach(help, panel);
        return panel;
    }

    /**
     * Alternierende Zeilen + Monospace für Zahlenspalten (Mockup 1a, `docs/plan.md` §26) —
     * als {@link JTable#prepareRenderer} statt als eigener Zellen-Renderer, damit die
     * Vorschauspalte (Icon-Renderer, `ActionTableModel`) unangetastet bleibt.
     */
    private JTable buildActionTable() {
        return new JTable(actionTableModel) {
            @Override
            public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (!isRowSelected(row)) {
                    c.setBackground(row % 2 == 0 ? RepeatoTheme.surface() : RepeatoTheme.surfaceSubtle());
                }
                if (column == 0 || column == 2) {
                    c.setFont(RepeatoTheme.monospace(12));
                }
                return c;
            }
        };
    }

    private JSplitPane buildSplitPane() {
        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.setCellRenderer(macroTreeCellRenderer());
        tree.setRowHeight(24);
        tree.addTreeSelectionListener(e -> onTreeSelectionChanged());
        tree.addMouseListener(treeContextMenuListener());
        tree.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "deleteEntry");
        tree.getActionMap().put("deleteEntry", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Wie der ausgegraute Menüpunkt: nie während Aufnahme oder Wiedergabe
                if (!recording && !playing && tree.getLastSelectedPathComponent() instanceof TreeEntry target) {
                    deleteEntry(target);
                }
            }
        });
        JScrollPane treeScroll = new JScrollPane(tree);
        treeScroll.setPreferredSize(new Dimension(220, 0));

        JPanel rightPanel = new JPanel(new BorderLayout());
        headerLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        rightPanel.add(headerLabel, BorderLayout.NORTH);
        actionTable.setFillsViewportHeight(true);
        actionTable.setRowHeight(44); // Platz für die Vorschauspalte (`docs/plan.md` §11)
        actionTable.getSelectionModel().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        actionTable.getSelectionModel().addListSelectionListener(updateStepButtonsListener());
        actionTable.addMouseListener(editStepOnDoubleClickListener());
        rightPanel.add(new JScrollPane(actionTable), BorderLayout.CENTER);
        rightPanel.add(buildStepEditorToolBar(), BorderLayout.SOUTH);

        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, treeScroll, rightPanel);
        splitPane.setDividerLocation(220);
        return splitPane;
    }

    private JToolBar buildStepEditorToolBar() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        toolBar.setLayout(new WrapLayout(FlowLayout.LEFT, 2, 2));
        editStepButton.addActionListener(e -> editSelectedStep());
        deleteStepButton.addActionListener(e -> deleteSelectedStep());
        moveStepUpButton.addActionListener(e -> moveSelectedStep(-1));
        moveStepDownButton.addActionListener(e -> moveSelectedStep(1));
        saveStepsButton.addActionListener(e -> saveSteps());
        insertMacroCallButton.addActionListener(e -> insertMacroCall());
        toolBar.add(editStepButton);
        toolBar.add(deleteStepButton);
        toolBar.add(moveStepUpButton);
        toolBar.add(moveStepDownButton);
        toolBar.addSeparator();
        toolBar.add(insertMacroCallButton);
        toolBar.addSeparator();
        toolBar.add(saveStepsButton);
        Tooltips.attach(HelpTexts.EDIT_STEP, editStepButton);
        Tooltips.attach(HelpTexts.DELETE_STEP, deleteStepButton);
        Tooltips.attach(HelpTexts.MOVE_STEP_UP, moveStepUpButton);
        Tooltips.attach(HelpTexts.MOVE_STEP_DOWN, moveStepDownButton);
        Tooltips.attach(HelpTexts.INSERT_MACRO_CALL, insertMacroCallButton);
        Tooltips.attach(HelpTexts.SAVE_STEPS, saveStepsButton);
        updateStepButtons();
        return toolBar;
    }

    private ListSelectionListener updateStepButtonsListener() {
        return e -> {
            if (!e.getValueIsAdjusting()) {
                updateStepButtons();
            }
        };
    }

    private MouseAdapter editStepOnDoubleClickListener() {
        return new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && actionTable.getSelectedRow() >= 0) {
                    editSelectedStep();
                }
            }
        };
    }

    private void updateStepButtons() {
        int row = actionTable.getSelectedRow();
        boolean hasSelection = row >= 0;
        editStepButton.setEnabled(hasSelection);
        deleteStepButton.setEnabled(hasSelection);
        moveStepUpButton.setEnabled(hasSelection && row > 0);
        moveStepDownButton.setEnabled(hasSelection && row < actionTableModel.getRowCount() - 1);
        insertMacroCallButton.setEnabled(currentLoaded != null);
    }

    /**
     * Kategorien in dezenter Kapitälchen-Optik, Makros mit gedämpftem Schritt-Zähler neben
     * dem Namen und getöntem Hintergrund bei Auswahl (Mockup 1a, `docs/plan.md` §26). Ein
     * einzelnes HTML-Label statt zweier angedockter Labels — {@link JTree} streckt
     * Zellen-Renderer nicht auf die volle Baumbreite, ein rechtsbündiges zweites Label würde
     * also direkt am Namenstext kleben statt am rechten Rand.
     */
    private javax.swing.tree.TreeCellRenderer macroTreeCellRenderer() {
        JLabel categoryLabel = new JLabel();
        categoryLabel.setFont(categoryLabel.getFont().deriveFont(java.awt.Font.BOLD, 11f));
        categoryLabel.setForeground(RepeatoTheme.textTertiary());
        categoryLabel.setBorder(BorderFactory.createEmptyBorder(6, 2, 2, 2));

        JLabel macroLabel = new JLabel();
        macroLabel.setOpaque(true);
        macroLabel.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 8));

        return (t, value, sel, exp, leaf, row, hasFocus) -> {
            if (value instanceof TreeEntry.Category category) {
                categoryLabel.setText(category.name().toUpperCase());
                return categoryLabel;
            }
            if (value instanceof TreeEntry.MacroEntry entry) {
                Integer count = macroStepCounts.get(entry.relativePath());
                String countHtml = count != null
                        ? " &nbsp;<span style='font-family:" + RepeatoTheme.MONOSPACE_FONT
                                + ";font-size:10px;color:" + RepeatoTheme.textMutedHex() + "'>" + count + "</span>"
                        : "";
                String weight = sel ? "600" : "400";
                macroLabel.setText("<html><span style='font-weight:" + weight + ";color:" + RepeatoTheme.textPrimaryHex()
                        + "'>" + HtmlText.escape(entry.name()) + "</span>" + countHtml + "</html>");
                macroLabel.setBackground(sel ? RepeatoTheme.selectionTint() : RepeatoTheme.surface());
                return macroLabel;
            }
            categoryLabel.setText(String.valueOf(value));
            return categoryLabel;
        };
    }

    private MouseAdapter treeContextMenuListener() {
        return new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowPopup(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowPopup(e);
            }

            private void maybeShowPopup(MouseEvent e) {
                if (!e.isPopupTrigger()) {
                    return;
                }
                TreePath path = tree.getPathForLocation(e.getX(), e.getY());
                if (path == null) {
                    return;
                }
                if (path.getLastPathComponent() instanceof TreeEntry.MacroEntry entry) {
                    tree.setSelectionPath(path);
                    showMacroContextMenu(entry, e.getX(), e.getY());
                } else if (path.getLastPathComponent() instanceof TreeEntry.Category category) {
                    // Auswahl bewusst nicht umsetzen: eine Kategorie lädt nichts, das geöffnete Makro bleibt
                    showCategoryContextMenu(category, e.getX(), e.getY());
                }
            }
        };
    }

    private void showMacroContextMenu(TreeEntry.MacroEntry entry, int x, int y) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem rename = new JMenuItem("Name und Beschreibung…");
        rename.addActionListener(e -> editNameAndDescription(entry));
        JMenuItem move = new JMenuItem("Verschieben…");
        move.addActionListener(e -> moveMacro(entry));
        JMenuItem schedule = new JMenuItem("Zeitplan…");
        schedule.addActionListener(e -> new ScheduleDialog(this, entry, scheduleStore, store, scheduler).setVisible(true));
        Tooltips.attach(HelpTexts.MENU_RENAME, rename);
        Tooltips.attach(HelpTexts.MENU_MOVE, move);
        Tooltips.attach(HelpTexts.MENU_SCHEDULE, schedule);
        menu.add(rename);
        menu.add(move);
        menu.add(schedule);
        menu.addSeparator();
        menu.add(deleteMenuItem(entry));
        menu.show(tree, x, y);
    }

    private void showCategoryContextMenu(TreeEntry.Category category, int x, int y) {
        JPopupMenu menu = new JPopupMenu();
        menu.add(deleteMenuItem(category));
        menu.show(tree, x, y);
    }

    // --- Löschen (S14, `docs/plan.md` §29) ------------------------------------------------

    /** Während Aufnahme oder Wiedergabe ausgegraut — auch ein Untermakro der Wiedergabe könnte betroffen sein. */
    private JMenuItem deleteMenuItem(TreeEntry target) {
        JMenuItem delete = new JMenuItem("Löschen…");
        delete.putClientProperty("FlatLaf.style", "foreground:" + RepeatoTheme.DANGER_HEX);
        delete.setEnabled(!recording && !playing);
        delete.addActionListener(e -> deleteEntry(target));
        Tooltips.attach(HelpTexts.MENU_DELETE, delete);
        return delete;
    }

    private void deleteEntry(TreeEntry target) {
        List<ScheduleEntry> schedules;
        DeletionImpact impact;
        try {
            schedules = scheduleStore.load();
            impact = DeletionImpact.of(target, store.listTree(), p -> store.load(p).macro(), schedules);
        } catch (IOException e) {
            reportFailure("Löschen nicht möglich: ", e);
            return;
        }
        boolean openMacroAffected = currentLoaded != null && impact.affects(currentLoaded.relativePath());
        if (!confirmDeletion(impact, openMacroAffected && dirty)) {
            return;
        }
        boolean permanent = !trash.isAvailable();
        if (permanent && !confirmPermanentDeletion(target)) {
            return;
        }

        String warning;
        try {
            warning = removeFromDisk(target, permanent);
        } catch (IOException e) {
            reportFailure("Löschen von " + target.relativePath() + " fehlgeschlagen: ", e);
            return;
        }
        warning += removeSchedules(impact, schedules);

        afterDeletion(openMacroAffected);
        setStatus((permanent ? "Endgültig gelöscht: " : "In den Papierkorb verschoben: ") + target.name() + warning);
    }

    /** Löscht Datei bzw. Ordner; liefert einen Warnungs-Zusatz für die Statuszeile, leer wenn alles glatt ging. */
    private String removeFromDisk(TreeEntry target, boolean permanent) throws IOException {
        try {
            if (permanent) {
                store.deletePermanently(target.relativePath());
            } else {
                store.moveToTrash(target.relativePath(), trash);
            }
            return "";
        } catch (Store.ThumbsLeftBehindException e) {
            log.warn("Screenshot-Ordner blieb beim Löschen liegen", e);
            return " — Screenshot-Ordner blieb liegen: " + e.thumbsDir();
        }
    }

    /** Das Makro ist schon weg — ein Fehler hier wird nur als Warnungs-Zusatz gemeldet, nicht als Abbruch. */
    private String removeSchedules(DeletionImpact impact, List<ScheduleEntry> schedules) {
        if (impact.schedulesToRemove().isEmpty()) {
            return "";
        }
        try {
            scheduleStore.save(impact.remainingSchedules(schedules));
            scheduler.reload();
            return "";
        } catch (IOException e) {
            log.warn("Zeitpläne konnten nach dem Löschen nicht bereinigt werden", e);
            return ErrorText.describe(" — Zeitpläne konnten nicht bereinigt werden: ", e);
        }
    }

    private boolean confirmDeletion(DeletionImpact impact, boolean unsavedChangesLost) {
        Object[] options = {"In den Papierkorb", "Abbrechen"};
        int choice = JOptionPane.showOptionDialog(this,
                DeletionPromptText.message(impact, unsavedChangesLost),
                impact.isCategory() ? "Kategorie löschen" : "Makro löschen",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        return choice == 0;
    }

    private boolean confirmPermanentDeletion(TreeEntry target) {
        Object[] options = {"Endgültig löschen", "Abbrechen"};
        int choice = JOptionPane.showOptionDialog(this,
                "Auf diesem System ist kein Papierkorb verfügbar.\n„" + target.name()
                        + "“ endgültig löschen? Das lässt sich nicht rückgängig machen.",
                "Kein Papierkorb", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        return choice == 0;
    }

    /** Baum neu lesen; ein betroffenes geöffnetes Makro aus dem Editor nehmen, ein anderes geöffnet lassen. */
    private void afterDeletion(boolean openMacroAffected) {
        suppressTreeSelection = true;
        try {
            refreshTree();
        } finally {
            suppressTreeSelection = false;
        }
        if (openMacroAffected) {
            clearEditor();
        } else if (currentLoaded != null) {
            selectMacroSilently(currentLoaded.relativePath());
        }
    }

    private void clearEditor() {
        unloadMacro();
        selectMacroSilently(null);
    }

    /** Nimmt das Makro aus dem Editor, ohne die Markierung im Baum anzutasten. */
    private void unloadMacro() {
        currentLoaded = null;
        headerLabel.setText(" ");
        actionTableModel.setThumbsDir(null);
        actionTableModel.setActions(List.of());
        playButton.setEnabled(false);
        setDirty(false);
        updateStepButtons();
    }


    /**
     * Name und Beschreibung in einem Dialog (`docs/plan.md` §33): erst umbenennen, dann die
     * Beschreibung schreiben — schlägt das Umbenennen fehl, bleibt die Beschreibung unangetastet.
     */
    private void editNameAndDescription(TreeEntry.MacroEntry entry) {
        String oldDescription;
        try {
            oldDescription = currentDescription(entry.relativePath());
        } catch (IOException e) {
            reportFailure("Makro konnte nicht geladen werden: ", e);
            return;
        }
        JTextField nameField = new JTextField(entry.name(), 24);
        JTextField descriptionField = new JTextField(oldDescription != null ? oldDescription : "", 24);
        JPanel panel = new JPanel(new GridLayout(4, 1, 4, 4));
        panel.add(new JLabel("Name:"));
        panel.add(nameField);
        panel.add(new JLabel("Beschreibung (optional):"));
        panel.add(descriptionField);

        int choice = JOptionPane.showConfirmDialog(this, panel, "Name und Beschreibung",
                JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        String newName = nameField.getText().trim();
        if (newName.isEmpty()) {
            setStatus("Kein Name angegeben — nichts geändert");
            return;
        }
        Path path = renameIfChanged(entry, newName);
        if (path == null) {
            return;
        }
        String newDescription = MacroDescription.normalize(descriptionField.getText());
        if (!Objects.equals(newDescription, oldDescription)) {
            updateDescription(path, newDescription);
        }
    }

    /** Beim offenen Makro aus dem Editor-Stand, sonst frisch von der Platte. */
    private String currentDescription(Path relativePath) throws IOException {
        return isOpenInEditor(relativePath)
                ? currentLoaded.macro().description
                : store.load(relativePath).macro().description;
    }

    /** Liefert den (ggf. neuen) Pfad — {@code null}, wenn das Umbenennen fehlgeschlagen ist. */
    private Path renameIfChanged(TreeEntry.MacroEntry entry, String newName) {
        if (newName.equals(entry.name())) {
            return entry.relativePath();
        }
        try {
            Path newPath = store.rename(entry.relativePath(), newName);
            showRelocated(entry.relativePath(), newPath, "Umbenannt: " + newPath);
            return newPath;
        } catch (IOException e) {
            reportFailure("Umbenennen fehlgeschlagen: ", e);
            return null;
        }
    }

    private boolean isOpenInEditor(Path relativePath) {
        return currentLoaded != null && currentLoaded.relativePath().equals(relativePath);
    }

    /**
     * Schreibt nur die Beschreibung. Ist das Makro im Editor offen, bleiben ungespeicherte
     * Schritt-Änderungen ungespeichert (und das {@code *} im Titel stehen); {@code currentLoaded}
     * übernimmt den neuen Zeitstempel, damit ein späteres Speichern keinen falschen Konflikt meldet.
     */
    private void updateDescription(Path path, String description) {
        try {
            if (isOpenInEditor(path)) {
                LoadedMacro updated = store.updateDescription(currentLoaded, description);
                currentLoaded.macro().description = description;
                currentLoaded = new LoadedMacro(path, currentLoaded.macro(), updated.lastModified());
                headerLabel.setText(headerText(currentLoaded.macro()));
            } else {
                store.updateDescription(path, description);
            }
            setStatus("Beschreibung gespeichert: " + path);
        } catch (ExternalChangeException e) {
            setStatus("Beschreibung nicht gespeichert — Datei wurde extern geändert, bitte Makro neu laden");
        } catch (IOException e) {
            reportFailure("Beschreibung konnte nicht gespeichert werden: ", e);
        }
    }

    private void moveMacro(TreeEntry.MacroEntry entry) {
        String current = entry.relativePath().getParent() != null ? entry.relativePath().getParent().toString() : "";
        String target = JOptionPane.showInputDialog(this,
                "Zielkategorie (z. B. Buchhaltung/Monatlich, leer = oberste Ebene):", current);
        if (target == null) {
            return;
        }
        Path targetDir = target.isBlank() ? Path.of("") : Path.of(target.trim());
        try {
            Path newPath = store.move(entry.relativePath(), targetDir);
            showRelocated(entry.relativePath(), newPath, "Verschoben nach: " + newPath);
        } catch (IOException e) {
            reportFailure("Verschieben fehlgeschlagen: ", e);
        }
    }

    /**
     * Gemeinsamer Abschluss von Umbenennen und Verschieben: Baum, Auswahl, Status, Zeitplan.
     * Ist das Makro im Editor offen, wird es nur auf den neuen Pfad umgehängt, statt über den
     * Auswahl-Listener neu geladen zu werden — ungespeicherte Änderungen bleiben erhalten, keine
     * „Verwerfen?"-Rückfrage (`docs/plan.md` §33, „Offener Fund").
     */
    private void showRelocated(Path oldPath, Path newPath, String status) {
        boolean wasOpen = isOpenInEditor(oldPath);
        suppressTreeSelection = true;
        try {
            refreshTree();
        } finally {
            suppressTreeSelection = false;
        }
        if (wasOpen) {
            currentLoaded = currentLoaded.relocatedTo(newPath);
            actionTableModel.setThumbsDir(store.thumbsDir(newPath));
            updateTitle();
            selectMacroSilently(newPath);
        } else {
            selectMacro(newPath);
        }
        setStatus(status);
        retargetSchedules(oldPath, newPath);
    }

    /**
     * Zieht die Zeitplan-Einträge eines umbenannten/verschobenen Makros nach. Eigener
     * Fehlerpfad: Das Makro ist zu diesem Zeitpunkt schon erfolgreich umbenannt — ein Fehler
     * hier darf nicht als „Umbenennen fehlgeschlagen" erscheinen.
     */
    private void retargetSchedules(Path oldPath, Path newPath) {
        try {
            if (scheduleStore.retarget(oldPath, newPath) > 0) {
                scheduler.reload();
            }
        } catch (IOException e) {
            reportFailure("Zeitplan-Einträge konnten nicht nachgezogen werden: ", e);
        }
    }

    private JLabel buildStatusBar() {
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        statusLabel.setFont(RepeatoTheme.monospace(11));
        statusLabel.setForeground(RepeatoTheme.textMuted());
        return statusLabel;
    }

    // --- Baum / Auswahl -----------------------------------------------------------------

    private void refreshTree() {
        try {
            List<TreeEntry> roots = store.listTree();
            // Reihenfolge wichtig: setRoots() löst intern sofort einen ersten Render-/
            // Breitenmessungs-Durchlauf aus (JTree cacht Zeilenbreiten ab diesem Zeitpunkt) —
            // die Zähler müssen also VOR setRoots() feststehen, sonst bleibt die Zeile auf die
            // schmalere Breite ohne Zähler geclippt, selbst wenn spätere Renderer-Aufrufe den
            // Zähler schon enthalten.
            reloadMacroStepCounts(roots);
            treeModel.setRoots(roots);
        } catch (IOException e) {
            reportStatusFailure("Makrobaum konnte nicht gelesen werden: ", e);
        }
    }

    /**
     * Lädt jedes Makro einmal nur für die Schritt-Zahl im Baum (Mockup 1a) — vertretbar bei
     * den hier üblichen Makrozahlen (persönliche Sammlung, keine Massendaten); ein einzelner
     * Ladefehler blendet den Zähler für dieses Makro nur aus, statt den Baumaufbau zu stören.
     */
    private void reloadMacroStepCounts(List<TreeEntry> roots) {
        macroStepCounts.clear();
        TreeEntry.flattenMacros(roots).forEach(entry -> {
            try {
                macroStepCounts.put(entry.relativePath(), store.load(entry.relativePath()).macro().actions.size());
            } catch (IOException e) {
                log.debug("Schritt-Zahl für {} konnte nicht ermittelt werden", entry.relativePath(), e);
            }
        });
    }

    private void selectMacro(Path relativePath) {
        TreePath path = treeModel.findPath(relativePath);
        if (path == null) {
            return;
        }
        tree.setSelectionPath(path);
        tree.scrollPathToVisible(path);
    }

    private void onTreeSelectionChanged() {
        if (suppressTreeSelection) {
            return;
        }
        Object selected = tree.getLastSelectedPathComponent();
        if (!(selected instanceof TreeEntry.MacroEntry entry)) {
            playButton.setEnabled(false);
            return;
        }
        if (dirty && !confirmDiscardChanges()) {
            // Auswahl auf das bisherige Makro zurücksetzen, ohne erneut diesen Listener auszulösen
            selectMacroSilently(currentLoaded != null ? currentLoaded.relativePath() : null);
            return;
        }
        try {
            currentLoaded = store.load(entry.relativePath());
            Macro macro = currentLoaded.macro();
            headerLabel.setText(headerText(macro));
            actionTableModel.setThumbsDir(store.thumbsDir(entry.relativePath()));
            actionTableModel.setActions(macro.actions);
            updateStartButtons();
            setDirty(false);
            updateStepButtons();
            setStatus("Geladen: " + entry.name());
        } catch (IOException e) {
            // Sonst spielte „Wiedergabe" das vorherige Makro, obwohl ein anderes markiert ist (`docs/plan.md` §39)
            unloadMacro();
            reportStatusFailure("Makro " + entry.relativePath() + " konnte nicht geladen werden: ", e);
        }
    }

    /** Fragt nach, wenn ungespeicherte Änderungen durch den Makrowechsel verworfen würden (§14). */
    private boolean confirmDiscardChanges() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Ungespeicherte Änderungen verwerfen?", "Ungespeicherte Änderungen",
                JOptionPane.YES_NO_OPTION);
        return choice == JOptionPane.YES_OPTION;
    }

    private void selectMacroSilently(Path relativePath) {
        suppressTreeSelection = true;
        try {
            if (relativePath != null) {
                selectMacro(relativePath);
            } else {
                tree.clearSelection();
            }
        } finally {
            suppressTreeSelection = false;
        }
    }

    // --- Schritt-Editor (S6) --------------------------------------------------------------

    private void editSelectedStep() {
        int row = actionTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        Action action = actionTableModel.getAction(row);
        List<String> macroRefs = action instanceof RunMacroAction ? callableMacroRefs() : List.of();
        ActionEditDialog.Result result = ActionEditDialog.edit(this, action, row, actionTableModel.getRowCount(),
                actionTableModel.thumbnailIcon(row), macroRefs);
        switch (result) {
            case SAVED -> {
                actionTableModel.fireRowChanged(row);
                setDirty(true);
            }
            case DUPLICATE -> {
                int newRow = actionTableModel.duplicate(row);
                actionTable.getSelectionModel().setSelectionInterval(newRow, newRow);
                setDirty(true);
            }
            case MOVE_UP -> moveSelectedStep(-1);
            case MOVE_DOWN -> moveSelectedStep(1);
            case DELETE -> deleteSelectedStep();
            case CONVERT_TO_CLICK -> {
                actionTableModel.replace(row, ((ClickElementAction) action).toPlainClick());
                setDirty(true);
            }
            case CANCELLED -> { }
        }
    }

    /**
     * Fügt hinter dem gewählten Schritt (ohne Auswahl: am Ende) einen {@code RUN_MACRO}-Schritt
     * ein (`docs/plan.md` §27). Wie jede Änderung im Schritt-Editor erst mit „Speichern“ auf
     * der Platte.
     */
    private void insertMacroCall() {
        if (currentLoaded == null) {
            return;
        }
        List<String> macroRefs = callableMacroRefs();
        if (macroRefs.isEmpty()) {
            setStatus("Kein anderes Makro vorhanden, das aufgerufen werden könnte");
            return;
        }
        MacroPickerDialog.pick(this, macroRefs).ifPresent(target -> {
            RunMacroAction call = new RunMacroAction();
            call.macro = target;
            int newRow = actionTableModel.insertAfter(actionTable.getSelectedRow(), call);
            actionTable.getSelectionModel().setSelectionInterval(newRow, newRow);
            setDirty(true);
            updateStepButtons();
        });
    }

    /** Alle Makros als Verweis (`docs/plan.md` §27) außer dem gerade geöffneten — ein Selbstaufruf wäre ein Zyklus. */
    private List<String> callableMacroRefs() {
        try {
            String self = currentLoaded != null ? MacroReference.of(currentLoaded.relativePath()) : null;
            return TreeEntry.flattenMacros(store.listTree()).stream()
                    .map(entry -> MacroReference.of(entry.relativePath()))
                    .filter(ref -> !ref.equals(self))
                    .toList();
        } catch (IOException e) {
            reportStatusFailure("Makroliste konnte nicht gelesen werden: ", e);
            return List.of();
        }
    }

    private void deleteSelectedStep() {
        int row = actionTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        actionTableModel.delete(row);
        setDirty(true);
        updateStepButtons();
    }

    private void moveSelectedStep(int direction) {
        int row = actionTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        if (direction < 0) {
            actionTableModel.moveUp(row);
            row = Math.max(0, row - 1);
        } else {
            actionTableModel.moveDown(row);
            row = Math.min(actionTableModel.getRowCount() - 1, row + 1);
        }
        actionTable.getSelectionModel().setSelectionInterval(row, row);
        setDirty(true);
    }

    private void saveSteps() {
        if (currentLoaded == null) {
            return;
        }
        Macro edited = actionTableModel.editedCopyOf(currentLoaded.macro());

        if (saveCurrent(edited)) {
            setDirty(false);
            macroStepCounts.put(currentLoaded.relativePath(), edited.actions.size());
            // treeDidChange() statt repaint(): JTree cacht Zeilenbreiten und würde einen
            // gewachsenen Zähler sonst auf die alte (schmalere) Breite clippen.
            tree.treeDidChange();
        }
    }

    private void setDirty(boolean dirty) {
        this.dirty = dirty;
        updateTitle();
    }

    private void updateTitle() {
        String name = currentMacroName();
        if (name == null) {
            setTitle("Repeato");
            return;
        }
        setTitle("Repeato — " + name + (dirty ? " *" : ""));
    }

    /** Dateiname des aktuell geladenen Makros ohne Pfad — {@code null}, wenn keins geladen ist. */
    private String currentMacroName() {
        return currentLoaded != null ? currentLoaded.relativePath().getFileName().toString() : null;
    }

    private String headerText(Macro macro) {
        String description = macro.description != null ? HtmlText.escape(macro.description) : "(ohne Beschreibung)";
        return "<html><div style='font-size:15px;font-weight:600;color:" + RepeatoTheme.textPrimaryHex() + "'>"
                + description + "</div>"
                + "<div style='font-family:" + RepeatoTheme.MONOSPACE_FONT + ";font-size:11px;color:"
                + RepeatoTheme.textMutedHex() + "'>"
                + macro.actions.size() + " Schritte &nbsp;·&nbsp; " + macro.coordinateMode + "</div></html>";
    }

    // --- Startsperre (`docs/plan.md` §40) -------------------------------------------------

    /** Nur auf dem EDT aufrufen, dort ändern sich auch alle vier Zustände. */
    private Optional<StartGuard.Blocker> startBlocker() {
        return StartGuard.blockedBy(recording, playing, activeCountdown != null, activeScheduledStartWindow != null);
    }

    /** Meldet nur das Vorwarnfenster: Bei allem anderen hat der Nutzer den Vorgang selbst gestartet. */
    private boolean isManualStartBlocked() {
        Optional<StartGuard.Blocker> blocker = startBlocker();
        if (blocker.equals(Optional.of(StartGuard.Blocker.SCHEDULED_START))) {
            setStatus("Ein geplanter Lauf steht bevor — zuerst im Vorwarnfenster abbrechen");
        }
        return blocker.isPresent();
    }

    /**
     * Graut Aufnahme- und Wiedergabe-Knopf aus, solange nichts starten darf — nach jeder Änderung
     * eines der vier Zustände aufzurufen. Während einer Aufnahme ist der Aufnahme-Knopf der Stopp-Knopf.
     */
    private void updateStartButtons() {
        boolean free = startBlocker().isEmpty();
        recordButton.setEnabled(free || recording);
        playButton.setEnabled(free && currentLoaded != null);
    }

    private static String blockerText(StartGuard.Blocker blocker) {
        return switch (blocker) {
            case RECORDING -> "Aufnahme läuft";
            case PLAYBACK -> "Wiedergabe läuft";
            case COUNTDOWN -> "Countdown läuft";
            case SCHEDULED_START -> "anderer geplanter Lauf steht bevor";
        };
    }

    // --- Aufnahme -----------------------------------------------------------------------

    /**
     * Woher ein Aufnahme-Stopp kommt (`docs/plan.md` §28): Über die eigene Oberfläche
     * ausgelöst, steht der auslösende Klick in der Aufnahme und muss heraus; per Hotkey
     * ausgelöst, ist das letzte Mausereignis ein echtes und bleibt.
     */
    private enum StopSource { HOTKEY, OWN_UI }

    private void toggleRecording(StopSource source) {
        if (recording) {
            stopRecording(source);
            return;
        }
        if (isManualStartBlocked()) {
            return;
        }
        if (!globalHookActive) {
            setStatus("Aufnahme nicht möglich — globaler Eingabe-Hook nicht verfügbar");
            return;
        }
        countdownCancelled = false;
        showCountdown("Aufnahme", "Stoppen mit " + stopRecordingHotkeyText(),
                this::startRecordingNow, this::updateStartButtons);
        updateStartButtons();
    }

    /**
     * Countdown-Karte vor Aufnahme und Wiedergabe (S-UI3, Mockup 1d links) — {@code
     * countdownCancelled} bleibt die Abbruchquelle für Not-Aus-Hotkey und Stopp-Knopf, die
     * Karte kennt zusätzlich Esc und ihren eigenen Abbrechen-Knopf.
     */
    private void showCountdown(String title, String subtitle, Runnable onFinish, Runnable onCancel) {
        activeCountdown = CountdownOverlay.show(this, title, subtitle, settings.countdownSecondsManual,
                () -> countdownCancelled,
                () -> {
                    activeCountdown = null;
                    onFinish.run();
                },
                () -> {
                    activeCountdown = null;
                    setStatus("Abgebrochen");
                    onCancel.run();
                });
    }

    private String stopRecordingHotkeyText() {
        return HotkeyText.display(settings.hotkeyToggleRecording);
    }

    private void startRecordingNow() {
        RecorderConfig config = new RecorderConfig(settings.mouseSampleIntervalMs, settings.mouseSampleDistancePx,
                settings.screenshotWidth, settings.screenshotHeight);
        ScreenCapture screenCapture = screenCaptureForRecording();
        // Eingeschaltet, aber nicht verfügbar (`docs/plan.md` §44) — abgeschaltet ist kein Hinweis wert
        boolean screenshotsUnavailable = screenshotsCheckBox.isSelected() && screenCapture == ScreenCapture.NONE;
        recorder = new Recorder(new SystemClock(), screenCapture, config, elementProbeForRecording());
        controlCenter.setRecorder(recorder);
        recording = true;
        recordButton.setText("■ Stopp Aufnahme");
        updateStartButtons();
        setState(TrayIconController.State.RECORDING);
        setStatus(screenshotsUnavailable ? "Aufnahme läuft … (ohne Klick-Screenshots)" : "Aufnahme läuft …");
        recordingBar = RecordingBar.show(stopRecordingHotkeyText(),
                () -> stopRecording(StopSource.OWN_UI), this::discardRecording);
    }

    private void stopRecording(StopSource source) {
        endRecording();
        if (source == StopSource.OWN_UI) {
            recorder.removeTrailingClick();
        }
        List<RecordedEvent> recorded = recorder.recording();
        if (recorded.isEmpty()) {
            setStatus("Aufnahme beendet — keine Ereignisse");
            return;
        }
        List<ScreenInfo> screens = AwtScreens.current();
        List<Action> actions = Compactor.compactRecording(recorded, recorder.startedAt(), recorder.endedAt(),
                settings.defaultCoordinateMode, screens, true);
        promptAndSaveNewMacro(actions, screens);
    }

    /**
     * „Verwerfen" in der Aufnahme-Leiste (Mockup 1c): beendet die Aufnahme ohne Speichern-Dialog.
     * Mit Rückfrage, weil sonst eine lange Aufnahme mit einem Klick weg wäre. Der Verwerfen-Klick
     * fliegt sofort aus der Aufnahme, und solange die Rückfrage offen ist, ist der Recorder
     * stummgeschaltet — sonst landeten bei „Weiter aufnehmen" beide Klicks mitten im Makro
     * (`docs/plan.md` §28).
     */
    private void discardRecording() {
        if (!recording) {
            return;
        }
        recorder.removeTrailingClick();
        recorder.setSuspended(true);
        boolean confirmed = confirmDiscardRecording();
        if (!recording) {
            return; // während der Rückfrage per Hotkey gestoppt
        }
        if (!confirmed) {
            recorder.setSuspended(false);
            return;
        }
        endRecording();
        int discarded = recorder.events().size();
        setStatus("Aufnahme verworfen (" + discarded + " Ereignisse nicht gespeichert)");
    }

    /**
     * Der Dialog muss selbst {@code alwaysOnTop} sein — das Hauptfenster liegt während einer
     * Aufnahme typischerweise hinter der aufgezeichneten Anwendung, und die Aufnahme-Leiste ist
     * kein Fenster, das seine Kindfenster nach vorn zieht.
     */
    private boolean confirmDiscardRecording() {
        JOptionPane pane = new JOptionPane(
                "<html><div style='width:320px'>Die bisher erfassten Schritte werden nicht gespeichert.<br>"
                        + "Mit „Stoppen\" kannst du sie stattdessen als neues Makro ablegen.</div></html>",
                JOptionPane.WARNING_MESSAGE, JOptionPane.YES_NO_OPTION, null,
                new Object[]{DISCARD_OPTION, KEEP_RECORDING_OPTION}, KEEP_RECORDING_OPTION);
        JDialog dialog = pane.createDialog(recordingBar, "Aufnahme verwerfen?");
        dialog.setAlwaysOnTop(true);
        dialog.setVisible(true);
        dialog.dispose();
        return DISCARD_OPTION.equals(pane.getValue());
    }

    /**
     * Gemeinsamer Abschluss von Stoppen und Verwerfen: Hook abklemmen, Oberfläche zurückstellen,
     * schwebende Leiste schließen. Danach kommt nichts mehr beim Recorder an, seine Ereignisse
     * sind stabil.
     */
    private void endRecording() {
        controlCenter.setRecorder(null);
        recorder.stop();
        recording = false;
        recordButton.setText("● Aufnahme");
        updateStartButtons();
        setState(TrayIconController.State.IDLE);
        closeRecordingBar();
    }

    private void closeRecordingBar() {
        if (recordingBar != null) {
            recordingBar.close();
            recordingBar = null;
        }
    }

    /**
     * `docs/plan.md` §11: Klick-Screenshots sind abschaltbar. Ein Fehlschlag beim Aufbau von
     * {@code Robot} (z. B. keine grafische Sitzung) darf die Aufnahme nicht verhindern —
     * Screenshots sind entbehrlich, dann läuft die Aufnahme einfach ohne sie weiter.
     */
    private ScreenCapture screenCaptureForRecording() {
        if (!screenshotsCheckBox.isSelected()) {
            return ScreenCapture.NONE;
        }
        try {
            return new RobotScreenCapture();
        } catch (AWTException e) {
            log.warn("Klick-Screenshots nicht verfügbar (keine grafische Sitzung?)", e);
            return ScreenCapture.NONE;
        }
    }

    /**
     * Nur bei eingeschalteter Barrierefreiheit und 100 % Skalierung — die Umrechnung zwischen
     * AT-SPI- und Hook-Koordinaten ist sonst ungeklärt (`docs/plan.md` §36).
     */
    private ElementProbe elementProbeForRecording() {
        if (!elementTree.isAvailable() || !elementTree.isAccessibilityEnabled()) {
            return ElementProbe.NONE;
        }
        if (AwtScreens.query().stream().anyMatch(m -> m.scaleX() != 1.0 || m.scaleY() != 1.0)) {
            log.info("Bedienelemente werden bei Bildschirmskalierung ungleich 100 % nicht aufgenommen");
            return ElementProbe.NONE;
        }
        return new BackgroundElementProbe(elementTree, elementProbeExecutor, new SystemClock());
    }

    private void promptAndSaveNewMacro(List<Action> actions, List<ScreenInfo> screens) {
        JTextField categoryField = new JTextField();
        JTextField nameField = new JTextField();
        JTextField descriptionField = new JTextField();
        JPanel panel = new JPanel(new GridLayout(3, 2, 4, 4));
        panel.add(new JLabel("Kategorie (optional, z. B. Buchhaltung/Monatlich):"));
        panel.add(categoryField);
        panel.add(new JLabel("Name:"));
        panel.add(nameField);
        panel.add(new JLabel("Beschreibung (optional):"));
        panel.add(descriptionField);

        int choice = JOptionPane.showConfirmDialog(this, panel, "Aufnahme speichern",
                JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION) {
            setStatus("Aufnahme verworfen (" + actions.size() + " Schritte nicht gespeichert)");
            return;
        }
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            setStatus("Kein Name angegeben — Aufnahme verworfen");
            return;
        }
        String category = categoryField.getText().trim();
        Path relativePath = category.isEmpty()
                ? Path.of(name + Store.MACRO_EXTENSION)
                : Path.of(category, name + Store.MACRO_EXTENSION);

        Macro macro = new Macro();
        macro.formatVersion = MacroCodec.CURRENT_FORMAT_VERSION;
        macro.description = MacroDescription.normalize(descriptionField.getText());
        macro.createdAt = OffsetDateTime.now();
        macro.coordinateMode = settings.defaultCoordinateMode;
        macro.recordedScreens = screens;
        macro.actions = actions;

        try {
            store.createNew(relativePath, macro);
            refreshTree();
            selectMacro(relativePath);
            setStatus("Gespeichert: " + relativePath);
        } catch (IOException e) {
            reportFailure("Speichern fehlgeschlagen: ", e);
        }
    }

    // --- Wiedergabe ---------------------------------------------------------------------

    /**
     * Makro, Pfad und Optionen stehen schon hier fest, nicht erst nach dem Countdown: Es startet
     * genau das, was die Karte ankündigt, auch wenn inzwischen ein anderes Makro angeklickt wurde
     * (`docs/plan.md` §39). Gespielt wird der Bearbeitungsstand inklusive ungespeicherter
     * Änderungen (§27).
     */
    private void startPlayback() {
        if (currentLoaded == null || isManualStartBlocked()) {
            return;
        }
        Macro macro = actionTableModel.editedCopyOf(currentLoaded.macro());
        String macroPath = MacroReference.of(currentLoaded.relativePath());
        PlaybackOptions options = manualPlaybackOptions();
        countdownCancelled = false;
        stopButton.setEnabled(true);
        showCountdown(macroDisplayName(), playbackSummary(), () -> playMacro(macro, macroPath, options), () -> {
            updateStartButtons();
            stopButton.setEnabled(false);
        });
        updateStartButtons();
    }

    /** Dateiname ohne Endung — Identität eines Makros ist der Dateiname (`docs/plan.md` §12). */
    private String macroDisplayName() {
        return Store.baseName(currentLoaded.relativePath());
    }

    /** Untertitel der Countdown-Karte: die Wiedergabeparameter, mit denen gleich gestartet wird (Mockup 1d). */
    private String playbackSummary() {
        String speed = String.valueOf(speedSpinner.getValue()).replace('.', ',') + "× Geschwindigkeit";
        String repeats = infiniteCheckBox.isSelected()
                ? "endlos"
                : repeatSpinner.getValue() + " Durchläufe";
        return speed + " · " + repeats + (dryRunCheckBox.isSelected() ? " · Dry-Run" : "");
    }

    /** Wiedergabeparameter aus der Werkzeugleiste. */
    private PlaybackOptions manualPlaybackOptions() {
        double speedFactor = (double) speedSpinner.getValue();
        boolean infiniteRepeat = infiniteCheckBox.isSelected();
        int repeatCount = (int) repeatSpinner.getValue();
        return new PlaybackOptions(dryRunCheckBox.isSelected(), settings.typeTextIntervalMs,
                speedFactor, infiniteRepeat, repeatCount, settings.repeatPauseMs, effectiveDelayCapMs());
    }

    private boolean ensurePlayer() {
        if (player != null) {
            return true;
        }
        try {
            player = new Player(new EchoSuppressingInputSink(new RobotInputSink(), echo), new SystemTimeSource(),
                    store::loadReference, elementTree);
            return true;
        } catch (AWTException e) {
            reportStatusFailure("Wiedergabe nicht möglich (keine grafische Sitzung?): ", e);
            updateStartButtons();
            stopButton.setEnabled(false);
            return false;
        }
    }

    /**
     * Startet eine Wiedergabe unabhängig von der Baumauswahl (`docs/plan.md` §13) — vom
     * Play-Knopf ({@link #startPlayback()}) ebenso genutzt wie von einem fälligen
     * Zeitplan-Lauf ({@link #triggerScheduledRun}), der ohne Baumauswahl startet.
     */
    void playMacro(Macro macro, String macroPath, PlaybackOptions options) {
        if (!ensurePlayer()) {
            return;
        }
        playing = true;
        paused = false;
        updateStartButtons();
        pauseButton.setText("Pause");
        pauseButton.setEnabled(true);
        stopButton.setEnabled(true);
        setState(TrayIconController.State.PLAYING);
        setStatus("Wiedergabe läuft …");

        new SwingWorker<PlaybackResult, Void>() {
            @Override
            protected PlaybackResult doInBackground() {
                return player.play(macro, macroPath, options);
            }

            @Override
            protected void done() {
                playing = false;
                updateStartButtons();
                stopButton.setEnabled(false);
                pauseButton.setEnabled(false);
                setState(TrayIconController.State.IDLE);
                try {
                    setStatus(describe(get()));
                } catch (Exception e) {
                    log.error("Wiedergabe fehlgeschlagen", e);
                    setStatus(ErrorText.describe("Wiedergabe fehlgeschlagen: ", e));
                }
            }
        }.execute();
    }

    private String describe(PlaybackResult result) {
        StringBuilder sb = new StringBuilder(result.status().toString())
                .append(" — ").append(result.actionsExecuted()).append(" Schritte, ")
                .append(result.runsCompleted()).append(" Durchläufe");
        if (!result.warnings().isEmpty()) {
            sb.append(" — Warnungen: ").append(String.join("; ", result.warnings()));
        }
        if (result.errorMessage() != null) {
            sb.append(" — Fehler: ").append(result.errorMessage());
        }
        return sb.toString();
    }

    private void stopPlayback() {
        if (player != null) {
            player.requestStop();
        }
    }

    private void togglePause() {
        if (player == null || !playing) {
            return;
        }
        if (paused) {
            player.requestResume();
            pauseButton.setText("Pause");
        } else {
            player.requestPause();
            pauseButton.setText("Fortsetzen");
        }
        paused = !paused;
    }

    /** Stop-Knopf: bricht sowohl einen laufenden Countdown als auch eine laufende Wiedergabe ab. */
    private void onStopClicked() {
        cancelCountdown();
        stopPlayback();
    }

    /**
     * {@code countdownCancelled} bleibt gesetzt, auch wenn gerade keine Karte offen ist: Der
     * Countdown fragt das Feld pro Tick ab, und ein Abbruch darf nicht davon abhängen, ob die
     * Karte selbst erreichbar war.
     */
    private void cancelCountdown() {
        countdownCancelled = true;
        if (activeCountdown != null) {
            activeCountdown.cancel();
        }
    }

    /**
     * Der Not-Aus-Hotkey (`Pause`) hat je nach Situation dieselbe Bedeutung wie der
     * Stopp-Knopf für Aufnahme oder Wiedergabe — „ein Knopf, kontextabhängige Bedeutung"
     * (`docs/plan.md` §10).
     */
    private void notAus() {
        cancelCountdown();
        if (activeScheduledStartWindow != null) {
            activeScheduledStartWindow.cancel();
        } else if (recording) {
            stopRecording(StopSource.HOTKEY);
        } else if (playing) {
            stopPlayback();
        }
    }

    // --- Zeitplan (`docs/plan.md` §13) ----------------------------------------------------

    /**
     * Reagiert auf einen fälligen Zeitplan-Lauf ({@link Scheduler.Listener#onDue}) — vom
     * Scheduler-Hintergrundthread aus `Main` aufgerufen, deshalb der Sprung auf den EDT. Läuft
     * gerade etwas anderes, entfällt der Lauf und wird nicht nachgeholt (`docs/plan.md` §40).
     */
    public void triggerScheduledRun(Macro macro, String macroName, ScheduleEntry entry) {
        SwingUtilities.invokeLater(() -> {
            Optional<StartGuard.Blocker> blocker = startBlocker();
            if (blocker.isPresent()) {
                reportSkippedRun(macroName, entry, blockerText(blocker.get()));
                return;
            }
            activeScheduledStartWindow = ScheduledStartWindow.show(this, macroName, ScheduleText.describe(entry),
                    settings.countdownSecondsScheduled,
                    () -> {
                        activeScheduledStartWindow = null;
                        playMacro(macro, entry.macroPath, scheduledPlaybackOptions());
                    },
                    () -> {
                        activeScheduledStartWindow = null;
                        updateStartButtons();
                    });
            updateStartButtons();
        });
    }

    private void reportSkippedRun(String macroName, ScheduleEntry entry, String reason) {
        log.info("Geplanter Lauf übersprungen: {} ({})", entry.macroPath, reason);
        setStatus("Geplanter Lauf übersprungen: " + macroName + " (" + reason + ")");
    }

    /**
     * Feste Wiedergabeparameter für Zeitplan-Läufe (`docs/plan.md` §13: "keine
     * Wiedergabeparameter pro Zeitplan-Eintrag") — nur Tippintervall/Pause/Delay-Kappung
     * kommen aus den aktuellen Einstellungen, damit ein geplanter Lauf sich nicht anders
     * verhält als eine manuelle Wiedergabe mit Standardwerten.
     */
    private PlaybackOptions scheduledPlaybackOptions() {
        return new PlaybackOptions(false, settings.typeTextIntervalMs, 1.0, false, 1,
                settings.repeatPauseMs, effectiveDelayCapMs());
    }

    /** {@code 0} = keine Kappung — {@link PlaybackOptions} kennt "aus" nicht separat. */
    private int effectiveDelayCapMs() {
        return settings.delayCapEnabled ? settings.delayCapMs : 0;
    }

    /** Für verpasste/verwaiste Zeitplan-Läufe (`docs/plan.md` §13, §16) — sichtbar neben der Konsolen-Log-Zeile. */
    public void reportScheduleNotice(String text) {
        SwingUtilities.invokeLater(() -> setStatus(text));
    }

    // --- Speichern mit Konflikterkennung --------------------------------------------------

    /**
     * Speichert mit Konflikterkennung gegen externe Änderungen (§14) — von {@link #saveSteps()}
     * genutzt. Liefert {@code true}, wenn die Datei tatsächlich geschrieben wurde.
     */
    private boolean saveCurrent(Macro editedMacro) {
        if (currentLoaded == null) {
            return false;
        }
        try {
            currentLoaded = store.save(new LoadedMacro(currentLoaded.relativePath(), editedMacro, currentLoaded.lastModified()));
            setStatus("Gespeichert: " + currentLoaded.relativePath());
            return true;
        } catch (ExternalChangeException e) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Datei wurde extern geändert. Überschreiben?", "Externe Änderung",
                    JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return false;
            }
            try {
                LoadedMacro reloaded = store.load(currentLoaded.relativePath());
                currentLoaded = store.save(new LoadedMacro(reloaded.relativePath(), editedMacro, reloaded.lastModified()));
                setStatus("Überschrieben: " + currentLoaded.relativePath());
                return true;
            } catch (IOException ex) {
                reportFailure("Speichern fehlgeschlagen: ", ex);
                return false;
            }
        } catch (IOException e) {
            reportFailure("Speichern fehlgeschlagen: ", e);
            return false;
        }
    }

    // --- Fenster / Tray / Theme -----------------------------------------------------------

    private void onWindowClosing() {
        if (tray != null) {
            setVisible(false);
        } else {
            exitApplication();
        }
    }

    private void exitApplication() {
        if (recording) {
            stopRecording(StopSource.OWN_UI); // Tray-Menü/Fensterschließen; schließt die Aufnahme-Leiste mit
        }
        if (player != null) {
            player.requestStop();
        }
        System.exit(0);
    }

    private void setState(TrayIconController.State state) {
        if (tray != null) {
            tray.setState(state);
        }
    }

    private void setStatus(String text) {
        statusLabel.setText(text);
    }

    /**
     * Eine Änderung wurde nicht gespeichert oder ausgeführt: Log und Dialog (`docs/VISION.md`,
     * „Dem Nutzer melden", `docs/plan.md` §44).
     */
    private void reportFailure(String prefix, Exception e) {
        ErrorDialog.show(this, log, prefix, e);
    }

    /** Laden, Anzeigen oder Nebenschritt gescheitert: Log und Statuszeile (`docs/plan.md` §44). */
    private void reportStatusFailure(String prefix, Exception e) {
        String text = ErrorText.describe(prefix, e);
        log.warn("{}", text, e);
        setStatus(text);
    }

    /** Hinweise aus dem Programmstart (`docs/plan.md` §44, KI-5), gemeinsam in einer Statuszeile. */
    public void reportStartupNotices(List<String> notices) {
        if (!notices.isEmpty()) {
            setStatus(String.join(" · ", notices));
        }
    }

    private void onThemeToggled(boolean dark) {
        applyTheme(dark);
        settings.theme = dark ? "DARK" : "LIGHT";
        trySaveSettings();
    }

    private void applyTheme(boolean dark) {
        try {
            UIManager.setLookAndFeel(dark ? new FlatDarkLaf() : new FlatLightLaf());
        } catch (javax.swing.UnsupportedLookAndFeelException e) {
            reportStatusFailure("Theme konnte nicht gesetzt werden: ", e);
            return;
        }
        RepeatoTheme.apply(dark);
        SwingUtilities.updateComponentTreeUI(this);
        // Der L&F-Wechsel baut Unterkomponenten (z. B. Spinner-Pfeilknöpfe) neu — ohne Tooltip.
        attachToolbarHelp();
    }

    private void onCompactModeToggled(boolean compact) {
        applyCompactMode(compact);
        settings.compactMode = compact;
        trySaveSettings();
    }

    /**
     * Kompakt-Modus (S-UI6, `docs/plan.md` §26, Mockup 1g): eigene schwebende Karte
     * ({@link CompactBar}) statt geschrumpftem Hauptfenster — deshalb keine Menüleiste im
     * Kompakt-Modus erreichbar, das Vollfenster wird stattdessen komplett versteckt.
     */
    private void applyCompactMode(boolean compact) {
        if (compact) {
            showCompactBar();
            setVisible(false);
        } else {
            mainToolBar.add(recordButton, 0);
            mainToolBar.add(playButton, 1);
            mainToolBar.add(stopButton, 2);
            mainToolBar.revalidate();
            mainToolBar.repaint();
            if (compactBar != null) {
                compactBar.close();
                compactBar = null;
            }
            setVisible(true);
            toFront();
        }
    }

    /** Erzeugt die Kompakt-Karte, falls noch keine offen ist — idempotent für {@link #openPrimaryWindow()}. */
    private void showCompactBar() {
        if (compactBar != null) {
            return;
        }
        String name = currentMacroName();
        String macroLabel = name != null ? name : "Repeato";
        String repeatSummary = CompactStatusText.repeatSummary(
                (Integer) repeatSpinner.getValue(), infiniteCheckBox.isSelected());
        compactBar = CompactBar.show(macroLabel, repeatSummary, recordButton, playButton, stopButton,
                () -> {
                    onCompactModeToggled(false);
                    compactModeMenuItem.setSelected(false);
                });
    }

    /**
     * Bündelt das wiederkehrende Speichern (`docs/plan.md` §15, §44) für Einstellungen-Dialog und
     * Umschalter. Liefert {@code false}, wenn nicht gespeichert wurde; der Fehler ist dann schon gemeldet.
     */
    private boolean trySaveSettings() {
        try {
            settingsStore.save(settings);
            return true;
        } catch (IOException e) {
            reportFailure("Einstellungen konnten nicht gespeichert werden: ", e);
            return false;
        }
    }
}
