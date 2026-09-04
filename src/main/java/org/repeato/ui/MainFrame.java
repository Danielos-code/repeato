package org.repeato.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import org.repeato.backend.AwtScreens;
import org.repeato.backend.jnativehook.JNativeHookInputSource;
import org.repeato.backend.robot.RobotInputSink;
import org.repeato.control.ControlAction;
import org.repeato.control.ControlCenter;
import org.repeato.control.EchoSuppressingInputSink;
import org.repeato.control.EchoSuppressor;
import org.repeato.control.HotkeyDispatcher;
import org.repeato.io.MacroCodec;
import org.repeato.model.CoordinateMode;
import org.repeato.model.Macro;
import org.repeato.model.ScreenInfo;
import org.repeato.model.action.Action;
import org.repeato.player.PlaybackOptions;
import org.repeato.player.PlaybackResult;
import org.repeato.player.Player;
import org.repeato.player.SystemTimeSource;
import org.repeato.recorder.Compactor;
import org.repeato.recorder.RawEvent;
import org.repeato.recorder.Recorder;
import org.repeato.recorder.SystemClock;
import org.repeato.store.ExternalChangeException;
import org.repeato.store.LoadedMacro;
import org.repeato.store.Store;
import org.repeato.store.TreeEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JCheckBoxMenuItem;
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
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.AWTException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Hauptfenster (`docs/plan.md` §14): Ordnerbaum links, Schrittliste rechts (nur Anzeige —
 * der bearbeitbare Schritt-Editor kommt erst mit S6), Werkzeugleiste oben, Statuszeile
 * unten. Verdrahtet die bereits vorhandenen Kerne aus S2/S3/S5 (Player, Recorder, Compactor,
 * {@code ControlCenter}) gegen die produktiven Backends (Robot, JNativeHook).
 *
 * <p>Der globale Hook wird genau einmal für die Lebensdauer der App registriert
 * ({@link #installGlobalHook()}) — nicht mehr pro Aufnahme wie vor S5 — weil die drei
 * globalen Hotkeys auch außerhalb einer Aufnahme reagieren müssen (`docs/plan.md` §10). Der
 * einzige je übergebene Listener ist der von {@link Main} gebaute {@code ControlCenter}; eine
 * laufende Aufnahme klinkt sich nur noch über {@code controlCenter.setRecorder(...)} ein.
 */
public class MainFrame extends JFrame {

    private static final Logger log = LoggerFactory.getLogger(MainFrame.class);
    private static final int COUNTDOWN_SECONDS = 3;

    private final Store store;
    private final JNativeHookInputSource globalHook;
    private final ControlCenter controlCenter;
    private final HotkeyDispatcher hotkeys;
    private final EchoSuppressor echo;

    private final MacroTreeModel treeModel = new MacroTreeModel(List.of());
    private final ActionTableModel actionTableModel = new ActionTableModel();
    private final JTree tree = new JTree(treeModel);
    private final JLabel headerLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel("Bereit");
    private final JButton recordButton = new JButton("● Aufnahme");
    private final JButton playButton = new JButton("▶ Wiedergabe");
    private final JButton stopButton = new JButton("■ Stopp");
    private final JButton pauseButton = new JButton("Pause");
    private final JCheckBox dryRunCheckBox = new JCheckBox("Dry-Run");
    private final JSpinner speedSpinner = new JSpinner(new SpinnerNumberModel(1.0, 0.25, 5.0, 0.25));
    private final JSpinner repeatSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
    private final JCheckBox infiniteCheckBox = new JCheckBox("Endlos");

    private LoadedMacro currentLoaded;
    private TrayIconController tray;

    private Recorder recorder;
    private boolean recording;
    private boolean globalHookActive;
    private volatile boolean countdownCancelled;

    private Player player;
    private boolean playing;
    private boolean paused;

    public MainFrame(Store store, JNativeHookInputSource globalHook, ControlCenter controlCenter,
                      HotkeyDispatcher hotkeys, EchoSuppressor echo) {
        super("Repeato");
        this.store = store;
        this.globalHook = globalHook;
        this.controlCenter = controlCenter;
        this.hotkeys = hotkeys;
        this.echo = echo;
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
        setLocationRelativeTo(null);

        refreshTree();
    }

    public void installTray() {
        tray = TrayIconController.install(this, this::exitApplication).orElse(null);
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
            log.warn("Globaler Eingabe-Hook konnte nicht registriert werden", e);
            setStatus("Globale Hotkeys/Aufnahme nicht verfügbar: " + e.getMessage());
        }
    }

    /** Setzt Aufnahme-/Wiedergabe-Knöpfe zurück in den bereiten Zustand — an mehreren Stellen nötig, wenn weder Aufnahme noch Wiedergabe läuft. */
    private void enableRecordAndPlayButtons() {
        recordButton.setEnabled(true);
        playButton.setEnabled(true);
    }

    private void registerHotkeyHandlers() {
        hotkeys.on(ControlAction.TOGGLE_RECORDING, () -> SwingUtilities.invokeLater(this::toggleRecording));
        hotkeys.on(ControlAction.START_PLAYBACK, () -> SwingUtilities.invokeLater(this::startPlayback));
        hotkeys.on(ControlAction.STOP, () -> SwingUtilities.invokeLater(this::notAus));
    }

    // --- Aufbau -----------------------------------------------------------------------

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        JMenu viewMenu = new JMenu("Ansicht");
        JCheckBoxMenuItem darkTheme = new JCheckBoxMenuItem("Dunkles Thema");
        darkTheme.addActionListener(e -> applyTheme(darkTheme.isSelected()));
        viewMenu.add(darkTheme);
        menuBar.add(viewMenu);
        return menuBar;
    }

    private JToolBar buildToolBar() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        recordButton.addActionListener(e -> toggleRecording());
        playButton.addActionListener(e -> startPlayback());
        stopButton.addActionListener(e -> onStopClicked());
        pauseButton.addActionListener(e -> togglePause());
        infiniteCheckBox.addActionListener(e -> repeatSpinner.setEnabled(!infiniteCheckBox.isSelected()));
        toolBar.add(recordButton);
        toolBar.add(playButton);
        toolBar.add(stopButton);
        toolBar.add(pauseButton);
        toolBar.addSeparator();
        toolBar.add(new JLabel("Geschwindigkeit: "));
        toolBar.add(speedSpinner);
        toolBar.addSeparator();
        toolBar.add(new JLabel("Wiederholungen: "));
        toolBar.add(repeatSpinner);
        toolBar.add(infiniteCheckBox);
        toolBar.addSeparator();
        toolBar.add(dryRunCheckBox);
        return toolBar;
    }

    private JSplitPane buildSplitPane() {
        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.setCellRenderer(macroTreeCellRenderer());
        tree.addTreeSelectionListener(e -> onTreeSelectionChanged());
        tree.addMouseListener(treeContextMenuListener());
        JScrollPane treeScroll = new JScrollPane(tree);
        treeScroll.setPreferredSize(new Dimension(220, 0));

        JPanel rightPanel = new JPanel(new BorderLayout());
        headerLabel.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        rightPanel.add(headerLabel, BorderLayout.NORTH);
        JTable table = new JTable(actionTableModel);
        table.setFillsViewportHeight(true);
        rightPanel.add(new JScrollPane(table), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, treeScroll, rightPanel);
        split.setDividerLocation(220);
        return split;
    }

    private DefaultTreeCellRenderer macroTreeCellRenderer() {
        return new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree t, Object value, boolean sel, boolean exp,
                                                            boolean leaf, int row, boolean hasFocus) {
                String label = value instanceof TreeEntry entry ? entry.name() : String.valueOf(value);
                return super.getTreeCellRendererComponent(t, label, sel, exp, leaf, row, hasFocus);
            }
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
                if (path == null || !(path.getLastPathComponent() instanceof TreeEntry.MacroEntry entry)) {
                    return;
                }
                tree.setSelectionPath(path);
                showMacroContextMenu(entry, e.getX(), e.getY());
            }
        };
    }

    private void showMacroContextMenu(TreeEntry.MacroEntry entry, int x, int y) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem rename = new JMenuItem("Umbenennen…");
        rename.addActionListener(e -> renameMacro(entry));
        JMenuItem move = new JMenuItem("Verschieben…");
        move.addActionListener(e -> moveMacro(entry));
        menu.add(rename);
        menu.add(move);
        menu.show(tree, x, y);
    }

    private void renameMacro(TreeEntry.MacroEntry entry) {
        String newName = JOptionPane.showInputDialog(this, "Neuer Name:", entry.name());
        if (newName == null || newName.isBlank() || newName.equals(entry.name())) {
            return;
        }
        try {
            Path newPath = store.rename(entry.relativePath(), newName.trim());
            refreshTree();
            selectMacro(newPath);
            setStatus("Umbenannt: " + newPath);
        } catch (IOException e) {
            setStatus("Umbenennen fehlgeschlagen: ", e);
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
            refreshTree();
            selectMacro(newPath);
            setStatus("Verschoben nach: " + newPath);
        } catch (IOException e) {
            setStatus("Verschieben fehlgeschlagen: ", e);
        }
    }

    private JLabel buildStatusBar() {
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        return statusLabel;
    }

    // --- Baum / Auswahl -----------------------------------------------------------------

    private void refreshTree() {
        try {
            treeModel.setRoots(store.listTree());
        } catch (IOException e) {
            setStatus("Makrobaum konnte nicht gelesen werden: ", e);
        }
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
        Object selected = tree.getLastSelectedPathComponent();
        if (!(selected instanceof TreeEntry.MacroEntry entry)) {
            playButton.setEnabled(false);
            return;
        }
        try {
            currentLoaded = store.load(entry.relativePath());
            Macro macro = currentLoaded.macro();
            headerLabel.setText(headerText(macro));
            actionTableModel.setActions(macro.actions);
            playButton.setEnabled(true);
            setStatus("Geladen: " + entry.name());
        } catch (IOException e) {
            setStatus("Makro konnte nicht geladen werden: " + e.getMessage());
        }
    }

    private String headerText(Macro macro) {
        String description = macro.description != null ? macro.description : "(ohne Beschreibung)";
        return "<html>" + description + " &nbsp;·&nbsp; " + macro.actions.size() + " Schritte &nbsp;·&nbsp; "
                + macro.coordinateMode + "</html>";
    }

    // --- Aufnahme -----------------------------------------------------------------------

    private void toggleRecording() {
        if (recording) {
            stopRecording();
            return;
        }
        if (playing) {
            return;
        }
        if (!globalHookActive) {
            setStatus("Aufnahme nicht möglich — globaler Eingabe-Hook nicht verfügbar");
            return;
        }
        countdownCancelled = false;
        recordButton.setEnabled(false);
        playButton.setEnabled(false);
        CountdownRunner.run(statusLabel, COUNTDOWN_SECONDS, () -> countdownCancelled, this::startRecordingNow,
                this::enableRecordAndPlayButtons);
    }

    private void startRecordingNow() {
        recorder = new Recorder(new SystemClock());
        controlCenter.setRecorder(recorder);
        recording = true;
        recordButton.setEnabled(true);
        recordButton.setText("■ Stopp Aufnahme");
        playButton.setEnabled(false);
        setState(TrayIconController.State.RECORDING);
        setStatus("Aufnahme läuft …");
    }

    private void stopRecording() {
        controlCenter.setRecorder(null);
        recording = false;
        recordButton.setText("● Aufnahme");
        enableRecordAndPlayButtons();
        setState(TrayIconController.State.IDLE);

        List<RawEvent> events = recorder.events();
        if (events.isEmpty()) {
            setStatus("Aufnahme beendet — keine Ereignisse");
            return;
        }
        List<ScreenInfo> screens = AwtScreens.current();
        List<Action> actions = Compactor.compact(events, CoordinateMode.SCREEN_RELATIVE, screens, true);
        promptAndSaveNewMacro(actions, screens);
    }

    private void promptAndSaveNewMacro(List<Action> actions, List<ScreenInfo> screens) {
        JTextField categoryField = new JTextField();
        JTextField nameField = new JTextField();
        JPanel panel = new JPanel(new GridLayout(2, 2, 4, 4));
        panel.add(new JLabel("Kategorie (optional, z. B. Buchhaltung/Monatlich):"));
        panel.add(categoryField);
        panel.add(new JLabel("Name:"));
        panel.add(nameField);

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
        macro.createdAt = OffsetDateTime.now();
        macro.coordinateMode = CoordinateMode.SCREEN_RELATIVE;
        macro.recordedScreens = screens;
        macro.actions = actions;

        try {
            store.createNew(relativePath, macro);
            refreshTree();
            selectMacro(relativePath);
            setStatus("Gespeichert: " + relativePath);
        } catch (IOException e) {
            setStatus("Speichern fehlgeschlagen: ", e);
        }
    }

    // --- Wiedergabe ---------------------------------------------------------------------

    private void startPlayback() {
        if (currentLoaded == null || recording || playing) {
            return;
        }
        countdownCancelled = false;
        playButton.setEnabled(false);
        recordButton.setEnabled(false);
        stopButton.setEnabled(true);
        CountdownRunner.run(statusLabel, COUNTDOWN_SECONDS, () -> countdownCancelled, this::startPlaybackNow,
                () -> {
                    enableRecordAndPlayButtons();
                    stopButton.setEnabled(false);
                });
    }

    private void startPlaybackNow() {
        if (player == null) {
            try {
                player = new Player(new EchoSuppressingInputSink(new RobotInputSink(), echo), new SystemTimeSource());
            } catch (AWTException e) {
                setStatus("Wiedergabe nicht möglich (keine grafische Sitzung?): " + e.getMessage());
                enableRecordAndPlayButtons();
                stopButton.setEnabled(false);
                return;
            }
        }
        Macro macro = currentLoaded.macro();
        double speedFactor = (double) speedSpinner.getValue();
        boolean infiniteRepeat = infiniteCheckBox.isSelected();
        int repeatCount = (int) repeatSpinner.getValue();
        PlaybackOptions options = new PlaybackOptions(
                dryRunCheckBox.isSelected(), 15, speedFactor, infiniteRepeat, repeatCount, 500, 0);

        playing = true;
        paused = false;
        pauseButton.setText("Pause");
        pauseButton.setEnabled(true);
        stopButton.setEnabled(true);
        setState(TrayIconController.State.PLAYING);
        setStatus("Wiedergabe läuft …");

        new SwingWorker<PlaybackResult, Void>() {
            @Override
            protected PlaybackResult doInBackground() {
                return player.play(macro, options);
            }

            @Override
            protected void done() {
                playing = false;
                enableRecordAndPlayButtons();
                stopButton.setEnabled(false);
                pauseButton.setEnabled(false);
                setState(TrayIconController.State.IDLE);
                try {
                    setStatus(describe(get()));
                } catch (Exception e) {
                    setStatus("Wiedergabe fehlgeschlagen: " + e.getMessage());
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
        countdownCancelled = true;
        stopPlayback();
    }

    /**
     * Der Not-Aus-Hotkey (`Pause`) hat je nach Situation dieselbe Bedeutung wie der
     * Stopp-Knopf für Aufnahme oder Wiedergabe — „ein Knopf, kontextabhängige Bedeutung"
     * (`docs/plan.md` §10).
     */
    private void notAus() {
        countdownCancelled = true;
        if (recording) {
            stopRecording();
        } else if (playing) {
            stopPlayback();
        }
    }

    // --- Speichern mit Konflikterkennung --------------------------------------------------

    /** Für den Schritt-Editor (S6) vorgesehen — hier schon gegen externe Änderungen abgesichert. */
    void saveCurrent(Macro editedMacro) {
        if (currentLoaded == null) {
            return;
        }
        try {
            currentLoaded = store.save(new LoadedMacro(currentLoaded.relativePath(), editedMacro, currentLoaded.lastModified()));
            setStatus("Gespeichert: " + currentLoaded.relativePath());
        } catch (ExternalChangeException e) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Datei wurde extern geändert. Überschreiben?", "Externe Änderung",
                    JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) {
                try {
                    LoadedMacro reloaded = store.load(currentLoaded.relativePath());
                    currentLoaded = store.save(new LoadedMacro(reloaded.relativePath(), editedMacro, reloaded.lastModified()));
                    setStatus("Überschrieben: " + currentLoaded.relativePath());
                } catch (IOException ex) {
                    setStatus("Speichern fehlgeschlagen: ", ex);
                }
            }
        } catch (IOException e) {
            setStatus("Speichern fehlgeschlagen: ", e);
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
            stopRecording();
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

    private void setStatus(String prefix, IOException e) {
        setStatus(prefix + e.getMessage());
    }

    private void applyTheme(boolean dark) {
        try {
            UIManager.setLookAndFeel(dark ? new FlatDarkLaf() : new FlatLightLaf());
        } catch (javax.swing.UnsupportedLookAndFeelException e) {
            log.warn("Theme konnte nicht gesetzt werden", e);
            return;
        }
        SwingUtilities.updateComponentTreeUI(this);
    }
}
