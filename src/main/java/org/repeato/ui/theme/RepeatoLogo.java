package org.repeato.ui.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * App-Logo: abgerundetes Quadrat in der Akzentfarbe, darauf ein weißer Wiederholungs-Ring mit
 * Pfeilspitze und ein Play-Dreieck („aufnehmen, beliebig oft abspielen"). Zur Laufzeit
 * gezeichnet statt als PNG gebündelt, damit es in jeder Größe scharf bleibt und der Tray die
 * Grundfarbe je Zustand tauschen kann. Die Geometrie ist auf ein 256er-Raster ausgelegt und
 * deckungsgleich mit `docs/brand/repeato-logo.svg` — Änderungen an beiden Stellen nachziehen.
 */
public final class RepeatoLogo {

    private RepeatoLogo() {
    }

    /** Größen für {@code Window#setIconImages} — das OS wählt je nach Kontext die passende. */
    private static final int[] ICON_SIZES = {16, 20, 24, 32, 40, 48, 64, 128, 256};

    private static final double GRID = 256;
    /** Ring, Pfeil und Play-Dreieck sind alle an der Rastermitte ausgerichtet. */
    private static final double CENTER = GRID / 2;
    private static final double CORNER = 60;
    /** Ring beginnt rechts oben und läuft im Uhrzeigersinn bis ganz oben (Java2D: Grad, gegen den Uhrzeigersinn positiv). */
    private static final double RING_START_DEG = 25;
    private static final double RING_SWEEP_DEG = -295;
    /** Leicht links der Mitte, damit die Pfeilspitze das Ringende überdeckt statt daneben anzusetzen. */
    private static final double ARROW_BASE_X = CENTER - 4;
    /** Dünne Kontur mit runden Ecken nimmt Pfeilspitze und Dreieck die harten Spitzen. */
    private static final float SOFTEN_STROKE = 8f;

    /**
     * Strichstärken und Maße des Glyphen. Unter {@link #SMALL_SIZE} Pixeln (Tray, Titelleiste)
     * gilt ein kräftigerer Zuschnitt — sonst zerfällt der Ring zur Haarlinie und das
     * Play-Dreieck zu einem Pixelklumpen.
     */
    private record Glyph(double ringRadius, double ringStroke, double arrowLength, double arrowHalf,
                         double playLeft, double playRight, double playHalf) {
    }

    private static final Glyph REGULAR = new Glyph(66, 20, 32, 24, 114, 158, 26);
    private static final Glyph SMALL = new Glyph(74, 30, 34, 30, 112, 164, 30);
    private static final int SMALL_SIZE = 32;

    /** Logo in Markenfarbe für Fenster/Taskleiste. */
    public static List<Image> iconImages() {
        List<Image> images = new ArrayList<>(ICON_SIZES.length);
        for (int size : ICON_SIZES) {
            images.add(image(size, RepeatoTheme.ACCENT));
        }
        return images;
    }

    /** Logo in der Grundfarbe {@code base} — der Verlauf wird daraus abgeleitet. */
    public static BufferedImage image(int size, Color base) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.scale(size / GRID, size / GRID);

        g.setPaint(new GradientPaint(0, 0, lighter(base), (float) GRID, (float) GRID, darker(base)));
        g.fill(new RoundRectangle2D.Double(0, 0, GRID, GRID, CORNER * 2, CORNER * 2));

        Glyph glyph = size < SMALL_SIZE ? SMALL : REGULAR;
        double r = glyph.ringRadius();
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke((float) glyph.ringStroke(), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        // Die Lücke zwischen Ringanfang und -ende trägt die Pfeilspitze.
        g.draw(new Arc2D.Double(CENTER - r, CENTER - r, r * 2, r * 2, RING_START_DEG, RING_SWEEP_DEG, Arc2D.OPEN));

        g.setStroke(new BasicStroke(SOFTEN_STROKE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double top = CENTER - r;
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(ARROW_BASE_X, top - glyph.arrowHalf());
        arrow.lineTo(ARROW_BASE_X + glyph.arrowLength(), top);
        arrow.lineTo(ARROW_BASE_X, top + glyph.arrowHalf());
        arrow.closePath();
        g.fill(arrow);
        g.draw(arrow);

        Path2D play = new Path2D.Double();
        play.moveTo(glyph.playLeft(), CENTER - glyph.playHalf());
        play.lineTo(glyph.playRight(), CENTER);
        play.lineTo(glyph.playLeft(), CENTER + glyph.playHalf());
        play.closePath();
        g.fill(play);
        g.draw(play);

        g.dispose();
        return image;
    }

    private static Color lighter(Color c) {
        return mix(c, Color.WHITE, 0.16);
    }

    private static Color darker(Color c) {
        return mix(c, Color.BLACK, 0.14);
    }

    private static Color mix(Color a, Color b, double t) {
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
