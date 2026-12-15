package org.repeato.player;

/** Die Aufrufkette eines Makros ist nicht abspielbar (`docs/plan.md` §27, Vorprüfung). */
public class MacroLinkException extends Exception {

    public MacroLinkException(String message) {
        super(message);
    }
}
