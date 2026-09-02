package org.repeato.player;

/**
 * Steuerparameter eines einzelnen Wiedergabe-Durchlaufs. Geschwindigkeitsfaktor,
 * Wiederholungen, Pause zwischen Durchläufen und Delay-Kappung gehören laut
 * `docs/PROGRESS.md` (S5 · Steuerung & Not-Aus) nicht zu diesem Slice.
 */
public record PlaybackOptions(boolean dryRun, int typeTextIntervalMs) {

    /** Tippintervall-Standard 15 ms (`docs/plan.md` §15). */
    public static PlaybackOptions defaults() {
        return new PlaybackOptions(false, 15);
    }
}
