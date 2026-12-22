package org.repeato.player;

/** Die Aufrufkette eines Makros ist nicht abspielbar (`docs/plan.md` §27, Vorprüfung). */
public class MacroLinkException extends Exception {

    public MacroLinkException(String message) {
        super(message);
    }

    /** Mit der Exception, die das Laden des Ziels scheitern ließ (`docs/plan.md` §43). */
    public MacroLinkException(String message, Throwable cause) {
        super(message, cause);
    }
}
