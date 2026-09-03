package org.repeato.recorder;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathSimplifierTest {

    @Test
    void behaeltNurStartUndEndeBeiGeraderLinie() {
        List<int[]> points = List.of(
                new int[]{0, 0}, new int[]{10, 0}, new int[]{20, 0}, new int[]{30, 0}, new int[]{40, 0});

        List<int[]> result = PathSimplifier.simplify(points, 1.0);

        assertEquals(2, result.size());
        assertEquals(0, result.get(0)[0]);
        assertEquals(40, result.get(1)[0]);
    }

    @Test
    void behaeltPunktMitGrosserAbweichung() {
        List<int[]> points = List.of(
                new int[]{0, 0}, new int[]{20, 50}, new int[]{40, 0});

        List<int[]> result = PathSimplifier.simplify(points, 1.0);

        assertEquals(3, result.size());
        assertEquals(20, result.get(1)[0]);
        assertEquals(50, result.get(1)[1]);
    }

    @Test
    void laesstPfadMitWenigerAlsDreiPunktenUnveraendert() {
        List<int[]> points = List.of(new int[]{0, 0}, new int[]{10, 10});

        List<int[]> result = PathSimplifier.simplify(points, 1.0);

        assertEquals(2, result.size());
    }

    @Test
    void groesseresEpsilonLiefertWenigerPunkte() {
        List<int[]> points = List.of(
                new int[]{0, 0}, new int[]{10, 2}, new int[]{20, 0}, new int[]{30, 2}, new int[]{40, 0});

        List<int[]> strict = PathSimplifier.simplify(points, 0.5);
        List<int[]> loose = PathSimplifier.simplify(points, 5.0);

        assertTrue(loose.size() < strict.size());
        assertEquals(2, loose.size());
    }
}
