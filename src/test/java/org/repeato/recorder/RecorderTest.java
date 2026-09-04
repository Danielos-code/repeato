package org.repeato.recorder;

import org.junit.jupiter.api.Test;
import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Nur die Maus-Abtastschwelle (`docs/plan.md` §8) — Verdichtung ist Sache des {@link Compactor}. */
class RecorderTest {

    private final FakeClock clock = new FakeClock();
    private final Recorder recorder = new Recorder(clock);

    @Test
    void verwirftMausbewegungInnerhalbVonZeitUndDistanzschwelle() {
        clock.set(0);
        recorder.onMouseMove(100, 100);
        clock.advance(5);
        recorder.onMouseMove(102, 100); // <15ms UND <=5px -> verworfen

        assertEquals(List.of(new RawEvent.MouseMoveEvent(0, 100, 100)), recorder.events());
    }

    @Test
    void zeichnetMausbewegungAbGenugZeitAuf() {
        clock.set(0);
        recorder.onMouseMove(100, 100);
        clock.advance(15);
        recorder.onMouseMove(101, 100); // >=15ms, obwohl kaum Distanz

        assertEquals(List.of(
                new RawEvent.MouseMoveEvent(0, 100, 100),
                new RawEvent.MouseMoveEvent(15, 101, 100)
        ), recorder.events());
    }

    @Test
    void zeichnetMausbewegungAbGenugDistanzAuf() {
        clock.set(0);
        recorder.onMouseMove(100, 100);
        clock.advance(1);
        recorder.onMouseMove(110, 100); // >5px, obwohl kaum Zeit vergangen

        assertEquals(List.of(
                new RawEvent.MouseMoveEvent(0, 100, 100),
                new RawEvent.MouseMoveEvent(1, 110, 100)
        ), recorder.events());
    }

    @Test
    void ersteMausbewegungNachMouseDownWirdImmerAufgezeichnet() {
        clock.set(0);
        recorder.onMouseDown(50, 50, MouseButton.LEFT);
        clock.advance(1);
        recorder.onMouseMove(51, 50); // <15ms, <=5px, aber direkt nach MOUSE_DOWN

        assertEquals(List.of(
                new RawEvent.MouseDownEvent(0, 50, 50, MouseButton.LEFT),
                new RawEvent.MouseMoveEvent(1, 51, 50)
        ), recorder.events());
    }

    @Test
    void zeichnetAndereEreignistypenImmerUnverdichtetAuf() {
        clock.set(0);
        recorder.onMouseDown(1, 1, MouseButton.LEFT);
        clock.advance(1);
        recorder.onMouseUp(1, 1, MouseButton.LEFT);
        clock.advance(1);
        recorder.onScroll(-3, false);
        clock.advance(1);
        recorder.onKeyDown("A", KeyLocation.STANDARD);
        clock.advance(1);
        recorder.onKeyTyped('a');
        clock.advance(1);
        recorder.onKeyUp("A", KeyLocation.STANDARD);

        assertEquals(6, recorder.events().size());
    }

    @Test
    void resetLeertGesammelteEreignisse() {
        recorder.onMouseMove(1, 1);
        recorder.reset();

        assertEquals(List.of(), recorder.events());
    }

    /**
     * Selbstfilterung der eigenen Steuertasten (`docs/plan.md` §8, `CLAUDE.md`
     * Korrektheitsfalle): der Hotkey feuert erst beim letzten Tastendruck des Chords, die
     * vorherigen Tasten wurden bis dahin schon ganz normal aufgezeichnet — der Aufrufer
     * (`ControlCenter`) muss sie rückwirkend entfernen können, ohne dazwischenliegende,
     * unbeteiligte Ereignisse anzutasten.
     */
    @Test
    void entferntRueckwirkendDieLetztenTastendruckeDerAngegebenenTasten() {
        clock.set(0);
        recorder.onKeyDown("CTRL", KeyLocation.STANDARD);
        clock.advance(1);
        recorder.onMouseMove(1, 1);
        clock.advance(1);
        recorder.onKeyDown("ALT", KeyLocation.STANDARD);
        clock.advance(1);
        recorder.onKeyDown("R", KeyLocation.STANDARD);

        recorder.removeKeyDownEvents(Set.of("CTRL", "ALT", "R"));

        assertEquals(List.of(new RawEvent.MouseMoveEvent(1, 1, 1)), recorder.events());
    }

    @Test
    void entferntNurDieAngegebenenTastenUndLaesstAndereUnberuehrt() {
        clock.set(0);
        recorder.onKeyDown("CTRL", KeyLocation.STANDARD);
        clock.advance(1);
        recorder.onKeyDown("A", KeyLocation.STANDARD);

        recorder.removeKeyDownEvents(Set.of("CTRL"));

        assertEquals(List.of(new RawEvent.KeyDownEvent(1, "A", KeyLocation.STANDARD)), recorder.events());
    }
}
