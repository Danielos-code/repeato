package org.repeato.recorder;

import org.junit.jupiter.api.Test;
import org.repeato.element.ElementLevel;
import org.repeato.model.CoordinateMode;
import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;
import org.repeato.model.action.Action;
import org.repeato.model.action.ClickAction;
import org.repeato.model.action.ClickElementAction;
import org.repeato.model.action.DragAction;
import org.repeato.model.action.HotkeyAction;
import org.repeato.model.action.KeyDownAction;
import org.repeato.model.action.KeyPressAction;
import org.repeato.model.action.KeyUpAction;
import org.repeato.model.action.MouseDownAction;
import org.repeato.model.action.MouseUpAction;
import org.repeato.model.action.MoveAction;
import org.repeato.model.action.TypeTextAction;
import org.repeato.model.action.WaitAction;
import org.repeato.recorder.RawEvent.KeyDownEvent;
import org.repeato.recorder.RawEvent.KeyTypedEvent;
import org.repeato.recorder.RawEvent.KeyUpEvent;
import org.repeato.recorder.RawEvent.MouseDownEvent;
import org.repeato.recorder.RawEvent.MouseMoveEvent;
import org.repeato.recorder.RawEvent.MouseUpEvent;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Das Herzstück von S3 — reine Funktion gegen handgeschriebene {@link RawEvent}-Folgen (`docs/plan.md` §18). */
class CompactorTest {

    private static List<Action> compact(List<RawEvent> events) {
        return Compactor.compact(events, CoordinateMode.ABSOLUTE, List.of(), true);
    }

    private static KeyDownEvent kd(long t, String key) {
        return new KeyDownEvent(t, key, KeyLocation.STANDARD);
    }

    private static KeyUpEvent ku(long t, String key) {
        return new KeyUpEvent(t, key, KeyLocation.STANDARD);
    }

    private static KeyTypedEvent kt(long t, char c) {
        return new KeyTypedEvent(t, c);
    }

    // ------------------------------------------------------------------ Hotkeys

    @Test
    void faltetEinfacheHotkeyKombination() {
        List<Action> actions = compact(List.of(
                kd(0, "CTRL"), kd(10, "C"), ku(20, "C"), ku(30, "CTRL")));

        assertEquals(1, actions.size());
        HotkeyAction hotkey = assertInstanceOf(HotkeyAction.class, actions.get(0));
        assertEquals(List.of("CTRL", "C"), hotkey.keys);
    }

    /**
     * Manche Layouts/Treiber liefern zwischen KEY_DOWN und KEY_UP der abschließenden Taste noch
     * ein KEY_TYPED (z.B. wenn der Hotkey zufällig auch ein druckbares Zeichen erzeugt) — das
     * darf die Chord-Erkennung nicht stören.
     */
    @Test
    void faltetHotkeyTrotzTastaturereignisZwischenDownUndUp() {
        List<Action> actions = compact(List.of(
                kd(0, "CTRL"), kd(10, "C"), kt(15, 'c'), ku(20, "C"), ku(30, "CTRL")));

        assertEquals(1, actions.size());
        assertEquals(List.of("CTRL", "C"), ((HotkeyAction) actions.get(0)).keys);
    }

    /**
     * Zwei Tasten überlappen sich, ohne dass die erste vor der zweiten losgelassen wird
     * (schnelles Tippen/Rollover) — die erste Taste vervollständigt keinen Chord und muss als
     * rohes Ereignis erhalten bleiben statt als Hotkey verschluckt zu werden.
     */
    @Test
    void ueberlappendeTastenUnterGehaltenemModifierWerdenNichtAlsHotkeyGefaltet() {
        List<Action> actions = compact(List.of(
                kd(0, "CTRL"), kd(10, "A"), kd(20, "B"), ku(30, "A"), ku(40, "B"), ku(50, "CTRL")));

        assertTrue(actions.stream().noneMatch(HotkeyAction.class::isInstance),
                "unvollständig überlappende Tasten dürfen keinen Hotkey bilden");
        assertEquals(6, actions.size());
    }

    @Test
    void faltetMehrereHotkeysUnterEinemGehaltenenModifier() {
        List<Action> actions = compact(List.of(
                kd(0, "CTRL"),
                kd(10, "A"), ku(20, "A"),
                kd(30, "C"), ku(40, "C"),
                ku(50, "CTRL")));

        assertEquals(2, actions.size());
        assertEquals(List.of("CTRL", "A"), ((HotkeyAction) actions.get(0)).keys);
        assertEquals(List.of("CTRL", "C"), ((HotkeyAction) actions.get(1)).keys);
    }

    /**
     * SHIFT allein + Taste ist kein Hotkey, sondern ein Großbuchstabe (`docs/plan.md`
     * "TYPE_TEXT vs. KEY_PRESS") — sonst würde jedes großgeschriebene Wort beim Tippen
     * fälschlich als Tastenkombination aufgezeichnet.
     */
    @Test
    void grossbuchstabenWerdenAlsTypeTextErkanntNichtAlsHotkey() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(shiftCharPress(0, "A", 'A'));
        events.addAll(shiftCharPress(20, "B", 'B'));
        events.addAll(shiftCharPress(40, "C", 'C'));

        List<Action> actions = compact(events);

        assertEquals(1, actions.size());
        TypeTextAction type = assertInstanceOf(TypeTextAction.class, actions.get(0));
        assertEquals("ABC", type.text);
    }

    /**
     * AltGr allein + Taste (z.B. AltGr+Q = "@" auf DE-Layout) ist ebenfalls kein Hotkey —
     * dasselbe Argument wie bei SHIFT, nur für layoutabhängige Sonderzeichen.
     */
    @Test
    void altGrTasteWirdNichtAlsHotkeyGefaltet() {
        List<Action> actions = compact(List.of(
                kd(0, "ALT_GRAPH"), kd(2, "Q"), kt(4, '@'), ku(6, "Q"), ku(8, "ALT_GRAPH")));

        assertTrue(actions.stream().noneMatch(HotkeyAction.class::isInstance),
                "AltGr+Q darf nicht als Hotkey verdichtet werden");
    }

    /**
     * SHIFT bleibt Teil einer echten Kombination, solange zusätzlich ein Hotkey-Modifier
     * (CTRL/ALT/META) gehalten wird — nur das reine SHIFT+Taste-Muster ist Text.
     */
    @Test
    void faltetDreiTastenKombination() {
        List<Action> actions = compact(List.of(
                kd(0, "CTRL"), kd(10, "SHIFT"), kd(20, "ESCAPE"), ku(30, "ESCAPE"), ku(40, "SHIFT"), ku(50, "CTRL")));

        assertEquals(1, actions.size());
        assertEquals(List.of("CTRL", "SHIFT", "ESCAPE"), ((HotkeyAction) actions.get(0)).keys);
    }

    @Test
    void haeltEinzelneGehalteneTasteAlsKeyDownKeyUp() {
        List<Action> actions = compact(List.of(kd(0, "SHIFT"), ku(400, "SHIFT")));

        assertEquals(2, actions.size());
        assertInstanceOf(KeyDownAction.class, actions.get(0));
        assertInstanceOf(KeyUpAction.class, actions.get(1));
    }

    @Test
    void gehaltenerModifierUmschliesstKlickInRichtigerReihenfolgeOhneZuFalten() {
        // Strg gedrückt halten + klicken (Multi-Select) - kein Hotkey, weil zwischen
        // KEY_DOWN(CTRL) und KEY_UP(CTRL) keine weitere Taste liegt, nur ein Klick.
        List<RawEvent> events = new java.util.ArrayList<>();
        events.add(kd(0, "CTRL"));
        events.addAll(click(10, 20, 5, 5, MouseButton.LEFT));
        events.add(ku(30, "CTRL"));

        List<Action> actions = compact(events);

        assertEquals(3, actions.size());
        assertInstanceOf(KeyDownAction.class, actions.get(0));
        assertEquals("CTRL", ((KeyDownAction) actions.get(0)).key);
        assertInstanceOf(ClickAction.class, actions.get(1));
        assertInstanceOf(KeyUpAction.class, actions.get(2));
        assertEquals("CTRL", ((KeyUpAction) actions.get(2)).key);
        // Reihenfolge UND Delays müssen die echte Chronologie widerspiegeln, nicht die
        // (frühere, fehlerhafte) Reihenfolge "erst der Klick, dann Strg-Down/Up".
        assertEquals(0, actions.get(0).delay);
        assertEquals(10, actions.get(1).delay);
        assertEquals(10, actions.get(2).delay);
    }

    @Test
    void wandeltKurzenTastendruckInKeyPress() {
        List<Action> actions = compact(List.of(kd(0, "A"), ku(50, "A")));

        assertEquals(1, actions.size());
        assertInstanceOf(KeyPressAction.class, actions.get(0));
    }

    // --------------------------------------------------------------- Doppelklick

    private static List<RawEvent> click(long downT, long upT, int x, int y, MouseButton button) {
        return List.of(new MouseDownEvent(downT, x, y, button), new MouseUpEvent(upT, x, y, button));
    }

    @Test
    void erkenntDoppelklickAlsClickCountZwei() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(click(0, 10, 100, 100, MouseButton.LEFT));
        events.addAll(click(100, 110, 100, 100, MouseButton.LEFT));

        List<Action> actions = compact(events);

        assertEquals(1, actions.size());
        ClickAction click = assertInstanceOf(ClickAction.class, actions.get(0));
        assertEquals(2, click.count);
    }

    @Test
    void erkenntKeinenDoppelklickBeiZuGrosserDistanz() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(click(0, 10, 100, 100, MouseButton.LEFT));
        events.addAll(click(100, 110, 200, 100, MouseButton.LEFT));

        List<Action> actions = compact(events);

        assertEquals(2, actions.size());
        assertEquals(1, ((ClickAction) actions.get(0)).count);
        assertEquals(1, ((ClickAction) actions.get(1)).count);
    }

    @Test
    void erkenntKeinenDoppelklickBeiZuGrosserPause() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(click(0, 10, 100, 100, MouseButton.LEFT));
        events.addAll(click(1000, 1010, 100, 100, MouseButton.LEFT));

        List<Action> actions = compact(events);

        assertEquals(2, actions.size());
        assertEquals(1, ((ClickAction) actions.get(0)).count);
        assertEquals(1, ((ClickAction) actions.get(1)).count);
    }

    // -------------------------------------------------------------------- Drag

    @Test
    void faltetMausDownMoveUpZuDrag() {
        List<Action> actions = compact(List.of(
                new MouseDownEvent(0, 0, 0, MouseButton.LEFT),
                new MouseMoveEvent(10, 10, 0),
                new MouseMoveEvent(20, 20, 0),
                new MouseUpEvent(30, 30, 0, MouseButton.LEFT)));

        assertEquals(1, actions.size());
        DragAction drag = assertInstanceOf(DragAction.class, actions.get(0));
        assertEquals(0.0, drag.from[0]);
        assertEquals(0.0, drag.from[1]);
        assertEquals(30.0, drag.to[0]);
        assertEquals(0.0, drag.to[1]);
    }

    @Test
    void behandeltDragMitVernachlaessigbarerBewegungAlsClick() {
        List<Action> actions = compact(List.of(
                new MouseDownEvent(0, 100, 100, MouseButton.LEFT),
                new MouseMoveEvent(10, 101, 100),
                new MouseMoveEvent(20, 102, 100),
                new MouseUpEvent(30, 100, 100, MouseButton.LEFT)));

        assertEquals(1, actions.size());
        assertInstanceOf(ClickAction.class, actions.get(0));
    }

    @Test
    void notausgangBeiUnvollstaendigemMausDownOhneUp() {
        List<Action> actions = compact(List.of(new MouseDownEvent(0, 5, 5, MouseButton.LEFT)));

        assertEquals(1, actions.size());
        assertInstanceOf(MouseDownAction.class, actions.get(0));
    }

    /** Aufnahme startet während bereits gehaltener Maustaste — spiegelbildlicher Notausgang. */
    @Test
    void notausgangBeiUnvollstaendigemMausUpOhneDown() {
        List<Action> actions = compact(List.of(new MouseUpEvent(0, 5, 5, MouseButton.LEFT)));

        assertEquals(1, actions.size());
        MouseUpAction up = assertInstanceOf(MouseUpAction.class, actions.get(0));
        assertEquals(MouseButton.LEFT, up.button);
    }

    // ---------------------------------------------------------------- TYPE_TEXT

    private static List<RawEvent> charPress(long downT, long typedT, long upT, String key, char c) {
        return List.of(kd(downT, key), kt(typedT, c), ku(upT, key));
    }

    private static List<RawEvent> shiftCharPress(long start, String key, char c) {
        return List.of(kd(start, "SHIFT"), kd(start + 2, key), kt(start + 4, c),
                ku(start + 6, key), ku(start + 8, "SHIFT"));
    }

    @Test
    void verdichtetTypeTextAbDreiZeichen() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(charPress(0, 0, 10, "A", 'a'));
        events.addAll(charPress(20, 20, 30, "B", 'b'));
        events.addAll(charPress(40, 40, 50, "C", 'c'));

        List<Action> actions = compact(events);

        assertEquals(1, actions.size());
        TypeTextAction type = assertInstanceOf(TypeTextAction.class, actions.get(0));
        assertEquals("abc", type.text);
    }

    @Test
    void verdichtetNichtUnterDreiZeichen() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(charPress(0, 0, 10, "A", 'a'));
        events.addAll(charPress(20, 20, 30, "B", 'b'));

        List<Action> actions = compact(events);

        assertEquals(2, actions.size());
        assertInstanceOf(KeyPressAction.class, actions.get(0));
        assertInstanceOf(KeyPressAction.class, actions.get(1));
    }

    @Test
    void steuertastenUnterbrechenTypeTextVerdichtungBeiKurzenSegmenten() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(charPress(0, 0, 10, "A", 'a'));
        events.addAll(charPress(20, 20, 30, "B", 'b'));
        events.add(kd(40, "ENTER"));
        events.add(ku(50, "ENTER"));
        events.addAll(charPress(60, 60, 70, "C", 'c'));
        events.addAll(charPress(80, 80, 90, "D", 'd'));

        List<Action> actions = compact(events);

        assertEquals(5, actions.size());
        for (Action a : actions) {
            assertInstanceOf(KeyPressAction.class, a);
        }
        assertEquals("ENTER", ((KeyPressAction) actions.get(2)).key);
    }

    @Test
    void steuertasteBrichtZweiTypeTextBloeckeAuf() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(charPress(0, 0, 10, "A", 'a'));
        events.addAll(charPress(20, 20, 30, "B", 'b'));
        events.addAll(charPress(40, 40, 50, "C", 'c'));
        events.add(kd(60, "ENTER"));
        events.add(ku(70, "ENTER"));
        events.addAll(charPress(80, 80, 90, "D", 'd'));
        events.addAll(charPress(100, 100, 110, "E", 'e'));
        events.addAll(charPress(120, 120, 130, "F", 'f'));

        List<Action> actions = compact(events);

        assertEquals(3, actions.size());
        assertEquals("abc", ((TypeTextAction) actions.get(0)).text);
        assertInstanceOf(KeyPressAction.class, actions.get(1));
        assertEquals("def", ((TypeTextAction) actions.get(2)).text);
    }

    @Test
    void typeTextBrichtBeiBackspaceAb() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(charPress(0, 0, 10, "A", 'a'));
        events.addAll(charPress(20, 20, 30, "B", 'b'));
        events.addAll(charPress(40, 40, 50, "C", 'c'));
        events.add(kd(60, "BACKSPACE"));
        events.add(ku(70, "BACKSPACE"));
        events.addAll(charPress(80, 80, 90, "D", 'd'));
        events.addAll(charPress(100, 100, 110, "E", 'e'));

        List<Action> actions = compact(events);

        assertEquals(4, actions.size());
        assertEquals("abc", ((TypeTextAction) actions.get(0)).text);
        assertInstanceOf(KeyPressAction.class, actions.get(1));
        assertEquals("BACKSPACE", ((KeyPressAction) actions.get(1)).key);
        assertInstanceOf(KeyPressAction.class, actions.get(2));
        assertInstanceOf(KeyPressAction.class, actions.get(3));
    }

    @Test
    void typeTextBrichtBeiLangerPauseAb() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(charPress(0, 0, 10, "A", 'a'));
        events.addAll(charPress(20, 20, 30, "B", 'b'));
        events.addAll(charPress(40, 40, 50, "C", 'c'));
        events.addAll(charPress(2000, 2000, 2010, "D", 'd'));
        events.addAll(charPress(2020, 2020, 2030, "E", 'e'));
        events.addAll(charPress(2040, 2040, 2050, "F", 'f'));

        List<Action> actions = compact(events);

        assertEquals(2, actions.size());
        assertEquals("abc", ((TypeTextAction) actions.get(0)).text);
        assertEquals("def", ((TypeTextAction) actions.get(1)).text);
    }

    @Test
    void typeTextCompactionAusgeschaltetLaesstEinzelneTastenStehen() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(charPress(0, 0, 10, "A", 'a'));
        events.addAll(charPress(20, 20, 30, "B", 'b'));
        events.addAll(charPress(40, 40, 50, "C", 'c'));

        List<Action> actions = Compactor.compact(events, CoordinateMode.ABSOLUTE, List.of(), false);

        assertEquals(3, actions.size());
        for (Action a : actions) {
            assertInstanceOf(KeyPressAction.class, a);
        }
    }

    // ---------------------------------------------------------- Pfadvereinfachung

    @Test
    void vereinfachtMovePfadAggressiverAlsDrag() {
        List<RawEvent> moveEvents = List.of(
                new MouseMoveEvent(0, 0, 0),
                new MouseMoveEvent(10, 10, 2),
                new MouseMoveEvent(20, 20, 0),
                new MouseMoveEvent(30, 30, 2),
                new MouseMoveEvent(40, 40, 0));
        List<RawEvent> dragEvents = List.of(
                new MouseDownEvent(0, 0, 0, MouseButton.LEFT),
                new MouseMoveEvent(10, 10, 2),
                new MouseMoveEvent(20, 20, 0),
                new MouseMoveEvent(30, 30, 2),
                new MouseUpEvent(40, 40, 0, MouseButton.LEFT));

        MoveAction move = (MoveAction) compact(moveEvents).get(0);
        DragAction drag = (DragAction) compact(dragEvents).get(0);

        assertTrue(move.path.size() < drag.path.size(),
                "MOVE (eps 3px) muss die 2px-Abweichungen wegglätten, DRAG (eps 0.5px) nicht");
    }

    // ------------------------------------------------------------- Koordinaten & Delay

    @Test
    void rechnetKoordinatenInScreenRelativeUm() {
        List<ScreenInfo> screens = List.of(
                new ScreenInfo(0, true, 0, 0, 1920, 1080),
                new ScreenInfo(1, false, 1920, 0, 1920, 1080));
        List<RawEvent> events = click(0, 10, 1920 + 960, 540, MouseButton.LEFT); // Mitte des zweiten Bildschirms

        List<Action> actions = Compactor.compact(events, CoordinateMode.SCREEN_RELATIVE, screens, true);

        ClickAction click = (ClickAction) actions.get(0);
        assertEquals(1, click.screen);
        assertEquals(0.5, click.x, 0.001);
        assertEquals(0.5, click.y, 0.001);
    }

    @Test
    void berechnetDelaysAlsAbstandZwischenAktionen() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(click(1000, 1010, 5, 5, MouseButton.LEFT));
        events.add(new RawEvent.ScrollEvent(1200, -3, false));

        List<Action> actions = compact(events);

        assertEquals(0, actions.get(0).delay);
        assertEquals(190, actions.get(1).delay);
    }

    // ------------------------------------------------------------------ Screenshots (S7)

    private static BufferedImage image() {
        return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    }

    @Test
    void uebernimmtScreenshotDesMouseDownsInDieClickAction() {
        List<RawEvent> events = click(0, 10, 5, 5, MouseButton.LEFT);
        BufferedImage thumbnail = image();
        List<BufferedImage> thumbnails = Arrays.asList(thumbnail, null);

        List<Action> actions = compactWithThumbnails(events, thumbnails);

        ClickAction click = assertInstanceOf(ClickAction.class, actions.get(0));
        assertSame(thumbnail, click.capturedThumbnail);
    }

    @Test
    void uebernimmtScreenshotDesMouseDownsInDieDragAction() {
        List<RawEvent> events = List.of(
                new MouseDownEvent(0, 0, 0, MouseButton.LEFT),
                new MouseMoveEvent(10, 10, 0),
                new MouseMoveEvent(20, 20, 0),
                new MouseUpEvent(30, 30, 0, MouseButton.LEFT));
        BufferedImage thumbnail = image();
        List<BufferedImage> thumbnails = Arrays.asList(thumbnail, null, null, null);

        List<Action> actions = compactWithThumbnails(events, thumbnails);

        DragAction drag = assertInstanceOf(DragAction.class, actions.get(0));
        assertSame(thumbnail, drag.capturedThumbnail);
    }

    @Test
    void uebernimmtScreenshotDesMouseDownsOhnePassendesMouseUpAlsNotausgang() {
        List<RawEvent> events = List.of(new MouseDownEvent(0, 5, 5, MouseButton.LEFT));
        BufferedImage thumbnail = image();
        List<BufferedImage> thumbnails = Arrays.asList(thumbnail);

        List<Action> actions = compactWithThumbnails(events, thumbnails);

        MouseDownAction down = assertInstanceOf(MouseDownAction.class, actions.get(0));
        assertSame(thumbnail, down.capturedThumbnail);
    }

    @Test
    void behaeltBeiDoppelklickDenScreenshotDesErstenKlicks() {
        List<RawEvent> events = new java.util.ArrayList<>();
        events.addAll(click(0, 10, 100, 100, MouseButton.LEFT));
        events.addAll(click(100, 110, 100, 100, MouseButton.LEFT));
        BufferedImage firstThumbnail = image();
        BufferedImage secondThumbnail = image();
        List<BufferedImage> thumbnails = Arrays.asList(firstThumbnail, null, secondThumbnail, null);

        List<Action> actions = compactWithThumbnails(events, thumbnails);

        ClickAction click = assertInstanceOf(ClickAction.class, actions.get(0));
        assertEquals(2, click.count);
        assertSame(firstThumbnail, click.capturedThumbnail);
    }

    @Test
    void vierParameterUeberladungLiefertKeineScreenshots() {
        List<Action> actions = compact(click(0, 10, 5, 5, MouseButton.LEFT));

        assertNull(actions.get(0).capturedThumbnail);
    }

    private static List<Action> compactWithThumbnails(List<RawEvent> events, List<BufferedImage> thumbnails) {
        List<RecordedEvent> recording = new ArrayList<>();
        for (int i = 0; i < events.size(); i++) {
            recording.add(new RecordedEvent(events.get(i), thumbnails.get(i), null));
        }
        return Compactor.compactRecording(recording, CoordinateMode.ABSOLUTE, List.of(), true);
    }

    // ---------------------------------------------- Selektor → CLICK_ELEMENT (§36, S22)

    private static final List<ElementLevel> SELECTOR = List.of(
            new ElementLevel("application", "Firefox", null), new ElementLevel("push button", "OK", "b"));

    /** Hängt den Selektor an jedes {@code MOUSE_DOWN}. */
    private static List<Action> compactWithSelector(List<RawEvent> events) {
        List<RecordedEvent> recording = events.stream().map(e ->
                new RecordedEvent(e, null, e instanceof MouseDownEvent ? SELECTOR : null)).toList();
        return Compactor.compactRecording(recording, CoordinateMode.ABSOLUTE, List.of(), true);
    }

    @Test
    void linksklickMitSelektorWirdZuClickElement() {
        List<Action> actions = compactWithSelector(click(0, 10, 5, 6, MouseButton.LEFT));

        ClickElementAction click = assertInstanceOf(ClickElementAction.class, actions.get(0));
        assertEquals(SELECTOR, click.element);
        assertEquals(MouseButton.LEFT, click.button);
        assertEquals(1, click.count);
        assertEquals(5, click.x);
        assertEquals(6, click.y);
        assertNull(click.timeout);
    }

    @Test
    void rechtsUndDoppelklickBleibenGewoehnlicheKlicks() {
        assertEquals(ClickAction.class,
                compactWithSelector(click(0, 10, 5, 5, MouseButton.RIGHT)).get(0).getClass());

        List<RawEvent> twice = new ArrayList<>(click(0, 10, 5, 5, MouseButton.LEFT));
        twice.addAll(click(100, 110, 5, 5, MouseButton.LEFT));
        List<Action> actions = compactWithSelector(twice);
        assertEquals(1, actions.size());
        assertEquals(ClickAction.class, actions.get(0).getClass());
    }

    @Test
    void klickMitGehaltenerTasteBleibtGewoehnlicherKlick() {
        List<RawEvent> events = new ArrayList<>(List.of(kd(0, "CTRL")));
        events.addAll(click(10, 20, 5, 5, MouseButton.LEFT));
        events.add(ku(30, "CTRL"));
        events.addAll(click(1000, 1010, 50, 50, MouseButton.LEFT));

        List<Action> clicks = compactWithSelector(events).stream().filter(ClickAction.class::isInstance).toList();

        assertEquals(ClickAction.class, clicks.get(0).getClass());
        assertEquals(ClickElementAction.class, clicks.get(1).getClass());
    }

    // ----------------------------------------- Pausen am Anfang und Ende (§41, S27)

    /** Aufnahme von {@code startedAt} bis {@code endedAt}, ohne Beigaben. */
    private static List<Action> compactBetween(long startedAt, long endedAt, List<RawEvent> events) {
        List<RecordedEvent> recording = events.stream().map(e -> new RecordedEvent(e, null, null)).toList();
        return Compactor.compactRecording(recording, startedAt, endedAt, CoordinateMode.ABSOLUTE, List.of(), true);
    }

    @Test
    void pauseVorDemErstenSchrittWirdDessenDelay() {
        List<Action> actions = compactBetween(1000, 3010, click(3000, 3010, 5, 5, MouseButton.LEFT));

        assertEquals(1, actions.size());
        assertEquals(2000, actions.get(0).delay);
    }

    @Test
    void pauseNachDemLetztenSchrittWirdWaitAmEnde() {
        List<Action> actions = compactBetween(0, 5010, click(0, 10, 5, 5, MouseButton.LEFT));

        assertEquals(2, actions.size());
        WaitAction wait = assertInstanceOf(WaitAction.class, actions.get(1));
        assertEquals(5000, wait.delay);
    }

    @Test
    void ohnePauseAmEndeKeinWait() {
        List<Action> actions = compactBetween(0, 10, click(0, 10, 5, 5, MouseButton.LEFT));

        assertEquals(List.of(ClickAction.class), actions.stream().map(Object::getClass).toList());
    }

    @Test
    void pauseAmEndeZaehltAbDemLetztenPfadpunkt() {
        List<RawEvent> moves = List.of(new MouseMoveEvent(100, 0, 0), new MouseMoveEvent(200, 50, 0),
                new MouseMoveEvent(300, 100, 0));

        List<Action> actions = compactBetween(0, 1300, moves);

        assertInstanceOf(MoveAction.class, actions.get(0));
        assertEquals(100, actions.get(0).delay);
        assertEquals(1000, assertInstanceOf(WaitAction.class, actions.get(1)).delay);
    }

    @Test
    void ohneSchritteAuchKeinWait() {
        assertEquals(List.of(), compactBetween(0, 5000, List.of()));
    }

    @Test
    void ohneGrenzenBleibtEsBeiZeitenZwischenSchritten() {
        List<Action> actions = compact(click(3000, 3010, 5, 5, MouseButton.LEFT));

        assertEquals(1, actions.size());
        assertEquals(0, actions.get(0).delay);
    }
}
