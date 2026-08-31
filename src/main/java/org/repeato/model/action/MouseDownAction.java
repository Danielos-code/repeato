package org.repeato.model.action;

import org.repeato.model.MouseButton;

/** Notausgang, wenn der Compactor eine Maustastenfolge nicht zu DRAG/CLICK falten kann. */
public class MouseDownAction extends Action {
    public double x;
    public double y;
    public int screen;
    public MouseButton button;
}
