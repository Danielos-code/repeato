package org.repeato.element;

/** Rechteck eines Elements, wie AT-SPI es meldet ({@code Component.GetExtents}). */
public record Bounds(int x, int y, int width, int height) {

    /** Firefox meldet beim ersten Abfragen {@code -1,-1} (`docs/plan.md` §35, Befund 2b). */
    public boolean isValid() {
        return width > 0 && height > 0 && x >= 0 && y >= 0;
    }

    /**
     * Anders als {@link #isValid()} zählt auch eine negative Lage: Gescrollte Bereiche beginnen
     * oberhalb des Bildschirms.
     */
    public boolean isKnown() {
        return width > 0 && height > 0 && !(x == -1 && y == -1);
    }

    public boolean contains(int px, int py) {
        return px >= x && px < x + width && py >= y && py < y + height;
    }

    public double centerX() {
        return x + width / 2.0;
    }

    public double centerY() {
        return y + height / 2.0;
    }
}
