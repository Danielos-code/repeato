package org.repeato.store;

import java.nio.file.Path;
import java.util.List;

/**
 * Ein Knoten im Makrobaum, wie ihn {@link Store#listTree()} liefert. Spiegelt genau die
 * Ordnerstruktur unter dem Makroverzeichnis (`docs/plan.md` §12) — kein Index, keine
 * zusätzliche Sortierlogik jenseits von Name.
 */
public sealed interface TreeEntry {

    String name();

    Path relativePath();

    record Category(String name, Path relativePath, List<TreeEntry> children) implements TreeEntry {
    }

    record MacroEntry(String name, Path relativePath) implements TreeEntry {
    }
}
