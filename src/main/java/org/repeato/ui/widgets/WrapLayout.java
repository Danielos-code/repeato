package org.repeato.ui.widgets;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

/**
 * {@link FlowLayout}, dessen bevorzugte Höhe sich nach der verfügbaren Breite richtet — nötig,
 * damit umgebrochene Zeilen in einem {@code BorderLayout.NORTH}/{@code SOUTH} auch Platz
 * bekommen, statt bei schmalem Fenster rechts abgeschnitten zu werden. Das reine
 * {@link FlowLayout} meldet immer eine einzige Zeile als bevorzugte Größe.
 */
public class WrapLayout extends FlowLayout {

    public WrapLayout(int align, int hgap, int vgap) {
        super(align, hgap, vgap);
    }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        return layoutSize(target, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container target) {
        return layoutSize(target, false);
    }

    private Dimension layoutSize(Container target, boolean preferred) {
        synchronized (target.getTreeLock()) {
            Insets insets = target.getInsets();
            int maxRowWidth = availableWidth(target) - (insets.left + insets.right + getHgap() * 2);

            Dimension size = new Dimension(0, 0);
            int rowWidth = 0;
            int rowHeight = 0;
            for (Component c : target.getComponents()) {
                if (!c.isVisible()) {
                    continue;
                }
                Dimension d = preferred ? c.getPreferredSize() : c.getMinimumSize();
                if (rowWidth > 0 && rowWidth + getHgap() + d.width > maxRowWidth) {
                    addRow(size, rowWidth, rowHeight);
                    rowWidth = 0;
                    rowHeight = 0;
                }
                rowWidth += (rowWidth > 0 ? getHgap() : 0) + d.width;
                rowHeight = Math.max(rowHeight, d.height);
            }
            addRow(size, rowWidth, rowHeight);

            size.width += insets.left + insets.right + getHgap() * 2;
            size.height += insets.top + insets.bottom + getVgap() * 2;
            return size;
        }
    }

    /**
     * Breite, die der Container bekommen wird: die Innenbreite des Elterncontainers. Die eigene
     * Breite wäre beim Verkleinern noch die alte, das Layout bräche dann erst einen Schritt zu
     * spät um.
     */
    private static int availableWidth(Container target) {
        Container parent = target.getParent();
        if (parent == null || parent.getWidth() == 0) {
            return target.getWidth() > 0 ? target.getWidth() : Integer.MAX_VALUE;
        }
        Insets insets = parent.getInsets();
        return parent.getWidth() - insets.left - insets.right;
    }

    private void addRow(Dimension size, int rowWidth, int rowHeight) {
        size.width = Math.max(size.width, rowWidth);
        if (size.height > 0) {
            size.height += getVgap();
        }
        size.height += rowHeight;
    }
}
