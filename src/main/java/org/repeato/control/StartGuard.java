package org.repeato.control;

import java.util.Optional;

/**
 * Entscheidet, ob eine Aufnahme, eine Wiedergabe oder ein geplanter Lauf beginnen darf
 * (`docs/plan.md` §40): Es läuft immer nur ein Vorgang, und auch ein bevorstehender zählt schon.
 */
public final class StartGuard {

    /** Was einen neuen Start gerade verhindert. */
    public enum Blocker { RECORDING, PLAYBACK, COUNTDOWN, SCHEDULED_START }

    private StartGuard() {
    }

    /** Leer = frei. Laufendes wird vor Bevorstehendem genannt. */
    public static Optional<Blocker> blockedBy(boolean recording, boolean playing,
                                              boolean countdownOpen, boolean scheduledStartPending) {
        if (recording) {
            return Optional.of(Blocker.RECORDING);
        }
        if (playing) {
            return Optional.of(Blocker.PLAYBACK);
        }
        if (countdownOpen) {
            return Optional.of(Blocker.COUNTDOWN);
        }
        return scheduledStartPending ? Optional.of(Blocker.SCHEDULED_START) : Optional.empty();
    }
}
