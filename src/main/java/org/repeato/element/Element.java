package org.repeato.element;

import java.util.List;
import java.util.Map;

/**
 * Ein Bedienelement im Barrierefreiheits-Baum (`docs/plan.md` §35/§36). Port im Kern —
 * die AT-SPI-Anbindung ist eine Implementierung, Tests laufen gegen einen nachgebauten Baum.
 * Implementierungen übersetzen nur (Architekturregel 4); Suchen und Entscheiden gehören in
 * {@link SelectorMatcher} und den Player.
 *
 * <p>Jede Methode darf mit einer {@link RuntimeException} scheitern, z. B. wenn das Element
 * inzwischen verschwunden ist — Aufrufer im Kern fangen das ab.
 */
public interface Element {

    /** Rolle, z. B. {@code "push button"}, {@code "application"}. */
    String role();

    /** Zugänglicher Name, nie {@code null} (leer, wenn das Element keinen hat). */
    String name();

    /** Attribute des Toolkits; Firefox liefert u. a. {@code id}, {@code tag}, {@code class}. */
    Map<String, String> attributes();

    /** Zustand {@code showing}: Das Element ist gerade dargestellt. */
    boolean isShowing();

    /** Zustand {@code active}: Das Fenster hat den Tastaturfokus. */
    boolean isActive();

    /** Rechteck in Bildschirmkoordinaten, soweit das Toolkit sie kennt; sonst {@code null}. */
    Bounds bounds();

    List<Element> children();

    /** Namen der Aktionen, Index = Argument für {@link #doAction}. */
    List<String> actions();

    /** Löst die Aktion mit diesem Index aus; {@code false}, wenn das Toolkit ablehnt. */
    boolean doAction(int index);
}
