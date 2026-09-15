package org.repeato.ui.widgets;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.Consumer;

/**
 * Immer derselbe Vorspann, wenn eine Komponente ihren Hintergrund selbst zeichnet: eine eigene
 * Kopie der {@link Graphics}, Kantenglättung an, und am Ende zuverlässig freigeben. Ohne die
 * Kopie würden die Rendering-Hints in den nachfolgenden Zeichenvorgängen anderer Komponenten
 * weiterwirken; ohne {@code dispose} sammeln sich native Ressourcen an.
 *
 * <p>Öffentlich, weil auch dialog-lokale, selbst zeichnende Komponenten außerhalb dieses
 * Pakets denselben Vorspann brauchen (z. B. {@code SettingsDialog}s Kategorie-Navigation und
 * Koordinatenmodus-Karten, S-UI5) — ohne das hier würde jede Stelle die try/finally-Kopie neu
 * erfinden.
 */
public final class Paints {

    private Paints() {
    }

    public static void antialiased(Graphics g, Consumer<Graphics2D> painter) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            painter.accept(g2);
        } finally {
            g2.dispose();
        }
    }
}
