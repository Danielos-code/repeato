package org.repeato.player;

/**
 * Steuerparameter eines Wiedergabe-Laufs (`docs/plan.md` §9, S5 · Steuerung & Not-Aus).
 *
 * @param speedFactor     wirkt auf {@code delay}, {@code duration} und das Tippintervall;
 *                        Untergrenze 5 ms pro Wartezeit, damit bei hohen Faktoren nichts auf
 *                        0 kollabiert.
 * @param infiniteRepeat  {@code repeatCount} wird ignoriert, wenn {@code true}.
 * @param repeatCount     feste Anzahl Durchläufe, mindestens 1.
 * @param repeatPauseMs   Pause zwischen zwei Durchläufen, Standard 500 ms — nicht von
 *                        {@code speedFactor} betroffen (§9 nennt nur delay/duration/Tippintervall).
 * @param delayCapMs      Obergrenze für {@code delay}, {@code 0} = keine Kappung.
 */
public record PlaybackOptions(boolean dryRun, int typeTextIntervalMs, double speedFactor,
                               boolean infiniteRepeat, int repeatCount, int repeatPauseMs,
                               int delayCapMs) {

    public PlaybackOptions {
        if (speedFactor <= 0) {
            throw new IllegalArgumentException("speedFactor muss positiv sein: " + speedFactor);
        }
        if (repeatCount < 1) {
            throw new IllegalArgumentException("repeatCount muss mindestens 1 sein: " + repeatCount);
        }
        if (typeTextIntervalMs < 0 || repeatPauseMs < 0 || delayCapMs < 0) {
            throw new IllegalArgumentException("typeTextIntervalMs, repeatPauseMs und delayCapMs dürfen nicht negativ sein");
        }
    }

    /** Normale Geschwindigkeit, ein Durchlauf, keine Kappung; Tippintervall-Standard 15 ms (`docs/plan.md` §15). */
    public static PlaybackOptions defaults() {
        return new PlaybackOptions(false, 15, 1.0, false, 1, 500, 0);
    }
}
