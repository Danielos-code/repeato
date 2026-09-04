package org.repeato;

import com.formdev.flatlaf.FlatLightLaf;
import org.repeato.backend.jnativehook.JNativeHookInputSource;
import org.repeato.control.ControlAction;
import org.repeato.control.ControlCenter;
import org.repeato.control.EchoSuppressor;
import org.repeato.control.HotkeyDispatcher;
import org.repeato.store.Store;
import org.repeato.ui.MainFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.IOException;
import java.util.Map;
import java.util.Set;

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

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(store, globalHook, controlCenter, hotkeys, echo);
            frame.installGlobalHook();
            frame.installTray();
            frame.setVisible(true);
        });
    }
}
