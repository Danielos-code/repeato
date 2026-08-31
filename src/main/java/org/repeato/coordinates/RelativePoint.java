package org.repeato.coordinates;

/** Bruchwert-Koordinate (0..1) bezogen auf {@code screenIndex}, wie sie der Recorder ablegt. */
public record RelativePoint(int screenIndex, double x, double y) {
}
