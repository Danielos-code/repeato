package org.repeato.player;

import org.junit.jupiter.api.Test;
import org.repeato.element.ElementLevel;
import org.repeato.element.ElementTree;
import org.repeato.element.FakeElement;
import org.repeato.element.FakeElementTree;
import org.repeato.model.CoordinateMode;
import org.repeato.model.Macro;
import org.repeato.model.MouseButton;
import org.repeato.model.action.Action;
import org.repeato.model.action.ClickElementAction;
import org.repeato.model.action.KeyDownAction;
import org.repeato.model.action.MouseDownAction;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Entscheidungskette von {@code CLICK_ELEMENT} (`docs/plan.md` §36): auslösen per AT-SPI,
 * sonst auf die gespeicherten Koordinaten klicken und warnen.
 */
class PlayerClickElementTest {

    private static final List<String> COORDINATE_CLICK = List.of(
            "moveMouse(100,200)", "mouseDown(LEFT)", "mouseUp(LEFT)");

    private final RecordingInputSink sink = new RecordingInputSink();
    private final FakeTimeSource time = new FakeTimeSource();

    private final FakeElement button = new FakeElement("push button", "OK").actions("focus", "press");
    private final FakeElement app = new FakeElement("application", "App").add(
            new FakeElement("frame", "Fenster").add(button));

    private static Macro macro(Action... actions) {
        Macro m = new Macro();
        m.formatVersion = 1;
        m.coordinateMode = CoordinateMode.ABSOLUTE;
        m.recordedScreens = List.of();
        m.actions = List.of(actions);
        return m;
    }

    private static ClickElementAction clickOk() {
        ClickElementAction a = new ClickElementAction();
        a.x = 100;
        a.y = 200;
        a.button = MouseButton.LEFT;
        a.count = 1;
        a.element = List.of(new ElementLevel("application", "App", null),
                new ElementLevel("push button", "OK", null));
        return a;
    }

    private PlaybackResult play(ElementTree tree, PlaybackOptions options, Action... actions) {
        return new Player(sink, time, MacroResolver.NONE, tree).play(macro(actions), options);
    }

    private PlaybackResult play(ElementTree tree, Action... actions) {
        return play(tree, PlaybackOptions.defaults(), actions);
    }

    @Test
    void loestGefundenesElementPerAktionAusOhneMaus() {
        PlaybackResult result = play(new FakeElementTree(app), clickOk());

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(1, result.actionsExecuted());
        assertEquals(List.of(1), button.performed, "klickartige Aktion „press“ hat Index 1");
        assertEquals(List.of(), sink.calls);
        assertEquals(List.of(), result.warnings());
        assertEquals(List.of(), time.sleeps);
    }

    @Test
    void wartetBisDasElementErscheint() {
        FakeElementTree tree = new FakeElementTree(app).emptyFor(2);

        PlaybackResult result = play(tree, clickOk());

        assertEquals(List.of(1), button.performed);
        assertEquals(3, tree.queries);
        assertEquals(List.of(250L, 250L), time.sleeps);
        assertEquals(List.of(), result.warnings());
    }

    @Test
    void nichtGefundenNachTimeoutKlicktAufKoordinaten() {
        ClickElementAction click = clickOk();
        click.timeout = 600;
        FakeElementTree tree = new FakeElementTree(new FakeElement("application", "Andere"));

        PlaybackResult result = play(tree, click);

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(List.of(250L, 250L, 100L), time.sleeps, "Pausen summieren sich genau auf den Timeout");
        assertEquals(4, tree.queries);
        assertEquals(COORDINATE_CLICK, sink.calls);
        assertEquals(1, result.warnings().size());
        assertTrue(result.warnings().get(0).contains("push button „OK“ (App)"), result.warnings().get(0));
        assertTrue(result.warnings().get(0).contains("nicht gefunden"), result.warnings().get(0));
    }

    @Test
    void standardTimeoutDreiSekunden() {
        play(new FakeElementTree(), clickOk());

        assertEquals(ClickElementAction.DEFAULT_TIMEOUT_MS, time.sleeps.stream().mapToLong(Long::longValue).sum());
        assertEquals(COORDINATE_CLICK, sink.calls);
    }

    @Test
    void timeoutNullFragtGenauEinmal() {
        ClickElementAction click = clickOk();
        click.timeout = 0;
        FakeElementTree tree = new FakeElementTree();

        play(tree, click);

        assertEquals(1, tree.queries);
        assertEquals(List.of(), time.sleeps);
        assertEquals(COORDINATE_CLICK, sink.calls);
    }

    @Test
    void ohneBusSofortAufKoordinaten() {
        FakeElementTree tree = new FakeElementTree(app).unavailable();

        PlaybackResult result = play(tree, clickOk());

        assertEquals(0, tree.queries);
        assertEquals(List.of(), button.performed);
        assertEquals(COORDINATE_CLICK, sink.calls);
        assertTrue(result.warnings().get(0).contains("nicht verfügbar"), result.warnings().get(0));
    }

    @Test
    void ohneBusAuchMitNoneImplementierung() {
        PlaybackResult result = new Player(sink, time).play(macro(clickOk()), PlaybackOptions.defaults());

        assertEquals(COORDINATE_CLICK, sink.calls);
        assertEquals(1, result.warnings().size());
    }

    @Test
    void ausgeschalteteBarrierefreiheitWirdInDerWarnungErwaehnt() {
        ClickElementAction click = clickOk();
        click.timeout = 0;

        PlaybackResult result = play(new FakeElementTree().accessibilityDisabled(), click);

        assertTrue(result.warnings().get(0).contains("Barrierefreiheit"), result.warnings().get(0));
    }

    @Test
    void rechtsklickNieAlsAktion() {
        ClickElementAction click = clickOk();
        click.button = MouseButton.RIGHT;
        FakeElementTree tree = new FakeElementTree(app);

        PlaybackResult result = play(tree, click);

        assertEquals(0, tree.queries, "gar nicht erst suchen");
        assertEquals(List.of("moveMouse(100,200)", "mouseDown(RIGHT)", "mouseUp(RIGHT)"), sink.calls);
        assertTrue(result.warnings().get(0).contains("Rechtsklick")
                || result.warnings().get(0).contains("Maustaste"), result.warnings().get(0));
    }

    @Test
    void doppelklickNieAlsAktion() {
        ClickElementAction click = clickOk();
        click.count = 2;

        PlaybackResult result = play(new FakeElementTree(app), click);

        assertEquals(List.of(), button.performed);
        assertEquals(List.of("moveMouse(100,200)", "mouseDown(LEFT)", "mouseUp(LEFT)",
                "mouseDown(LEFT)", "mouseUp(LEFT)"), sink.calls);
        assertTrue(result.warnings().get(0).contains("Doppelklick"), result.warnings().get(0));
    }

    @Test
    void gehalteneTasteErzwingtKoordinaten() {
        // Strg+Klick ginge beim Auslösen per Aktion verloren
        KeyDownAction ctrl = new KeyDownAction();
        ctrl.key = "CTRL";

        PlaybackResult result = play(new FakeElementTree(app), ctrl, clickOk());

        assertEquals(List.of(), button.performed);
        assertTrue(sink.calls.containsAll(COORDINATE_CLICK), sink.calls.toString());
        assertTrue(result.warnings().get(0).contains("gedrückt"), result.warnings().get(0));
    }

    @Test
    void elementOhneAktionKlicktAufKoordinaten() {
        FakeElement label = new FakeElement("label", "OK");
        FakeElement other = new FakeElement("application", "App").add(label);
        ClickElementAction click = clickOk();
        click.element = List.of(new ElementLevel("application", "App", null),
                new ElementLevel("label", "OK", null));

        PlaybackResult result = play(new FakeElementTree(other), click);

        assertEquals(COORDINATE_CLICK, sink.calls);
        assertEquals(List.of(), time.sleeps, "gefunden — kein erneutes Suchen");
        assertTrue(result.warnings().get(0).contains("keine Aktion"), result.warnings().get(0));
    }

    @Test
    void abgelehnteAktionKlicktAufKoordinaten() {
        button.actionFails();

        PlaybackResult result = play(new FakeElementTree(app), clickOk());

        assertEquals(List.of(1), button.performed);
        assertEquals(COORDINATE_CLICK, sink.calls);
        assertTrue(result.warnings().get(0).contains("abgelehnt"), result.warnings().get(0));
    }

    @Test
    void leererSelektorKlicktAufKoordinaten() {
        ClickElementAction click = clickOk();
        click.element = null;
        FakeElementTree tree = new FakeElementTree(app);

        PlaybackResult result = play(tree, click);

        assertEquals(0, tree.queries);
        assertEquals(COORDINATE_CLICK, sink.calls);
        assertEquals(1, result.warnings().size());
    }

    @Test
    void fehlerBeimAbfragenZaehltAlsNichtGefunden() {
        ClickElementAction click = clickOk();
        click.timeout = 0;

        PlaybackResult result = play(new FakeElementTree(app).failing(new IllegalStateException("Bus weg")), click);

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(COORDINATE_CLICK, sink.calls);
    }

    @Test
    void fehlerBeimAusloesenKlicktAufKoordinaten() {
        FakeElement exploding = new FakeElement("push button", "OK") {
            @Override
            public boolean doAction(int index) {
                throw new IllegalStateException("Element verschwunden");
            }
        }.actions("press");
        FakeElement other = new FakeElement("application", "App").add(exploding);

        PlaybackResult result = play(new FakeElementTree(other), clickOk());

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(COORDINATE_CLICK, sink.calls);
        assertEquals(1, result.warnings().size());
    }

    @Test
    void dryRunSuchtAberLoestNichtAus() {
        PlaybackOptions dry = new PlaybackOptions(true, 15, 1.0, false, 1, 500, 0);

        PlaybackResult result = play(new FakeElementTree(app), dry, clickOk());

        assertEquals(List.of(), button.performed);
        assertEquals(List.of(), sink.calls);
        assertEquals(List.of("CLICK_ELEMENT push button „OK“ (App)"), result.log());
    }

    @Test
    void dryRunRueckfallProtokolliertKoordinatenklick() {
        ClickElementAction click = clickOk();
        click.timeout = 0;
        PlaybackOptions dry = new PlaybackOptions(true, 15, 1.0, false, 1, 500, 0);

        PlaybackResult result = play(new FakeElementTree(), dry, click);

        assertEquals(List.of("MOVE 100,200", "MOUSE_DOWN LEFT", "MOUSE_UP LEFT"), result.log());
        assertEquals(1, result.warnings().size());
    }

    @Test
    void notAusWaehrendDerSucheBrichtAbOhneKlick() {
        time.interruptAtCall(1, null);

        PlaybackResult result = play(new FakeElementTree(), clickOk());

        assertEquals(PlaybackStatus.ABORTED, result.status());
        assertEquals(List.of(), sink.calls);
    }

    @Test
    void mehrereTrefferNaechsterZuDenKoordinaten() {
        FakeElement left = new FakeElement("push button", "OK").bounds(0, 0, 20, 20).actions("press");
        FakeElement right = new FakeElement("push button", "OK").bounds(90, 190, 20, 20).actions("press");
        FakeElement twoButtons = new FakeElement("application", "App").add(left, right);

        play(new FakeElementTree(twoButtons), clickOk());

        assertEquals(List.of(), left.performed);
        assertEquals(List.of(0), right.performed);
    }

    @Test
    void leereSelektorlisteKlicktAufKoordinaten() {
        ClickElementAction click = clickOk();
        click.element = List.of();
        FakeElementTree tree = new FakeElementTree(app);

        PlaybackResult result = play(tree, click);

        assertEquals(0, tree.queries);
        assertEquals(COORDINATE_CLICK, sink.calls);
        assertTrue(result.warnings().get(0).contains("kein Selektor"), result.warnings().get(0));
    }

    @Test
    void gehalteneMaustasteErzwingtKoordinaten() {
        MouseDownAction down = new MouseDownAction();
        down.x = 1;
        down.y = 1;
        down.button = MouseButton.MIDDLE;

        PlaybackResult result = play(new FakeElementTree(app), down, clickOk());

        assertEquals(List.of(), button.performed);
        assertTrue(result.warnings().get(0).contains("gedrückt"), result.warnings().get(0));
    }

    @Test
    void fehlerBeimAbfragenDerAktionenKlicktAufKoordinaten() {
        FakeElement broken = new FakeElement("push button", "OK") {
            @Override
            public List<String> actions() {
                throw new IllegalStateException("weg");
            }
        };
        FakeElement other = new FakeElement("application", "App").add(broken);

        PlaybackResult result = play(new FakeElementTree(other), clickOk());

        assertEquals(COORDINATE_CLICK, sink.calls);
        assertTrue(result.warnings().get(0).contains("nicht abfragbar"), result.warnings().get(0));
    }

    @Test
    void unbekannterBarrierefreiheitsStatusOhneHinweis() {
        ClickElementAction click = clickOk();
        click.timeout = 0;
        FakeElementTree tree = new FakeElementTree() {
            @Override
            public boolean isAccessibilityEnabled() {
                throw new IllegalStateException("Status nicht lesbar");
            }
        };

        PlaybackResult result = play(tree, click);

        assertTrue(result.warnings().get(0).contains("nicht gefunden"), result.warnings().get(0));
        assertTrue(!result.warnings().get(0).contains("Barrierefreiheit"), result.warnings().get(0));
    }
}
