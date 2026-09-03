package org.repeato;

import com.formdev.flatlaf.FlatLightLaf;
import org.repeato.store.Store;
import org.repeato.ui.MainFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.IOException;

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

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(store);
            frame.installTray();
            frame.setVisible(true);
        });
    }
}
