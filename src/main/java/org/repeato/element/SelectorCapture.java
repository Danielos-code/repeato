package org.repeato.element;

import org.repeato.coordinates.AbsolutePoint;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * Ermittelt für einen aufgenommenen Klick den Selektor des getroffenen Elements
 * (`docs/plan.md` §36, S22) und prüft ihn: Er muss bei der Suche dasselbe Element liefern, und
 * das Fenster muss danach noch aktiv sein — sonst galt der Klick vermutlich einem anderen
 * Fenster, das das bis dahin aktive überdeckt.
 */
public final class SelectorCapture {

    private SelectorCapture() {
    }

    /** @param aborted {@code true}, sobald das Zeitbudget des Klicks aufgebraucht ist */
    public static Optional<List<ElementLevel>> at(ElementTree tree, int x, int y, BooleanSupplier aborted) {
        List<Element> applications = tree.applications();
        Optional<List<Element>> found = ElementAtPoint.find(applications, x, y, aborted);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        List<Element> path = found.get();
        Element window = path.get(1);
        Element target = path.get(path.size() - 1);
        return SelectorBuilder.build(path)
                .filter(selector -> !aborted.getAsBoolean())
                .filter(selector -> SelectorMatcher.find(applications, selector, new AbsolutePoint(x, y))
                        .filter(target::equals).isPresent())
                .filter(selector -> window.isActive());
    }
}
