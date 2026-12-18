package org.repeato.player;

import org.repeato.coordinates.AbsolutePoint;
import org.repeato.element.Element;
import org.repeato.element.ElementLevel;
import org.repeato.element.ElementTree;
import org.repeato.element.SelectorMatcher;

import java.util.List;
import java.util.Optional;

/**
 * Sucht ein Element per Selektor und fragt bis zum Timeout erneut (`docs/plan.md` §36) —
 * Firefox füllt seinen Barrierefreiheits-Zwischenspeicher verzögert (§35, Befund 2b), und
 * ein gerade geöffneter Dialog braucht einen Moment. Wartezeiten laufen über die
 * {@link TimeSource}, damit Not-Aus die Suche unterbricht und Tests nicht real warten.
 */
final class ElementLocator {

    /** Abstand zwischen zwei Suchläufen. */
    static final int POLL_MS = 250;

    private final ElementTree tree;
    private final TimeSource time;

    ElementLocator(ElementTree tree, TimeSource time) {
        this.tree = tree;
        this.time = time;
    }

    /** Sucht mindestens einmal; bei {@code timeoutMs == 0} genau einmal. */
    Optional<Element> find(List<ElementLevel> selector, AbsolutePoint preferred, int timeoutMs)
            throws InterruptedException {
        long deadline = time.millis() + timeoutMs;
        while (true) {
            Optional<Element> found = SelectorMatcher.find(applications(), selector, preferred);
            if (found.isPresent()) {
                return found;
            }
            long remaining = deadline - time.millis();
            if (remaining <= 0) {
                return Optional.empty();
            }
            time.sleep(Math.min(POLL_MS, remaining));
        }
    }

    private List<Element> applications() {
        try {
            return tree.applications();
        } catch (RuntimeException e) {
            // Bus vorübergehend weg — wie "nicht gefunden", der nächste Versuch fragt erneut
            return List.of();
        }
    }
}
