package org.repeato.element;

import org.repeato.coordinates.AbsolutePoint;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Sucht ein Element per Selektor im Baum (`docs/plan.md` §36).
 *
 * <ul>
 *   <li>Die erste Ebene wird unter den Anwendungen gesucht, jede weitere irgendwo
 *       <em>unterhalb</em> eines Treffers der vorigen — Zwischenknoten stehen nicht im
 *       Selektor (§35, Befund 3).</li>
 *   <li>Rolle, Name und (falls angegeben) {@code id} müssen exakt passen.</li>
 *   <li>Unterhalb der Anwendung zählen nur dargestellte Elemente; ausgeblendete Teilbäume
 *       (z. B. Hintergrund-Tabs) werden gar nicht erst betreten.</li>
 *   <li>Bei mehreren Treffern entscheidet der Abstand zum Bezugspunkt — aber nur, wenn alle
 *       Treffer ein gültiges Rechteck haben; sonst gilt die Baumreihenfolge.</li>
 *   <li>Ein Teilbaum, der beim Abfragen scheitert, wird übersprungen.</li>
 * </ul>
 */
public final class SelectorMatcher {

    /** Obergrenze besuchter Knoten pro Suche, damit ein riesiger Baum die Wiedergabe nicht lahmlegt. */
    public static final int MAX_NODES = 5000;

    private SelectorMatcher() {
    }

    /**
     * @param preferred Bezugspunkt für die Auswahl unter mehreren Treffern, typischerweise die
     *                  gespeicherten Rückfall-Koordinaten; {@code null}, wenn keiner bekannt
     */
    public static Optional<Element> find(List<Element> applications, List<ElementLevel> selector,
                                         AbsolutePoint preferred) {
        if (selector == null || selector.isEmpty() || applications == null) {
            return Optional.empty();
        }
        List<Element> current = new ArrayList<>();
        for (Element app : applications) {
            if (matches(app, selector.get(0))) {
                current.add(app);
            }
        }
        int budget = MAX_NODES;
        for (int i = 1; i < selector.size() && !current.isEmpty(); i++) {
            Set<Element> next = new LinkedHashSet<>();
            for (Element ancestor : current) {
                budget = collectMatchingDescendants(ancestor, selector.get(i), next, budget);
            }
            current = new ArrayList<>(next);
        }
        return choose(current, preferred);
    }

    /**
     * Iterative Tiefensuche in Baumreihenfolge — rekursiv liefe ein tiefer Baum auf einen
     * Stapelüberlauf.
     *
     * @param budget so viele Knoten dürfen noch besucht werden
     * @return das verbleibende Budget
     */
    private static int collectMatchingDescendants(Element root, ElementLevel level, Set<Element> out, int budget) {
        Deque<Element> stack = new ArrayDeque<>();
        pushChildren(stack, root);
        while (!stack.isEmpty()) {
            if (budget <= 0) {
                return 0;
            }
            budget--;
            Element node = stack.pop();
            if (!showing(node)) {
                continue;
            }
            if (matches(node, level)) {
                out.add(node);
            }
            pushChildren(stack, node);
        }
        return budget;
    }

    private static void pushChildren(Deque<Element> stack, Element parent) {
        List<Element> children;
        try {
            children = parent.children();
        } catch (RuntimeException e) {
            return;
        }
        if (children == null) {
            return;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            stack.push(children.get(i));
        }
    }

    private static boolean showing(Element node) {
        try {
            return node.isShowing();
        } catch (RuntimeException e) {
            return false;
        }
    }

    static boolean matches(Element node, ElementLevel level) {
        try {
            if (!Objects.equals(level.role(), node.role())) {
                return false;
            }
            if (!nullToEmpty(level.name()).equals(nullToEmpty(node.name()))) {
                return false;
            }
            if (level.id() != null) {
                Map<String, String> attributes = node.attributes();
                return attributes != null && level.id().equals(attributes.get("id"));
            }
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static Optional<Element> choose(List<Element> candidates, AbsolutePoint preferred) {
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        if (candidates.size() == 1 || preferred == null) {
            return Optional.of(candidates.get(0));
        }
        Element best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Element candidate : candidates) {
            Bounds b = bounds(candidate);
            if (b == null || !b.isValid()) {
                return Optional.of(candidates.get(0));
            }
            double dx = b.centerX() - preferred.x();
            double dy = b.centerY() - preferred.y();
            double distance = dx * dx + dy * dy;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return Optional.of(best);
    }

    private static Bounds bounds(Element node) {
        try {
            return node.bounds();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
