package org.repeato.model.action;

/** Textblock, layout-unabhängig; der Player entscheidet, wie das Zeichen erzeugt wird. */
public class TypeTextAction extends Action {
    public String text;

    /** Tippintervall in ms/Zeichen, überschreibt die Einstellung. */
    public Integer charInterval;
}
