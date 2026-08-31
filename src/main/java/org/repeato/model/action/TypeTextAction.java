package org.repeato.model.action;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Textblock, layout-unabhängig; der Player entscheidet, wie das Zeichen erzeugt wird. */
public class TypeTextAction extends Action {
    public String text;

    /** Tippintervall in ms/Zeichen, überschreibt die Einstellung. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public Integer charInterval;
}
