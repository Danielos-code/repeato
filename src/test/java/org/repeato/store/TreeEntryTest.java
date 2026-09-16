package org.repeato.store;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeEntryTest {

    private TreeEntry.MacroEntry macro(String name) {
        return new TreeEntry.MacroEntry(name, Path.of(name));
    }

    @Test
    void flattenMacrosLiefertLeereListeFuerLeerenBaum() {
        assertTrue(TreeEntry.flattenMacros(List.of()).isEmpty());
    }

    @Test
    void flattenMacrosSammeltMakrosAufOberstenEbene() {
        List<TreeEntry> roots = List.of(macro("a.macro.json"), macro("b.macro.json"));

        List<TreeEntry.MacroEntry> result = TreeEntry.flattenMacros(roots);

        assertEquals(List.of(macro("a.macro.json"), macro("b.macro.json")), result);
    }

    @Test
    void flattenMacrosLoestVerschachtelteKategorienRekursivAuf() {
        TreeEntry.Category innere = new TreeEntry.Category("Innen", Path.of("Kategorie/Innen"),
                List.of(macro("Kategorie/Innen/c.macro.json")));
        TreeEntry.Category aeussere = new TreeEntry.Category("Kategorie", Path.of("Kategorie"),
                List.of(macro("Kategorie/a.macro.json"), innere));
        List<TreeEntry> roots = List.of(macro("root.macro.json"), aeussere);

        List<TreeEntry.MacroEntry> result = TreeEntry.flattenMacros(roots);

        assertEquals(
                List.of(macro("root.macro.json"), macro("Kategorie/a.macro.json"), macro("Kategorie/Innen/c.macro.json")),
                result);
    }
}
