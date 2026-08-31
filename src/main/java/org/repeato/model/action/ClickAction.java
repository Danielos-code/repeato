package org.repeato.model.action;

import org.repeato.model.MouseButton;

/** Klick; {@code count: 2} = Doppelklick. */
public class ClickAction extends Action {
    public double x;
    public double y;
    public int screen;
    public MouseButton button;
    public int count = 1;
}
