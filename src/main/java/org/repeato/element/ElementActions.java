package org.repeato.element;

import java.util.List;
import java.util.Locale;

/** Wählt die AT-SPI-Aktion, die einem Linksklick entspricht (`docs/plan.md` §36). */
public final class ElementActions {

    /**
     * Klickartige Aktionsnamen in absteigender Bevorzugung: GTK meldet {@code click},
     * Firefox {@code press} (Buttons) bzw. {@code jump} (Links), Qt u. a. {@code activate}.
     */
    private static final List<String> PREFERRED = List.of("click", "press", "activate", "jump");

    private ElementActions() {
    }

    /** Anders als bei {@link #clickActionIndex} zählt hier keine beliebige erste Aktion. */
    public static boolean hasClickAction(List<String> actionNames) {
        return actionNames != null && actionNames.stream()
                .anyMatch(name -> name != null && PREFERRED.contains(name.toLowerCase(Locale.ROOT)));
    }

    /**
     * @return Index der bevorzugten klickartigen Aktion; ohne solche die erste Aktion;
     *         {@code -1}, wenn das Element keine Aktion hat
     */
    public static int clickActionIndex(List<String> actionNames) {
        if (actionNames == null || actionNames.isEmpty()) {
            return -1;
        }
        for (String preferred : PREFERRED) {
            for (int i = 0; i < actionNames.size(); i++) {
                String name = actionNames.get(i);
                if (name != null && name.toLowerCase(Locale.ROOT).equals(preferred)) {
                    return i;
                }
            }
        }
        return 0;
    }
}
