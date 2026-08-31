package org.repeato.model.action;

import org.repeato.model.MouseButton;

/**
 * Gemeinsame Felder von {@link ClickAction}, {@link MouseDownAction} und
 * {@link MouseUpAction}: eine Position plus die betroffene Maustaste.
 */
public abstract class PointerAction extends Action {
    public double x;
    public double y;
    public int screen;
    public MouseButton button;
}
