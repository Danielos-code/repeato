package org.repeato.recorder;

/**
 * Konfigurierbare Aufnahme-Schwellwerte (`docs/plan.md` §15, S9) — bisher als
 * {@code static final} Konstanten in {@link Recorder} geführt, jetzt aus
 * {@code settings.json} speisbar. Analog zu {@link org.repeato.player.PlaybackOptions}.
 */
public record RecorderConfig(long sampleIntervalMs, int sampleDistancePx, int thumbWidth, int thumbHeight) {

    private static final RecorderConfig DEFAULTS = new RecorderConfig(15, 5, 120, 80);

    public static RecorderConfig defaults() {
        return DEFAULTS;
    }
}
