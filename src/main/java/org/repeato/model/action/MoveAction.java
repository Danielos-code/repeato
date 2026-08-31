package org.repeato.model.action;

import java.util.List;

/** Mausbewegung ohne gedrückte Taste. */
public class MoveAction extends Action {
    public int duration;
    public int screen;
    public List<double[]> path;
}
