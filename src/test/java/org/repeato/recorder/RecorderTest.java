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

/**
 * Rohaufzeichnung (`docs/plan.md` §8): Maus-Abtastschwelle, Selbstfilterung der Steuertasten,
 * Verwerfen des Stopp-Klicks und Stummschaltung (§28) — Verdichtung ist Sache des {@link Compactor}.
 */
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
     * einzig möglicher Zeitpunkt ist synchron in {@code onMouseDown}. An jedem
     * Mouse-Down-Eintrag steht das Ergebnis von {@link ScreenCapture#capture}, sonst {@code null}.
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
        assertEquals(2, recorder.recording().size());
        assertSame(image, recorder.recording().get(0).thumbnail());
        assertNull(recorder.recording().get(1).thumbnail());
    }

    @Test
    void ohneInjizierteScreenCaptureBleibenAlleThumbnailsLeer() {
        clock.set(0);
        recorder.onMouseDown(1, 1, MouseButton.LEFT);

        assertNull(recorder.recording().get(0).thumbnail());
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

        assertSame(image, recorder.recording().get(0).thumbnail());
    }

    // --- Stopp-Klick verwerfen (`docs/plan.md` §28) ----------------------------------------

    /** Echter Schritt: Klick bei (10,10), danach Tastendruck — darf nie angetastet werden. */
    private void echterKlickUndTaste() {
        recorder.onMouseDown(10, 10, MouseButton.LEFT);
        clock.advance(50);
        recorder.onMouseUp(10, 10, MouseButton.LEFT);
        clock.advance(50);
        recorder.onKeyDown("A", KeyLocation.STANDARD);
        clock.advance(50);
        recorder.onKeyUp("A", KeyLocation.STANDARD);
        clock.advance(500);
    }

    /** Anfahrt zum Stopp-Knopf bei (500,40), drei abgetastete Bewegungen. */
    private void anfahrtZumKnopf() {
        recorder.onMouseMove(100, 100);
        clock.advance(100);
        recorder.onMouseMove(300, 70);
        clock.advance(100);
        recorder.onMouseMove(500, 40);
        clock.advance(100);
    }

    @Test
    void entferntEinzelnesMouseDownAmEndeSamtAnfahrt() {
        clock.set(0);
        echterKlickUndTaste();
        List<RawEvent> vorher = recorder.events();
        anfahrtZumKnopf();
        recorder.onMouseDown(500, 40, MouseButton.LEFT);

        recorder.removeTrailingClick();

        assertEquals(vorher, recorder.events());
    }

    @Test
    void entferntKlickMitLoslassenUndNachlaufendenBewegungen() {
        clock.set(0);
        echterKlickUndTaste();
        List<RawEvent> vorher = recorder.events();
        anfahrtZumKnopf();
        recorder.onMouseDown(500, 40, MouseButton.LEFT);
        clock.advance(80);
        recorder.onMouseMove(510, 40);
        clock.advance(20);
        recorder.onMouseUp(510, 40, MouseButton.LEFT);
        clock.advance(20);
        recorder.onMouseMove(530, 45);

        recorder.removeTrailingClick();

        assertEquals(vorher, recorder.events());
    }

    @Test
    void thumbnailsBleibenIndexGleichZuDenEreignissen() {
        BufferedImage echt = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        BufferedImage stopp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        ScreenCapture capture = (x, y, w, h) -> x == 500 ? stopp : echt;
        Recorder recorder = new Recorder(clock, capture);
        clock.set(0);
        recorder.onMouseDown(10, 10, MouseButton.LEFT);
        clock.advance(50);
        recorder.onMouseUp(10, 10, MouseButton.LEFT);
        clock.advance(200);
        recorder.onMouseMove(500, 40);
        clock.advance(100);
        recorder.onMouseDown(500, 40, MouseButton.LEFT);

        recorder.removeTrailingClick();

        assertEquals(2, recorder.events().size());
        assertEquals(2, recorder.recording().size());
        assertSame(echt, recorder.recording().get(0).thumbnail());
        assertNull(recorder.recording().get(1).thumbnail());
    }

    @Test
    void entferntNichtsWennZuletztEineTasteKam() {
        clock.set(0);
        echterKlickUndTaste();
        List<RawEvent> vorher = recorder.events();

        recorder.removeTrailingClick();

        assertEquals(vorher, recorder.events());
    }

    @Test
    void entferntNichtsWennZuletztGescrolltWurde() {
        clock.set(0);
        recorder.onMouseDown(10, 10, MouseButton.LEFT);
        clock.advance(50);
        recorder.onScroll(-3, false);
        List<RawEvent> vorher = recorder.events();

        recorder.removeTrailingClick();

        assertEquals(vorher, recorder.events());
    }

    @Test
    void entferntNichtsWennDerKlickAelterAlsZweiSekundenIst() {
        clock.set(0);
        recorder.onMouseDown(10, 10, MouseButton.LEFT);
        clock.advance(50);
        recorder.onMouseUp(10, 10, MouseButton.LEFT);
        clock.advance(Recorder.TRAILING_CLICK_MAX_AGE_MS + 1);
        List<RawEvent> vorher = recorder.events();

        recorder.removeTrailingClick();

        assertEquals(vorher, recorder.events());
    }

    @Test
    void zweiSekundenAlterKlickWirdNochEntfernt() {
        clock.set(0);
        recorder.onMouseDown(10, 10, MouseButton.LEFT);
        clock.advance(Recorder.TRAILING_CLICK_MAX_AGE_MS);

        recorder.removeTrailingClick();

        assertEquals(List.of(), recorder.events());
    }

    @Test
    void entferntNichtsBeiLoslassenEinerAnderenTaste() {
        clock.set(0);
        recorder.onMouseDown(10, 10, MouseButton.RIGHT);
        clock.advance(50);
        recorder.onMouseDown(20, 20, MouseButton.LEFT);
        clock.advance(50);
        recorder.onMouseUp(20, 20, MouseButton.RIGHT);
        List<RawEvent> vorher = recorder.events();

        recorder.removeTrailingClick();

        assertEquals(vorher, recorder.events());
    }

    @Test
    void entferntNichtsWennZwischenDrueckenUndLoslassenEineTasteLiegt() {
        clock.set(0);
        recorder.onMouseDown(10, 10, MouseButton.LEFT);
        clock.advance(50);
        recorder.onKeyDown("A", KeyLocation.STANDARD);
        clock.advance(50);
        recorder.onMouseUp(10, 10, MouseButton.LEFT);
        List<RawEvent> vorher = recorder.events();

        recorder.removeTrailingClick();

        assertEquals(vorher, recorder.events());
    }

    @Test
    void leereAufnahmeBleibtLeer() {
        recorder.removeTrailingClick();

        assertEquals(List.of(), recorder.events());
    }

    @Test
    void nurBewegungenOhneKlickBleibenErhalten() {
        clock.set(0);
        anfahrtZumKnopf();
        List<RawEvent> vorher = recorder.events();

        recorder.removeTrailingClick();

        assertEquals(vorher, recorder.events());
    }

    // --- Anfahrt nur ab Stillstand, Grenzen der Aufnahme (`docs/plan.md` §41) --------------

    /** Echte Bewegung bei t=0 und t=100, dann 800 ms Stillstand, Anfahrt ab t=900, Klick bei t=1100. */
    private List<RawEvent> echteBewegungStillstandUndStoppKlick() {
        clock.set(0);
        recorder.onMouseMove(100, 100);
        clock.advance(100);
        recorder.onMouseMove(200, 100);
        List<RawEvent> echt = recorder.events();
        clock.advance(800);
        recorder.onMouseMove(300, 70);
        clock.advance(100);
        recorder.onMouseMove(500, 40);
        clock.advance(100);
        return echt;
    }

    @Test
    void stoppPerKlickBehaeltBewegungVorDemLetztenStillstand() {
        List<RawEvent> echt = echteBewegungStillstandUndStoppKlick();
        recorder.onMouseDown(500, 40, MouseButton.LEFT);
        recorder.stop();

        recorder.removeTrailingClick();

        assertEquals(echt, recorder.events());
        assertEquals(900, recorder.endedAt());
    }

    @Test
    void verharrenAufDemKnopfStreichtTrotzdemDieAnfahrt() {
        List<RawEvent> echt = echteBewegungStillstandUndStoppKlick();
        clock.advance(1500);
        recorder.onMouseDown(500, 40, MouseButton.LEFT);

        recorder.removeTrailingClick();

        assertEquals(echt, recorder.events());
    }

    @Test
    void bewegungOhneStillstandFaelltMitDerAnfahrtWeg() {
        clock.set(0);
        recorder.onKeyDown("A", KeyLocation.STANDARD);
        clock.advance(100);
        List<RawEvent> vorher = recorder.events();
        anfahrtZumKnopf();
        recorder.onMouseDown(500, 40, MouseButton.LEFT);

        recorder.removeTrailingClick();

        assertEquals(vorher, recorder.events());
    }

    @Test
    void nurBewegungenSeitDemStartFallenMitDerAnfahrtWeg() {
        clock.set(0);
        anfahrtZumKnopf();
        recorder.onMouseDown(500, 40, MouseButton.LEFT);

        recorder.removeTrailingClick();

        assertEquals(List.of(), recorder.events());
        assertEquals(0, recorder.endedAt());
    }

    @Test
    void startIstDerZeitpunktDesAnlegensUndDesZuruecksetzens() {
        clock.set(1000);
        Recorder recorder = new Recorder(clock);
        assertEquals(1000, recorder.startedAt());

        clock.set(4000);
        recorder.reset();
        assertEquals(4000, recorder.startedAt());
    }

    @Test
    void endeIstDerStoppZeitpunkt() {
        clock.set(0);
        echterKlickUndTaste();
        clock.advance(2000);
        recorder.stop();
        long gestoppt = clock.millis();
        clock.advance(5000);

        recorder.removeTrailingClick(); // nichts zu entfernen

        assertEquals(gestoppt, recorder.endedAt());
    }

    @Test
    void endeOhneStoppIstJetzt() {
        clock.set(700);

        assertEquals(700, recorder.endedAt());
    }

    @Test
    void endeBeiKlickOhneAnfahrtIstDerKlick() {
        clock.set(0);
        echterKlickUndTaste();
        long klick = clock.millis();
        recorder.onMouseDown(500, 40, MouseButton.LEFT);
        clock.advance(80);
        recorder.stop();

        recorder.removeTrailingClick();

        assertEquals(klick, recorder.endedAt());
    }

    @Test
    void nachWeiterAufnehmenGiltWiederDerStoppZeitpunkt() {
        clock.set(0);
        echterKlickUndTaste();
        recorder.onMouseDown(500, 40, MouseButton.LEFT); // Verwerfen-Klick
        recorder.removeTrailingClick();
        clock.advance(3000);
        recorder.onKeyDown("B", KeyLocation.STANDARD); // weiter aufgenommen
        clock.advance(1000);
        recorder.stop();

        assertEquals(clock.millis(), recorder.endedAt());
    }

    @Test
    void zuruecksetzenVergisstStoppUndGestricheneAnfahrt() {
        clock.set(0);
        recorder.onMouseDown(500, 40, MouseButton.LEFT);
        recorder.removeTrailingClick();
        recorder.stop();
        clock.set(9000);

        recorder.reset();

        assertEquals(9000, recorder.endedAt());
    }

    // --- verwaistes Loslassen und Stummschaltung (`docs/plan.md` §28) ----------------------

    @Test
    void loslassenOhneAufgezeichnetesDrueckenWirdVerworfen() {
        recorder.onMouseUp(10, 10, MouseButton.LEFT);

        assertEquals(List.of(), recorder.events());
    }

    @Test
    void loslassenNachEntferntemKlickWirdVerworfen() {
        clock.set(0);
        recorder.onMouseDown(500, 40, MouseButton.LEFT);
        recorder.removeTrailingClick();
        clock.advance(80);

        recorder.onMouseUp(500, 40, MouseButton.LEFT);

        assertEquals(List.of(), recorder.events());
    }

    @Test
    void stummgeschalteterRecorderZeichnetNichtsAuf() {
        clock.set(0);
        recorder.setSuspended(true);

        recorder.onMouseMove(1, 1);
        recorder.onMouseDown(1, 1, MouseButton.LEFT);
        recorder.onMouseUp(1, 1, MouseButton.LEFT);
        recorder.onScroll(1, false);
        recorder.onKeyDown("A", KeyLocation.STANDARD);
        recorder.onKeyTyped('a');
        recorder.onKeyUp("A", KeyLocation.STANDARD);

        assertEquals(List.of(), recorder.events());
    }

    @Test
    void nachAufgehobenerStummschaltungWirdWeiterAufgezeichnet() {
        clock.set(0);
        recorder.setSuspended(true);
        recorder.onMouseDown(1, 1, MouseButton.LEFT); // Knopf der Rückfrage
        recorder.setSuspended(false);

        recorder.onMouseUp(1, 1, MouseButton.LEFT); // dessen Loslassen kommt nachgelaufen
        recorder.onKeyDown("B", KeyLocation.STANDARD);

        assertEquals(List.of(new RawEvent.KeyDownEvent(0, "B", KeyLocation.STANDARD)), recorder.events());
    }

    @Test
    void stummschaltungWaehrendDesScreenshotsVerwirftDenKlick() {
        Recorder[] holder = new Recorder[1];
        ScreenCapture capture = (x, y, w, h) -> {
            holder[0].setSuspended(true); // EDT öffnet die Rückfrage, während der Hook-Thread knipst
            return null;
        };
        holder[0] = new Recorder(clock, capture);

        holder[0].onMouseDown(1, 1, MouseButton.LEFT);
        holder[0].setSuspended(false);
        holder[0].onMouseUp(1, 1, MouseButton.LEFT);

        assertEquals(List.of(), holder[0].events());
    }
}
