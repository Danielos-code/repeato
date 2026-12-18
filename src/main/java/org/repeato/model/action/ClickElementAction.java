package org.repeato.model.action;

import org.repeato.element.ElementLevel;

import java.util.List;

/**
 * Klick auf ein per Selektor beschriebenes Bedienelement (`docs/plan.md` §36). Die geerbten
 * Felder von {@link ClickAction} ({@code x}, {@code y}, {@code screen}, {@code button},
 * {@code count}) sind der Rückfall, wenn das Element nicht gefunden oder nicht per AT-SPI
 * auslösbar ist.
 */
public class ClickElementAction extends ClickAction {

    public static final int DEFAULT_TIMEOUT_MS = 3000;

    /** Selektor: Anwendung zuerst, dann benannte Vorfahren, zuletzt das Ziel. */
    public List<ElementLevel> element;

    /** Wie lange gesucht und erneut gefragt wird, in ms; {@code null} = {@value #DEFAULT_TIMEOUT_MS}. */
    public Integer timeout;

    /** Normaler {@code CLICK} mit allen gemeinsamen Feldern, ohne Selektor (Schritt-Editor, §36). */
    public ClickAction toPlainClick() {
        ClickAction plain = new ClickAction();
        plain.delay = delay;
        plain.coordinateMode = coordinateMode;
        plain.thumb = thumb;
        plain.capturedThumbnail = capturedThumbnail;
        plain.x = x;
        plain.y = y;
        plain.screen = screen;
        plain.button = button;
        plain.count = count;
        return plain;
    }

    public int effectiveTimeout() {
        return timeout == null ? DEFAULT_TIMEOUT_MS : Math.max(0, timeout);
    }

    /**
     * Kurzbeschreibung des Ziels für Schrittliste und Warnungen, z. B.
     * {@code push button „Klick mich“ (Firefox)} — letzte Ebene, dazu die Anwendung.
     */
    public String targetLabel() {
        if (element == null || element.isEmpty()) {
            return "";
        }
        ElementLevel target = element.get(element.size() - 1);
        StringBuilder label = new StringBuilder(String.valueOf(target.role()));
        if (target.name() != null && !target.name().isEmpty()) {
            label.append(" „").append(target.name()).append('“');
        }
        if (element.size() > 1 && element.get(0).name() != null && !element.get(0).name().isEmpty()) {
            label.append(" (").append(element.get(0).name()).append(')');
        }
        return label.toString();
    }
}
