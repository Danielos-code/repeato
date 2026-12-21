package org.repeato.control;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Nur ein Vorgang zur selben Zeit (`docs/plan.md` §40, KI-15). */
class StartGuardTest {

    @Test
    void freiWennNichtsLaeuft() {
        assertEquals(Optional.empty(), StartGuard.blockedBy(false, false, false, false));
    }

    @Test
    void laufendeAufnahmeBlockiert() {
        assertEquals(Optional.of(StartGuard.Blocker.RECORDING), StartGuard.blockedBy(true, false, false, false));
    }

    @Test
    void laufendeWiedergabeBlockiert() {
        assertEquals(Optional.of(StartGuard.Blocker.PLAYBACK), StartGuard.blockedBy(false, true, false, false));
    }

    @Test
    void offenerCountdownBlockiert() {
        assertEquals(Optional.of(StartGuard.Blocker.COUNTDOWN), StartGuard.blockedBy(false, false, true, false));
    }

    @Test
    void offenesVorwarnfensterBlockiert() {
        assertEquals(Optional.of(StartGuard.Blocker.SCHEDULED_START), StartGuard.blockedBy(false, false, false, true));
    }

    /** Gemeldet wird, was gerade wirklich läuft, nicht was erst bevorsteht. */
    @Test
    void laufendesHatVorrangVorBevorstehendem() {
        assertEquals(Optional.of(StartGuard.Blocker.RECORDING), StartGuard.blockedBy(true, true, true, true));
        assertEquals(Optional.of(StartGuard.Blocker.PLAYBACK), StartGuard.blockedBy(false, true, true, true));
        assertEquals(Optional.of(StartGuard.Blocker.COUNTDOWN), StartGuard.blockedBy(false, false, true, true));
    }
}
