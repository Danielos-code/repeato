package org.repeato;

import com.formdev.flatlaf.FlatLightLaf;
import org.repeato.autostart.AutostartInstaller;
import org.repeato.autostart.AutostartInstallers;
import org.repeato.backend.jnativehook.JNativeHookInputSource;
import org.repeato.control.ControlAction;
import org.repeato.control.ControlCenter;
import org.repeato.control.EchoSuppressor;
import org.repeato.control.HotkeyDispatcher;
import org.repeato.model.Macro;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.ScheduleStore;
import org.repeato.schedule.Scheduler;
import org.repeato.schedule.SystemScheduleClock;
import org.repeato.settings.Settings;
import org.repeato.settings.SettingsStore;
import org.repeato.store.LoadedMacro;
import org.repeato.store.Store;
import org.repeato.ui.MainFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception e) {
            log.warn("FlatLaf konnte nicht gesetzt werden, nutze Standard-L&F", e);
        }

        Store store = new Store(Store.defaultRoot());
        try {
            store.ensureInitialized();
        } catch (IOException e) {
            log.error("Makroverzeichnis konnte nicht angelegt werden", e);
        }

        // Standardbelegung der drei globalen Hotkeys (`docs/plan.md` §10) — Konfigurierbarkeit
        // über `settings.json` ist S9, hier vorerst fest verdrahtet.
        HotkeyDispatcher hotkeys = new HotkeyDispatcher(Map.of(
                ControlAction.TOGGLE_RECORDING, Set.of("CTRL", "ALT", "R"),
                ControlAction.START_PLAYBACK, Set.of("CTRL", "ALT", "P"),
                ControlAction.STOP, Set.of("PAUSE")));
        EchoSuppressor echo = new EchoSuppressor(System::currentTimeMillis, 500);
        ControlCenter controlCenter = new ControlCenter(echo, hotkeys);
        JNativeHookInputSource globalHook = new JNativeHookInputSource();

        ScheduleStore scheduleStore = new ScheduleStore(Store.defaultRoot());
        SettingsStore settingsStore = new SettingsStore(Store.defaultRoot());
        Optional<AutostartInstaller> autostartInstaller = AutostartInstallers.forCurrentPlatform();

        AtomicReference<MainFrame> frameRef = new AtomicReference<>();
        Scheduler scheduler = new Scheduler(scheduleStore, store, new SystemScheduleClock(),
                schedulerListener(store, frameRef), Duration.ofMinutes(2));
        try {
            scheduler.reload();
        } catch (IOException e) {
            log.error("Zeitplan konnte nicht geladen werden", e);
        }
        startSchedulerTicking(scheduler);

        Settings settings = loadSettingsForStartup(settingsStore);

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(store, globalHook, controlCenter, hotkeys, echo,
                    scheduleStore, scheduler, settingsStore, autostartInstaller, settings);
            frameRef.set(frame);
            frame.installGlobalHook();
            frame.installTray();
            if (!settings.startMinimizedToTray) {
                frame.setVisible(true);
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

    private static Settings loadSettingsForStartup(SettingsStore settingsStore) {
        try {
            return settingsStore.load();
        } catch (IOException e) {
            log.warn("Einstellungen konnten nicht geladen werden, nutze Standardwerte", e);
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
                    String description = macro.description != null ? macro.description : entry.macroPath;
                    frame.triggerScheduledRun(macro, description);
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
        };
    }
}
