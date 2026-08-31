package org.repeato.model.action;

import org.repeato.model.KeyLocation;

/**
 * Gemeinsame Felder von {@link KeyPressAction}, {@link KeyDownAction} und {@link KeyUpAction}
 * — sie unterscheiden sich nur darin, was mit der physischen Taste passiert (drücken +
 * loslassen, nur drücken, nur loslassen), nicht in den Daten, die sie dafür brauchen.
 */
public abstract class KeyAction extends Action {
    public String key;
    public KeyLocation location;
}
