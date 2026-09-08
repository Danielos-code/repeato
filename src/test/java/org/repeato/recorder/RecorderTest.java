package org.repeato.recorder;

import org.junit.jupiter.api.Test;
import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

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

    /**
     * Screenshots (`docs/plan.md` §11) müssen vor der Klick-Reaktion aufgenommen werden —
     * einzig möglicher Zeitpunkt ist synchron in {@code onMouseDown}. {@code thumbnails()}
     * läuft parallel zu {@code events()}: an jedem Mouse-Down-Index steht das Ergebnis von
     * {@link ScreenCapture#capture}, sonst {@code null}.
     */
    @Test
    void erfasstScreenshotBeiMouseDownParallelZuDenEreignissen() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        ScreenCapture capture = (centerX, centerY, width, height) -> {
            assertEquals(50, centerX);
            assertEquals(60, centerY);
            assertEquals(120, width);
            assertEquals(80, height);
            return image;
        };
        Recorder recorder = new Recorder(clock, capture);
        clock.set(0);

        recorder.onMouseDown(50, 60, MouseButton.LEFT);
        clock.advance(1);
        recorder.onMouseUp(50, 60, MouseButton.LEFT);

        assertEquals(2, recorder.events().size());
        assertEquals(2, recorder.thumbnails().size());
        assertSame(image, recorder.thumbnails().get(0));
        assertNull(recorder.thumbnails().get(1));
    }

    @Test
    void ohneInjizierteScreenCaptureBleibenAlleThumbnailsLeer() {
        clock.set(0);
        recorder.onMouseDown(1, 1, MouseButton.LEFT);

        assertEquals(java.util.Collections.singletonList(null), recorder.thumbnails());
    }

    /** Konfigurierbare Abtastschwelle und Ausschnittgröße (S9, `docs/plan.md` §15). */
    @Test
    void konfigurierteAbtastschwelleWirdVerwendet() {
        RecorderConfig config = new RecorderConfig(50, 20, 120, 80);
        Recorder recorder = new Recorder(clock, ScreenCapture.NONE, config);
        clock.set(0);
        recorder.onMouseMove(100, 100);
        clock.advance(30);
        recorder.onMouseMove(110, 100); // <50ms UND <20px -> mit Standardschwelle (15/5) waere das aufgezeichnet, hier verworfen

        assertEquals(List.of(new RawEvent.MouseMoveEvent(0, 100, 100)), recorder.events());
    }

    @Test
    void konfigurierteAusschnittgroesseWirdAnScreenCaptureUebergeben() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        ScreenCapture capture = (centerX, centerY, width, height) -> {
            assertEquals(200, width);
            assertEquals(150, height);
            return image;
        };
        RecorderConfig config = new RecorderConfig(15, 5, 200, 150);
        Recorder recorder = new Recorder(clock, capture, config);
        clock.set(0);

        recorder.onMouseDown(50, 60, MouseButton.LEFT);

        assertSame(image, recorder.thumbnails().get(0));
    }
}
