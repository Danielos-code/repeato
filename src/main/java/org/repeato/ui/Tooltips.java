package org.repeato.ui;

import javax.swing.JComponent;
import javax.swing.ToolTipManager;
import java.awt.Component;

/**
 * Bringt Hilfe-Tooltips an (S15, `docs/plan.md` §30). Reine Übersetzung nach Swing — die
 * Textaufbereitung steckt im testbaren {@link TooltipText}.
 */
public final class Tooltips {

    /** Etwas schneller als Swings 750 ms, damit kurzes Verweilen reicht. */
    static final int INITIAL_DELAY_MS = 600;
    /** Swings 4 s reichen für zwei Sätze nicht. */
    static final int DISMISS_DELAY_MS = 20_000;

    private Tooltips() {
    }

    /** Globales Timing; einmal beim Start aufrufen. */
    public static void configureTiming() {
        ToolTipManager manager = ToolTipManager.sharedInstance();
        manager.setInitialDelay(INITIAL_DELAY_MS);
        manager.setDismissDelay(DISMISS_DELAY_MS);
    }

    /**
     * Setzt den Tooltip an jede Komponente <em>und alle ihre Kinder</em>. Nötig, weil Swing
     * den Tooltip der Komponente unter dem Mauszeiger zeigt: Bei einem {@code JSpinner} ist das
     * das innere Textfeld bzw. ein Pfeilknopf, bei einem {@code SegmentedControl} ein einzelnes
     * Segment, bei einer Einstellungszeile Beschriftung oder Bedienelement.
     */
    static void attach(String text, Component... components) {
        String wrapped = TooltipText.wrap(text);
        for (Component component : components) {
            apply(wrapped, component);
        }
    }

    /** Wie {@link #attach}, gibt die Komponente zurück — für den Einsatz direkt im Layout-Aufbau. */
    static <T extends JComponent> T with(String text, T component) {
        attach(text, component);
        return component;
    }

    private static void apply(String wrapped, Component component) {
        if (component instanceof JComponent jComponent) {
            jComponent.setToolTipText(wrapped);
            for (Component child : jComponent.getComponents()) {
                apply(wrapped, child);
            }
        }
    }
}
