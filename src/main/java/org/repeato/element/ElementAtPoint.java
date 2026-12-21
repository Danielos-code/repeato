package org.repeato.element;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Findet das anklickbare Element unter einem Bildschirmpunkt (`docs/plan.md` §36, S22), indem
 * es den Baum des aktiven Fensters selbst durchgeht — {@code GetAccessibleAtPoint} ist nicht
 * verlässlich (§35, Befund 5). Im Zweifel kein Ergebnis: Der Schritt bleibt dann ein
 * gewöhnlicher Klick.
 */
public final class ElementAtPoint {

    /** Ein Auslösen per Aktion setzt hier nicht gesichert den Tastaturfokus — bleibt ein Mausklick. */
    private static final Set<String> TEXT_INPUT_ROLES =
            Set.of("entry", "password text", "text", "spin button", "autocomplete", "editbar", "terminal");

    /** Tragen auf Webseiten mit globalem Klick-Handler eine Aktion, sind aber nie das gemeinte Ziel. */
    private static final Set<String> DOCUMENT_ROLES = Set.of("document web", "document frame", "internal frame");

    private ElementAtPoint() {
    }

    /**
     * @param aborted wird vor jedem Knoten gefragt; {@code true} beendet die Suche ohne Ergebnis
     * @return Pfad Anwendung → Fenster → … → Ziel
     */
    public static Optional<List<Element>> find(List<Element> applications, int x, int y, BooleanSupplier aborted) {
        Node window = activeWindowAt(applications, x, y, aborted);
        return window == null ? Optional.empty() : topmostTarget(window, x, y, aborted);
    }

    /** {@code null}, wenn kein aktives Fenster am Punkt liegt oder mehrere in Frage kommen. */
    private static Node activeWindowAt(List<Element> applications, int x, int y, BooleanSupplier aborted) {
        Node found = null;
        for (Element application : applications) {
            for (Element window : childrenOf(application)) {
                if (aborted.getAsBoolean()) {
                    return null;
                }
                if (!isActive(window) || !hasScreenPosition(boundsOf(window), x, y)) {
                    continue;
                }
                if (found != null) {
                    return null;
                }
                found = new Node(window, new Node(application, null));
            }
        }
        return found;
    }

    /** GTK4 kennt nur fensterrelative Koordinaten und meldet jedes Fenster bei {@code 0,0} (§35, Befund 5). */
    private static boolean hasScreenPosition(Bounds bounds, int x, int y) {
        return bounds != null && bounds.contains(x, y) && !(bounds.x() == 0 && bounds.y() == 0);
    }

    /**
     * Der letzte Treffer in Baumreihenfolge gewinnt: Nachfahren kommen nach ihren Vorfahren,
     * und später Gezeichnetes (Dialoge) liegt oben.
     */
    private static Optional<List<Element>> topmostTarget(Node window, int x, int y, BooleanSupplier aborted) {
        Node target = null;
        int budget = SelectorMatcher.MAX_NODES;
        Deque<Node> stack = new ArrayDeque<>();
        pushChildren(stack, window);
        while (!stack.isEmpty()) {
            if (budget-- <= 0 || aborted.getAsBoolean()) {
                return Optional.empty();
            }
            Node node = stack.pop();
            try {
                Bounds bounds = node.element.bounds();
                boolean known = bounds != null && bounds.isKnown();
                if (known && !bounds.contains(x, y) || !node.element.isShowing()) {
                    continue;
                }
                if (known) {
                    String role = node.element.role();
                    if (TEXT_INPUT_ROLES.contains(role)) {
                        target = null; // auch nicht das Element darunter
                    } else if (!DOCUMENT_ROLES.contains(role)
                            && ElementActions.hasClickAction(node.element.actions())) {
                        target = node;
                    }
                }
            } catch (RuntimeException e) {
                continue; // Element inzwischen verschwunden
            }
            pushChildren(stack, node);
        }
        return target == null ? Optional.empty() : Optional.of(target.path());
    }

    private static void pushChildren(Deque<Node> stack, Node parent) {
        List<Element> children = childrenOf(parent.element);
        for (int i = children.size() - 1; i >= 0; i--) {
            stack.push(new Node(children.get(i), parent));
        }
    }

    private static List<Element> childrenOf(Element element) {
        try {
            return element.children();
        } catch (RuntimeException e) {
            return List.of(); // Element inzwischen verschwunden
        }
    }

    private static boolean isActive(Element window) {
        try {
            return window.isActive();
        } catch (RuntimeException e) {
            return false; // Fenster inzwischen verschwunden
        }
    }

    private static Bounds boundsOf(Element window) {
        try {
            return window.bounds();
        } catch (RuntimeException e) {
            return null; // Fenster inzwischen verschwunden
        }
    }

    private record Node(Element element, Node parent) {
        List<Element> path() {
            Deque<Element> path = new ArrayDeque<>();
            for (Node node = this; node != null; node = node.parent) {
                path.addFirst(node.element);
            }
            return List.copyOf(path);
        }
    }
}
