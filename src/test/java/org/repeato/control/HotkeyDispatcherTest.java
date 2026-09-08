package org.repeato.control;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link HotkeyDispatcher} erkennt Chords rein anhand des aktuell gehaltenen Tastensatzes —
 * kein Buffering, kein Timeout (`docs/plan.md` §10, Begründung im Implementierungsplan).
 */
class HotkeyDispatcherTest {

    private final List<ControlAction> fired = new ArrayList<>();

    private HotkeyDispatcher dispatcher() {
        HotkeyDispatcher d = new HotkeyDispatcher(Map.of(
                ControlAction.TOGGLE_RECORDING, Set.of("CTRL", "ALT", "R"),
                ControlAction.START_PLAYBACK, Set.of("CTRL", "ALT", "P"),
                ControlAction.STOP, Set.of("PAUSE")));
        d.on(ControlAction.TOGGLE_RECORDING, () -> fired.add(ControlAction.TOGGLE_RECORDING));
        d.on(ControlAction.START_PLAYBACK, () -> fired.add(ControlAction.START_PLAYBACK));
        d.on(ControlAction.STOP, () -> fired.add(ControlAction.STOP));
        return d;
    }

    @Test
    void chordInBeliebigerReihenfolgeFeuertGenauEinmal() {
        HotkeyDispatcher d = dispatcher();

        d.onKeyDown("ALT");
        d.onKeyDown("CTRL");
        Optional<Set<String>> result = d.onKeyDown("R");

        assertEquals(List.of(ControlAction.TOGGLE_RECORDING), fired);
        assertEquals(Optional.of(Set.of("CTRL", "ALT", "R")), result);
    }

    @Test
    void einzelneTasteAlsChordFunktioniertAuch() {
        HotkeyDispatcher d = dispatcher();

        d.onKeyDown("PAUSE");

        assertEquals(List.of(ControlAction.STOP), fired);
    }

    @Test
    void autoRepeatDerLetztenTasteFeuertNichtErneut() {
        HotkeyDispatcher d = dispatcher();
        d.onKeyDown("CTRL");
        d.onKeyDown("ALT");
        d.onKeyDown("R");

        Optional<Set<String>> secondFire = d.onKeyDown("R");

        assertEquals(List.of(ControlAction.TOGGLE_RECORDING), fired);
        assertTrue(secondFire.isEmpty());
    }

    @Test
    void teilmengeFeuertNicht() {
        HotkeyDispatcher d = dispatcher();

        d.onKeyDown("CTRL");
        d.onKeyDown("ALT");

        assertTrue(fired.isEmpty());
    }

    @Test
    void nachLoslassenUndErneutemDrueckenFeuertEsWieder() {
        HotkeyDispatcher d = dispatcher();
        d.onKeyDown("CTRL");
        d.onKeyDown("ALT");
        d.onKeyDown("R");
        d.onKeyUp("R");
        d.onKeyUp("ALT");
        d.onKeyUp("CTRL");

        d.onKeyDown("CTRL");
        d.onKeyDown("ALT");
        d.onKeyDown("R");

        assertEquals(List.of(ControlAction.TOGGLE_RECORDING, ControlAction.TOGGLE_RECORDING), fired);
    }

    @Test
    void gemeinsamesPraefixStoertBenachbarteChordsNicht() {
        HotkeyDispatcher d = dispatcher();
        d.onKeyDown("CTRL");
        d.onKeyDown("ALT");
        d.onKeyDown("R");
        d.onKeyUp("R");

        d.onKeyDown("P");

        assertEquals(List.of(ControlAction.TOGGLE_RECORDING, ControlAction.START_PLAYBACK), fired);
    }

    /** Einstellungen-Dialog (S9, `docs/plan.md` §15) ändert Bindungen zur Laufzeit. */
    @Test
    void rebindErsetztBindungenSofort() {
        HotkeyDispatcher d = dispatcher();

        d.rebind(Map.of(
                ControlAction.TOGGLE_RECORDING, Set.of("CTRL", "ALT", "T"),
                ControlAction.START_PLAYBACK, Set.of("CTRL", "ALT", "P"),
                ControlAction.STOP, Set.of("PAUSE")));

        d.onKeyDown("CTRL");
        d.onKeyDown("ALT");
        Optional<Set<String>> oldChordResult = d.onKeyDown("R");
        assertTrue(fired.isEmpty());
        assertTrue(oldChordResult.isEmpty());

        d.onKeyUp("R");
        d.onKeyUp("ALT");
        d.onKeyUp("CTRL");
        d.onKeyDown("CTRL");
        d.onKeyDown("ALT");
        d.onKeyDown("T");
        assertEquals(List.of(ControlAction.TOGGLE_RECORDING), fired);
    }
}
