package org.repeato.model.action;

import org.repeato.model.MouseButton;

import java.util.List;

/** Ziehen mit gedrückter Maustaste von {@code from} nach {@code to} entlang {@code path}. */
public class DragAction extends Action {
    public double[] from;
    public double[] to;
    public List<double[]> path;
    public int duration;
    public int screen;
    public MouseButton button;
}
