package org.repeato.control;

import org.junit.jupiter.api.Test;
import org.repeato.model.KeyLocation;
import org.repeato.player.KeyCodes;
import org.repeato.recorder.Recorder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.repeato.model.MouseButton;
import org.repeato.recorder.RawEvent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ControlCenter} ist der einzige {@code InputSource.Listener}, der je an den
 * persistenten globalen Hook übergeben wird — fächert an Echo-Unterdrückung,
 * Hotkey-Erkennung und einen optional laufenden {@link Recorder} auf (`docs/plan.md` §9/§10).
 */
class ControlCenterTest {

    private final List<ControlAction> fired = new ArrayList<>();
    private final EchoSuppressor echo = new EchoSuppressor(() -> 0L, 500);
    private final HotkeyDispatcher hotkeys = new HotkeyDispatcher(Map.of(
            ControlAction.TOGGLE_RECORDING, Set.of("CTRL", "ALT", "R"),
            ControlAction.STOP, Set.of("PAUSE")));
    private final ControlCenter center = new ControlCenter(echo, hotkeys);

    ControlCenterTest() {
        hotkeys.on(ControlAction.TOGGLE_RECORDING, () -> fired.add(ControlAction.TOGGLE_RECORDING));
        hotkeys.on(ControlAction.STOP, () -> fired.add(ControlAction.STOP));
    }

    @Test
    void hotkeyFeuertAuchOhneAktivenRecorder() {
        center.onKeyDown("PAUSE", KeyLocation.STANDARD);

        assertEquals(List.of(ControlAction.STOP), fired);
    }

    @Test
    void normaleTastenWerdenAnDenAktivenRecorderDurchgereicht() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);

        center.onKeyDown("A", KeyLocation.STANDARD);
        center.onKeyUp("A", KeyLocation.STANDARD);

        assertEquals(2, recorder.events().size());
    }

    /**
     * Selbstfilterung: die Chord-Tasten wurden schon durchgereicht (Strg, Alt), bevor R den
     * Chord komplettiert — der komplette Chord muss rückwirkend aus der Aufnahme
     * verschwinden, inklusive der noch ausstehenden KEY_UP-Ereignisse (`CLAUDE.md`
     * Korrektheitsfalle, Abnahmepunkt 8).
     */
    @Test
    void kompletterHotkeyWirdRueckwirkendAusDerAufnahmeEntferntInklusiveLoslassen() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);

        center.onKeyDown("CTRL", KeyLocation.STANDARD);
        center.onKeyDown("ALT", KeyLocation.STANDARD);
        center.onKeyDown("R", KeyLocation.STANDARD); // komplettiert den Chord

        assertEquals(List.of(ControlAction.TOGGLE_RECORDING), fired);
        assertTrue(recorder.events().isEmpty(), "Chord-Tasten dürfen nicht in der Aufnahme landen");

        center.onKeyUp("R", KeyLocation.STANDARD);
        center.onKeyUp("ALT", KeyLocation.STANDARD);
        center.onKeyUp("CTRL", KeyLocation.STANDARD);

        assertTrue(recorder.events().isEmpty(), "auch die zugehörigen KEY_UP müssen unterdrückt werden");
    }

    @Test
    void erwartetesEchoWirdWederAnRecorderNochAnHotkeyDispatcherWeitergereicht() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);
        echo.expect(new EchoSuppressor.KeyEcho(true, KeyCodes.forName("PAUSE", KeyLocation.STANDARD)));

        center.onKeyDown("PAUSE", KeyLocation.STANDARD);

        assertTrue(fired.isEmpty(), "Echo darf den Not-Aus nicht selbst auslösen");
        assertTrue(recorder.events().isEmpty(), "Echo darf nicht aufgezeichnet werden");
    }

    /**
     * `KeyCodes.forName` kennt nicht jede von JNativeHook gelieferte kanonische Taste
     * (`docs/plan.md` §5) — der Echo-Abgleich darf daran nicht scheitern, sondern behandelt
     * eine unbekannte Taste einfach als „kein Echo" statt eine Exception nach oben zu reichen.
     */
    @Test
    void unbekannteTasteBeimEchoAbgleichWirftKeineExceptionUndWirdDurchgereicht() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);

        center.onKeyDown("UNBEKANNTE_TASTE", KeyLocation.STANDARD);

        assertEquals(1, recorder.events().size());
    }

    @Test
    void mausBewegungWirdAnAktivenRecorderDurchgereicht() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);

        center.onMouseMove(10, 20);

        assertEquals(1, recorder.events().size());
    }

    @Test
    void mausBewegungOhneAktivenRecorderWirdIgnoriert() {
        assertDoesNotThrow(() -> center.onMouseMove(10, 20));
    }

    @Test
    void mausTastenWerdenAnAktivenRecorderDurchgereicht() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);

        center.onMouseDown(10, 20, MouseButton.LEFT);
        center.onMouseUp(10, 20, MouseButton.LEFT);

        assertEquals(2, recorder.events().size());
    }

    @Test
    void mausTastenOhneAktivenRecorderWerdenIgnoriert() {
        assertDoesNotThrow(() -> {
            center.onMouseDown(10, 20, MouseButton.LEFT);
            center.onMouseUp(10, 20, MouseButton.LEFT);
        });
    }

    @Test
    void mausEchoWirdWederAnRecorderWeitergereicht() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);
        echo.expect(new EchoSuppressor.ButtonEcho(true, MouseButton.LEFT));
        echo.expect(new EchoSuppressor.ButtonEcho(false, MouseButton.LEFT));

        center.onMouseDown(10, 20, MouseButton.LEFT);
        center.onMouseUp(10, 20, MouseButton.LEFT);

        assertTrue(recorder.events().isEmpty(), "Echo darf nicht aufgezeichnet werden");
    }

    @Test
    void scrollWirdAnAktivenRecorderDurchgereicht() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);

        center.onScroll(3, false);

        assertEquals(1, recorder.events().size());
    }

    @Test
    void scrollOhneAktivenRecorderWirdIgnoriert() {
        assertDoesNotThrow(() -> center.onScroll(3, false));
    }

    @Test
    void getippteZeichenWerdenAnAktivenRecorderDurchgereicht() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);

        center.onKeyTyped('a');

        assertEquals(1, recorder.events().size());
        assertTrue(recorder.events().get(0) instanceof RawEvent.KeyTypedEvent);
    }

    @Test
    void getippteZeichenOhneAktivenRecorderWerdenIgnoriert() {
        assertDoesNotThrow(() -> center.onKeyTyped('a'));
    }

    @Test
    void erwartetesEchoBeimLoslassenWirdWederAnRecorderNochAnHotkeyDispatcherWeitergereicht() {
        Recorder recorder = new Recorder(System::currentTimeMillis);
        center.setRecorder(recorder);
        echo.expect(new EchoSuppressor.KeyEcho(false, KeyCodes.forName("PAUSE", KeyLocation.STANDARD)));

        center.onKeyUp("PAUSE", KeyLocation.STANDARD);

        assertTrue(fired.isEmpty(), "Echo darf den Not-Aus nicht selbst auslösen");
        assertTrue(recorder.events().isEmpty(), "Echo darf nicht aufgezeichnet werden");
    }

    @Test
    void normaleTasteOhneAktivenRecorderWirdIgnoriert() {
        assertDoesNotThrow(() -> {
            center.onKeyDown("A", KeyLocation.STANDARD);
            center.onKeyUp("A", KeyLocation.STANDARD);
        });
    }
}
