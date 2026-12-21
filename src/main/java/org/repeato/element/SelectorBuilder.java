package org.repeato.element;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Baut aus dem Pfad zu einem Element den Selektor (`docs/plan.md` §36, S22): Anwendung,
 * benannte Vorfahren ab der Webseite (sonst unterhalb des Fensters), Ziel. Der Fenstertitel
 * fehlt bewusst, er ändert sich ständig.
 */
public final class SelectorBuilder {

    private static final String WEB_DOCUMENT = "document web";
    /** Stelle unterhalb von Anwendung und Fenster. */
    private static final int BELOW_WINDOW = 2;

    private SelectorBuilder() {
    }

    /**
     * @param path Ergebnis von {@link ElementAtPoint#find}: Anwendung, Fenster, …, Ziel
     * @return leer, wenn Anwendung oder Ziel kein Merkmal zum Wiederfinden haben
     */
    public static Optional<List<ElementLevel>> build(List<Element> path) {
        Element application = path.get(0);
        Element target = path.get(path.size() - 1);
        String targetId = idOf(target);
        if (application.name().isEmpty() || target.name().isEmpty() && targetId == null) {
            return Optional.empty();
        }
        List<ElementLevel> selector = new ArrayList<>();
        selector.add(new ElementLevel(application.role(), application.name(), null));
        for (Element ancestor : path.subList(firstAncestor(path), path.size() - 1)) {
            if (!ancestor.name().isEmpty()) {
                selector.add(new ElementLevel(ancestor.role(), ancestor.name(), null));
            }
        }
        selector.add(new ElementLevel(target.role(), target.name().isEmpty() ? null : target.name(), targetId));
        return Optional.of(selector);
    }

    private static int firstAncestor(List<Element> path) {
        for (int i = BELOW_WINDOW; i < path.size() - 1; i++) {
            if (WEB_DOCUMENT.equals(path.get(i).role())) {
                return i;
            }
        }
        return BELOW_WINDOW;
    }

    private static String idOf(Element element) {
        Map<String, String> attributes = element.attributes();
        String id = attributes == null ? null : attributes.get("id");
        return id == null || id.isBlank() ? null : id;
    }
}
