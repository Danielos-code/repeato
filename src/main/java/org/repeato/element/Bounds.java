package org.repeato.element;

/** Rechteck eines Elements, wie AT-SPI es meldet ({@code Component.GetExtents}). */
public record Bounds(int x, int y, int width, int height) {

    /** Firefox meldet beim ersten Abfragen {@code -1,-1} (`docs/plan.md` §35, Befund 2b). */
    public boolean isValid() {
        return width > 0 && height > 0 && x >= 0 && y >= 0;
    }

    public double centerX() {
        return x + width / 2.0;
    }

    public double centerY() {
        return y + height / 2.0;
    }
}
