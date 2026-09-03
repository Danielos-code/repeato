package org.repeato.ui;

import org.repeato.store.TreeEntry;

import javax.swing.event.EventListenerList;
import javax.swing.event.TreeModelEvent;
import javax.swing.event.TreeModelListener;
import javax.swing.tree.TreeModel;
import javax.swing.tree.TreePath;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Adaptiert {@link org.repeato.store.Store#listTree()} auf {@link TreeModel} für den
 * Ordnerbaum links (`docs/plan.md` §14). Reine Datenumformung, keine eigene Logik.
 */
public class MacroTreeModel implements TreeModel {

    private static final Object ROOT = new Object();

    private final EventListenerList listeners = new EventListenerList();
    private List<TreeEntry> roots;

    public MacroTreeModel(List<TreeEntry> roots) {
        this.roots = roots;
    }

    public void setRoots(List<TreeEntry> roots) {
        this.roots = roots;
        TreeModelEvent event = new TreeModelEvent(this, new TreePath(ROOT));
        for (TreeModelListener l : listeners.getListeners(TreeModelListener.class)) {
            l.treeStructureChanged(event);
        }
    }

    @Override
    public Object getRoot() {
        return ROOT;
    }

    /** Liefert den {@link TreePath} zum Eintrag mit diesem relativen Pfad, oder {@code null}. */
    public TreePath findPath(Path relativePath) {
        List<Object> path = new ArrayList<>();
        path.add(ROOT);
        if (findPath(roots, relativePath, path)) {
            return new TreePath(path.toArray());
        }
        return null;
    }

    private boolean findPath(List<TreeEntry> entries, Path relativePath, List<Object> path) {
        for (TreeEntry entry : entries) {
            path.add(entry);
            if (entry.relativePath().equals(relativePath)) {
                return true;
            }
            if (entry instanceof TreeEntry.Category category && findPath(category.children(), relativePath, path)) {
                return true;
            }
            path.remove(path.size() - 1);
        }
        return false;
    }

    @Override
    public Object getChild(Object parent, int index) {
        return childrenOf(parent).get(index);
    }

    @Override
    public int getChildCount(Object parent) {
        return childrenOf(parent).size();
    }

    @Override
    public boolean isLeaf(Object node) {
        return node instanceof TreeEntry.MacroEntry;
    }

    @Override
    public void valueForPathChanged(TreePath path, Object newValue) {
        // Baum ist nicht per Inline-Editing veränderbar
    }

    @Override
    public int getIndexOfChild(Object parent, Object child) {
        return childrenOf(parent).indexOf(child);
    }

    @Override
    public void addTreeModelListener(TreeModelListener l) {
        listeners.add(TreeModelListener.class, l);
    }

    @Override
    public void removeTreeModelListener(TreeModelListener l) {
        listeners.remove(TreeModelListener.class, l);
    }

    private List<TreeEntry> childrenOf(Object parent) {
        if (parent == ROOT) {
            return roots;
        }
        if (parent instanceof TreeEntry.Category category) {
            return category.children();
        }
        return List.of();
    }
}
