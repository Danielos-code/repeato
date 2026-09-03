package org.repeato.recorder;

import java.util.ArrayList;
import java.util.List;

/**
 * Douglas-Peucker-Pfadvereinfachung (`docs/plan.md` §8). Rein geometrisch auf rohen
 * Pixelpunkten — kennt weder Zeit noch Koordinatenmodus, deshalb unabhängig von {@link
 * Compactor} testbar.
 */
public final class PathSimplifier {

    private PathSimplifier() {
    }

    /** {@code points}: [x,y]-Paare in Pixeln. {@code epsilon}: Toleranz in Pixeln. */
    public static List<int[]> simplify(List<int[]> points, double epsilon) {
        if (points.size() < 3) {
            return new ArrayList<>(points);
        }
        boolean[] keep = new boolean[points.size()];
        keep[0] = true;
        keep[points.size() - 1] = true;
        simplifyRange(points, 0, points.size() - 1, epsilon, keep);

        List<int[]> result = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            if (keep[i]) {
                result.add(points.get(i));
            }
        }
        return result;
    }

    private static void simplifyRange(List<int[]> points, int start, int end, double epsilon, boolean[] keep) {
        if (end <= start + 1) {
            return;
        }
        int[] a = points.get(start);
        int[] b = points.get(end);
        double maxDistance = -1;
        int maxIndex = -1;
        for (int i = start + 1; i < end; i++) {
            double distance = perpendicularDistance(points.get(i), a, b);
            if (distance > maxDistance) {
                maxDistance = distance;
                maxIndex = i;
            }
        }
        if (maxDistance > epsilon) {
            keep[maxIndex] = true;
            simplifyRange(points, start, maxIndex, epsilon, keep);
            simplifyRange(points, maxIndex, end, epsilon, keep);
        }
    }

    private static double perpendicularDistance(int[] p, int[] a, int[] b) {
        double dx = b[0] - a[0];
        double dy = b[1] - a[1];
        if (dx == 0 && dy == 0) {
            return Math.hypot(p[0] - a[0], p[1] - a[1]);
        }
        double t = ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / (dx * dx + dy * dy);
        double projX = a[0] + t * dx;
        double projY = a[1] + t * dy;
        return Math.hypot(p[0] - projX, p[1] - projY);
    }
}
