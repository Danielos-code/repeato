package org.repeato.recorder;

import org.junit.jupiter.api.Test;
import org.repeato.element.ElementLevel;
import org.repeato.element.FakeElement;
import org.repeato.element.FakeElementTree;
import org.repeato.model.MouseButton;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Elementsuche im Hintergrund mit Zeitbudget (`docs/plan.md` §36, S22). */
class BackgroundElementProbeTest {

    private final FakeClock clock = new FakeClock();
    private final List<Runnable> queued = new ArrayList<>();
    private final FakeElementTree tree = new FakeElementTree(new FakeElement("application", "Firefox")
            .add(new FakeElement("frame", "F").bounds(10, 10, 500, 500).active()
                    .add(new FakeElement("push button", "OK").bounds(100, 100, 50, 20).actions("press"))));
    private final BackgroundElementProbe probe = new BackgroundElementProbe(tree, queued::add, clock);

    private void runQueued() {
        queued.forEach(Runnable::run);
        queued.clear();
    }

    @Test
    void suchtErstImHintergrundUndLiefertDenSelektor() {
        ElementProbe.Pending pending = probe.start(110, 110);
        assertEquals(0, tree.queries);

        runQueued();

        assertEquals(List.of(new ElementLevel("application", "Firefox", null),
                new ElementLevel("push button", "OK", null)), pending.await());
    }

    @Test
    void nichtsGefundenLiefertNull() {
        ElementProbe.Pending pending = probe.start(400, 400);
        runQueued();

        assertNull(pending.await());
    }

    @Test
    void zuSpaetBegonneneSucheFragtDenBusNichtMehr() {
        ElementProbe.Pending pending = probe.start(110, 110);
        clock.advance(BackgroundElementProbe.BUDGET_MS);
        runQueued();

        assertNull(pending.await());
        assertEquals(0, tree.queries);
    }

    @Test
    void wartetNichtUeberDasBudgetHinaus() {
        ElementProbe.Pending pending = probe.start(110, 110);
        clock.advance(BackgroundElementProbe.BUDGET_MS + 1);

        assertNull(pending.await());
    }

    @Test
    void fehlerDerSucheLiefertNull() {
        tree.failing(new IllegalStateException("Bus weg"));
        ElementProbe.Pending pending = probe.start(110, 110);
        runQueued();

        assertNull(pending.await());
    }

    @Test
    void unterbrochenesWartenLiefertNullUndBehaeltDasSignal() {
        ElementProbe.Pending pending = probe.start(110, 110);
        Thread.currentThread().interrupt();

        assertNull(pending.await());
        assertTrue(Thread.interrupted());
    }

    @Test
    void recorderSuchtNurBeiLinksklickUndHaengtDasErgebnisAnDasEreignis() {
        Recorder recorder = new Recorder(clock, ScreenCapture.NONE, RecorderConfig.defaults(), probe);
        recorder.onMouseDown(110, 110, MouseButton.RIGHT);
        recorder.onMouseUp(110, 110, MouseButton.RIGHT);
        assertTrue(queued.isEmpty());

        recorder.onMouseDown(110, 110, MouseButton.LEFT);
        recorder.onMouseUp(110, 110, MouseButton.LEFT);
        runQueued();

        List<RecordedEvent> recording = recorder.recording();
        assertEquals(4, recording.size());
        assertNull(recording.get(0).selector());
        assertEquals("OK", recording.get(2).selector().get(1).name());
        assertNull(recording.get(3).selector());
    }

    @Test
    void stummgeschalteterRecorderSuchtNicht() {
        Recorder recorder = new Recorder(clock, ScreenCapture.NONE, RecorderConfig.defaults(), probe);
        recorder.setSuspended(true);
        recorder.onMouseDown(110, 110, MouseButton.LEFT);

        assertTrue(queued.isEmpty());
    }

    @Test
    void laufendeSucheBrichtAmEndeDesBudgetsAb() {
        FakeElementTree slow = new FakeElementTree(new FakeElement("application", "Firefox")
                .add(new FakeElement("frame", "F").bounds(10, 10, 500, 500).active())) {
            @Override
            public List<org.repeato.element.Element> applications() {
                clock.advance(BackgroundElementProbe.BUDGET_MS);
                return super.applications();
            }
        };
        ElementProbe.Pending pending = new BackgroundElementProbe(slow, Runnable::run, clock).start(110, 110);

        assertNull(pending.await());
        assertEquals(1, slow.queries);
    }
}
