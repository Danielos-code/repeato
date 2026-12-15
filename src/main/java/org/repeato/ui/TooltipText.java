package org.repeato.ui;

import org.repeato.settings.HotkeyText;

import java.util.List;

/**
 * Aufbereitung der Hilfe-Tooltips (S15, `docs/plan.md` §30). Swing-Tooltips brechen nicht um;
 * längere Texte werden deshalb in HTML mit fester Breite verpackt. Getrennt von den Komponenten,
 * damit die Formatierung ohne Bildschirm testbar ist.
 */
final class TooltipText {

    /** Bis zu dieser Länge passt ein einzeiliger Text ohne Umbruch in einen Tooltip. */
    static final int MAX_PLAIN_LENGTH = 60;
    static final int WIDTH_PX = 300;

    private TooltipText() {
    }

    /** {@code null} bei leerem Text — {@code setToolTipText(null)} entfernt den Tooltip. */
    static String wrap(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        if (text.length() <= MAX_PLAIN_LENGTH && text.indexOf('\n') < 0) {
            return text;
        }
        String escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
        return "<html><body style='width:" + WIDTH_PX + "px'>" + escaped + "</body></html>";
    }

    /** Hängt das Tastenkürzel als zweite Zeile an; ohne belegtes Kürzel bleibt der Text, wie er ist. */
    static String withHotkey(String text, List<String> keys) {
        String display = HotkeyText.display(keys);
        return display.isEmpty() ? text : text + "\nTastenkürzel: " + display;
    }
}
