package org.repeato;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import org.repeato.autostart.AutostartInstaller;
import org.repeato.autostart.AutostartInstallers;
import org.repeato.backend.atspi.AtSpiElementTree;
import org.repeato.backend.jnativehook.JNativeHookInputSource;
import org.repeato.control.ControlCenter;
import org.repeato.control.EchoSuppressor;
import org.repeato.control.HotkeyDispatcher;
import org.repeato.element.ElementTree;
import org.repeato.model.Macro;
import org.repeato.platform.NativeLibraryDir;
import org.repeato.platform.UncaughtExceptionLogger;
import org.repeato.platform.WaylandHint;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.ScheduleStore;
import org.repeato.schedule.Scheduler;
import org.repeato.schedule.SystemScheduleClock;
import org.repeato.settings.Settings;
import org.repeato.settings.SettingsStore;
import org.repeato.store.LoadedMacro;
import org.repeato.store.Store;
import org.repeato.ui.ErrorText;
import org.repeato.ui.MainFrame;
import org.repeato.ui.Tooltips;
import org.repeato.ui.theme.RepeatoTheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Einstiegspunkt (`docs/plan.md` §14). Packaging als ausführbares JAR folgt in S9. */
public final class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler(new UncaughtExceptionLogger()); // `docs/plan.md` §43
        configureNativeLibraryDir();

        // Einstellungen zuerst laden (S9, `docs/plan.md` §15) — Arbeitsverzeichnis und
        // Hotkey-Belegung müssen feststehen, bevor Store bzw. HotkeyDispatcher gebaut werden.
        // Startfehler erscheinen nach dem Aufbau in der Statuszeile (`docs/plan.md` §44, KI-5).
        List<String> startupNotices = new ArrayList<>();
        SettingsStore settingsStore = new SettingsStore(Store.defaultRoot());
        Settings settings = loadSettingsForStartup(settingsStore, startupNotices);

        boolean dark = settings.isDarkTheme();
        try {
            UIManager.setLookAndFeel(dark ? new FlatDarkLaf() : new FlatLightLaf());
            RepeatoTheme.apply(dark);
        } catch (Exception e) {
            log.warn("FlatLaf konnte nicht gesetzt werden, nutze Standard-L&F", e);
        }

        Tooltips.configureTiming();

        Store store = new Store(Store.defaultRoot(), macrosRoot(settings));
        try {
            store.ensureInitialized();
        } catch (IOException e) {
            log.error("Makroverzeichnis konnte nicht angelegt werden", e);
            startupNotices.add(ErrorText.describe("Makroverzeichnis konnte nicht angelegt werden: ", e));
        }

        HotkeyDispatcher hotkeys = new HotkeyDispatcher(settings.hotkeyBindings());
        EchoSuppressor echo = new EchoSuppressor(System::currentTimeMillis, 500);
        ControlCenter controlCenter = new ControlCenter(echo, hotkeys);
        JNativeHookInputSource globalHook = new JNativeHookInputSource();
        ElementTree elementTree = elementTreeForCurrentPlatform();

        ScheduleStore scheduleStore = new ScheduleStore(Store.defaultRoot());
        Optional<AutostartInstaller> autostartInstaller = AutostartInstallers.forCurrentPlatform();

        AtomicReference<MainFrame> frameRef = new AtomicReference<>();
        Scheduler scheduler = new Scheduler(scheduleStore, store, new SystemScheduleClock(),
                schedulerListener(store, frameRef), Duration.ofMinutes(2));
        try {
            scheduler.reload();
        } catch (IOException e) {
            log.error("Zeitplan konnte nicht geladen werden", e);
            startupNotices.add(ErrorText.describe("Zeitplan konnte nicht geladen werden: ", e));
        }
        startSchedulerTicking(scheduler);

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(store, globalHook, controlCenter, hotkeys, echo,
                    scheduleStore, scheduler, settingsStore, autostartInstaller, settings, elementTree);
            frameRef.set(frame);
            frame.installGlobalHook();
            frame.installTray();
            showFirstRunHintIfNeeded(frame, settingsStore, settings, startupNotices);
            showWaylandHintIfNeeded(frame, settingsStore, settings, startupNotices);
            frame.reportStartupNotices(startupNotices);
            if (!settings.startMinimizedToTray) {
                frame.openPrimaryWindow();
            }
        });
    }

    /**
     * Bedienelemente über AT-SPI nur unter Linux (`docs/plan.md` §36); die Verbindung zum Bus
     * entsteht erst beim ersten Bedarf. Unter Windows fällt {@code CLICK_ELEMENT} immer auf die
     * Koordinaten zurück.
     */
    private static ElementTree elementTreeForCurrentPlatform() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return os.contains("linux") ? new AtSpiElementTree() : ElementTree.NONE;
    }

    /** {@code null}/leer = Standard {@code ~/.repeato/macros} (`docs/plan.md` §15). */
    private static Path macrosRoot(Settings settings) {
        if (settings.macrosDirectory == null || settings.macrosDirectory.isBlank()) {
            return Store.defaultRoot().resolve("macros");
        }
        return Path.of(settings.macrosDirectory);
    }

    /**
     * Einmaliger Klartext-Hinweis (`docs/plan.md` §17) beim allerersten Start — deckt sowohl
     * Passwörter im Klartext als auch Klick-Screenshots ab, statt zwei separate Dialoge zu
     * zeigen. Läuft auf dem EDT, nachdem der Frame gebaut, aber bevor er sichtbar ist.
     */
    private static void showFirstRunHintIfNeeded(MainFrame frame, SettingsStore settingsStore, Settings settings,
                                                 List<String> startupNotices) {
        if (settings.firstRunHintShown) {
            return;
        }
        JOptionPane.showMessageDialog(frame,
                "Aufnahmen können sensible Eingaben wie Passwörter im Klartext enthalten. "
                        + "Bitte die Dateien entsprechend schützen.\n\n"
                        + "Klick-Screenshots (abschaltbar) legen Bildschirminhalt als Bilddatei ab.",
                "Hinweis zu Repeato", JOptionPane.INFORMATION_MESSAGE);
        settings.firstRunHintShown = true;
        saveSettings(settingsStore, settings, startupNotices);
    }

    /**
     * Hinweis unter Wayland (`docs/plan.md` §34): Fenster geht auf, Aufnahme und Wiedergabe
     * aber nicht. Erscheint bei jedem Start, bis der Nutzer „Nicht mehr anzeigen" wählt.
     */
    private static void showWaylandHintIfNeeded(MainFrame frame, SettingsStore settingsStore, Settings settings,
                                                List<String> startupNotices) {
        if (!WaylandHint.shouldShow(System.getProperty("os.name", ""), System.getenv(), settings.waylandHintDismissed)) {
            return;
        }
        final int dismissOption = 1;
        Object[] options = {"OK", "Nicht mehr anzeigen"};
        int choice = JOptionPane.showOptionDialog(frame,
                "Diese Sitzung läuft unter Wayland. Dort kann Repeato weder aufnehmen noch abspielen,\n"
                        + "weil Wayland globale Eingaben für andere Programme sperrt.\n\n"
                        + "Abhilfe: abmelden und am Anmeldebildschirm über das Zahnrad\n"
                        + "„Ubuntu unter Xorg“ (englisch: „Ubuntu on Xorg“) wählen.",
                "Xorg-Sitzung benötigt", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, options, options[0]);
        if (choice != dismissOption) {
            return;
        }
        settings.waylandHintDismissed = true;
        saveSettings(settingsStore, settings, startupNotices);
    }

    /**
     * Ein nicht gespeicherter Hinweis-Status ist keinen Startabbruch wert — er erscheint dann erneut.
     * Deshalb nur ein Hinweis in der Statuszeile statt eines Dialogs (`docs/plan.md` §44).
     */
    private static void saveSettings(SettingsStore settingsStore, Settings settings, List<String> startupNotices) {
        try {
            settingsStore.save(settings);
        } catch (IOException e) {
            log.warn("Einstellungen konnten nicht gespeichert werden", e);
            startupNotices.add(ErrorText.describe("Einstellungen konnten nicht gespeichert werden: ", e));
        }
    }

    /**
     * Muss vor dem ersten Zugriff auf JNativeHooks {@code GlobalScreen} laufen (`docs/plan.md`
     * §34): in einer installierten App ist der Ordner neben dem JAR nicht beschreibbar.
     */
    private static void configureNativeLibraryDir() {
        NativeLibraryDir.resolve(System.getProperty("jpackage.app-version"), Store.defaultRoot(),
                System.getProperty(NativeLibraryDir.PROPERTY)).ifPresent(dir -> {
            try {
                Files.createDirectories(dir);
                System.setProperty(NativeLibraryDir.PROPERTY, dir.toString());
            } catch (IOException e) {
                log.warn("Ordner für native Bibliothek konnte nicht angelegt werden: {}", dir, e);
            }
        });
    }

    /** Alle 20s ein Tick — genügend Auflösung fürs 10s-Vorwarnfenster, ohne unnötig oft zu prüfen. */
    private static void startSchedulerTicking(Scheduler scheduler) {
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "repeato-scheduler");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleWithFixedDelay(scheduler::tick, 20, 20, TimeUnit.SECONDS);
    }

    private static Settings loadSettingsForStartup(SettingsStore settingsStore, List<String> startupNotices) {
        try {
            return settingsStore.load();
        } catch (IOException e) {
            log.warn("Einstellungen konnten nicht geladen werden, nutze Standardwerte", e);
            startupNotices.add(ErrorText.describe("Einstellungen nicht lesbar, Standardwerte genutzt: ", e));
            return new Settings();
        }
    }

    /**
     * `frameRef` ist zum Zeitpunkt der Scheduler-Erzeugung noch leer — {@link MainFrame} wird
     * erst danach auf dem EDT gebaut, tickt aber typischerweise erst deutlich später zum
     * ersten Mal, deshalb ist der Verweis bei Gebrauch bereits gesetzt.
     */
    private static Scheduler.Listener schedulerListener(Store store, AtomicReference<MainFrame> frameRef) {
        return new Scheduler.Listener() {
            @Override
            public void onDue(ScheduleEntry entry, Path macroRelativePath) {
                MainFrame frame = frameRef.get();
                if (frame == null) {
                    return;
                }
                try {
                    LoadedMacro loaded = store.load(macroRelativePath);
                    Macro macro = loaded.macro();
                    String macroName = macro.description != null ? macro.description : entry.macroPath;
                    frame.triggerScheduledRun(macro, macroName, entry);
                } catch (IOException e) {
                    log.warn("Zeitplan-Makro konnte nicht geladen werden: {}", entry.macroPath, e);
                    frame.reportScheduleNotice("Zeitplan-Makro konnte nicht geladen werden: " + entry.macroPath);
                }
            }

            @Override
            public void onMissed(ScheduleEntry entry, ZonedDateTime scheduledFor) {
                MainFrame frame = frameRef.get();
                if (frame != null) {
                    frame.reportScheduleNotice("Verpasster Zeitplan-Lauf übersprungen: " + entry.macroPath
                            + " (geplant für " + scheduledFor + ")");
                }
            }

            @Override
            public void onOrphaned(ScheduleEntry entry) {
                MainFrame frame = frameRef.get();
                if (frame != null) {
                    frame.reportScheduleNotice("Zeitplan verweist auf fehlendes Makro: " + entry.macroPath);
                }
            }

            @Override
            public void onFailed(ScheduleEntry entry, RuntimeException cause) {
                MainFrame frame = frameRef.get();
                if (frame != null) {
                    frame.reportScheduleNotice("Zeitplan-Eintrag fehlerhaft: " + entry.macroPath
                            + " (Details im Log)");
                }
            }
        };
    }
}
