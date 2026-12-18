package org.repeato.ui;

import org.repeato.element.ElementLevel;

import java.util.List;

/** Lesbare Darstellung eines Element-Selektors für den Schritt-Editor (`docs/plan.md` §36). */
final class SelectorText {

    private SelectorText() {
    }

    /** Eine Zeile pro Ebene, jede tiefere Ebene zwei Leerzeichen weiter eingerückt. */
    static String format(List<ElementLevel> selector) {
        if (selector == null || selector.isEmpty()) {
            return "(kein Selektor)";
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < selector.size(); i++) {
            ElementLevel level = selector.get(i);
            if (i > 0) {
                text.append('\n');
            }
            text.append("  ".repeat(i)).append(level.role());
            if (level.name() != null && !level.name().isEmpty()) {
                text.append(" „").append(level.name()).append('“');
            }
            if (level.id() != null) {
                text.append(" #").append(level.id());
            }
        }
        return text.toString();
    }
}
