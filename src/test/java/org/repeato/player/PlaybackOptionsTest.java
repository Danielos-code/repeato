package org.repeato.player;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

/** Validierung im kompakten Konstruktor von {@link PlaybackOptions} (`docs/plan.md` §9). */
class PlaybackOptionsTest {

    @Test
    void wirftBeiNichtPositivemSpeedFactor() {
        assertThrows(IllegalArgumentException.class,
                () -> new PlaybackOptions(false, 15, 0.0, false, 1, 500, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new PlaybackOptions(false, 15, -1.0, false, 1, 500, 0));
    }

    @Test
    void wirftBeiRepeatCountUnterEins() {
        assertThrows(IllegalArgumentException.class,
                () -> new PlaybackOptions(false, 15, 1.0, false, 0, 500, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new PlaybackOptions(false, 15, 1.0, false, -1, 500, 0));
    }

    @Test
    void wirftBeiNegativemTypeTextIntervalMs() {
        assertThrows(IllegalArgumentException.class,
                () -> new PlaybackOptions(false, -1, 1.0, false, 1, 500, 0));
    }

    @Test
    void wirftBeiNegativemRepeatPauseMs() {
        assertThrows(IllegalArgumentException.class,
                () -> new PlaybackOptions(false, 15, 1.0, false, 1, -1, 0));
    }

    @Test
    void wirftBeiNegativemDelayCapMs() {
        assertThrows(IllegalArgumentException.class,
                () -> new PlaybackOptions(false, 15, 1.0, false, 1, 500, -1));
    }
}
