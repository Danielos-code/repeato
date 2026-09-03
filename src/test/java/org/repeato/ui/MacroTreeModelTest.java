package org.repeato.ui;

import org.junit.jupiter.api.Test;
import org.repeato.store.TreeEntry;

import javax.swing.tree.TreePath;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MacroTreeModelTest {

    private final TreeEntry.MacroEntry login =
            new TreeEntry.MacroEntry("login-flow", Path.of("Tests", "login-flow.macro.json"));
    private final TreeEntry.MacroEntry rechnung =
            new TreeEntry.MacroEntry("rechnung-anlegen", Path.of("Buchhaltung", "rechnung-anlegen.macro.json"));
    private final TreeEntry.Category buchhaltung =
            new TreeEntry.Category("Buchhaltung", Path.of("Buchhaltung"), List.of(rechnung));
    private final TreeEntry.Category tests =
            new TreeEntry.Category("Tests", Path.of("Tests"), List.of(login));

    private final MacroTreeModel model = new MacroTreeModel(List.of(buchhaltung, tests));

    @Test
    void wurzelHatDieObersteEbeneAlsKinder() {
        Object root = model.getRoot();
        assertEquals(2, model.getChildCount(root));
        assertEquals(buchhaltung, model.getChild(root, 0));
        assertEquals(tests, model.getChild(root, 1));
    }

    @Test
    void kategorieHatIhreMakrosAlsKinder() {
        assertEquals(1, model.getChildCount(buchhaltung));
        assertEquals(rechnung, model.getChild(buchhaltung, 0));
        assertEquals(0, model.getIndexOfChild(model.getRoot(), buchhaltung));
        assertEquals(1, model.getIndexOfChild(model.getRoot(), tests));
    }

    @Test
    void makroEintragIstBlattKategorieNicht() {
        assertTrue(model.isLeaf(rechnung));
        assertFalse(model.isLeaf(buchhaltung));
    }

    @Test
    void leereKategorieHatKeineKinderIstAberKeinBlatt() {
        TreeEntry.Category leer = new TreeEntry.Category("Leer", Path.of("Leer"), List.of());
        MacroTreeModel m = new MacroTreeModel(List.of(leer));
        assertEquals(0, m.getChildCount(leer));
        assertFalse(m.isLeaf(leer));
    }

    @Test
    void setRootsErsetztDenBaum() {
        model.setRoots(List.of(tests));
        assertEquals(1, model.getChildCount(model.getRoot()));
        assertEquals(tests, model.getChild(model.getRoot(), 0));
    }

    @Test
    void findPathFindetVerschachteltesMakro() {
        TreePath path = model.findPath(login.relativePath());

        assertEquals(3, path.getPathCount());
        assertEquals(model.getRoot(), path.getPathComponent(0));
        assertEquals(tests, path.getPathComponent(1));
        assertEquals(login, path.getPathComponent(2));
    }

    @Test
    void findPathLiefertNullWennNichtGefunden() {
        assertNull(model.findPath(Path.of("unbekannt.macro.json")));
    }
}
