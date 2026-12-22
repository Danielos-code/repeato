package org.repeato.player;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.Test;
import org.repeato.LogCapture;
import org.repeato.model.CoordinateMode;
import org.repeato.model.KeyLocation;
import org.repeato.model.Macro;
import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;
import org.repeato.model.action.Action;
import org.repeato.model.action.ClickAction;
import org.repeato.model.action.DragAction;
import org.repeato.model.action.HotkeyAction;
import org.repeato.model.action.KeyDownAction;
import org.repeato.model.action.KeyPressAction;
import org.repeato.model.action.KeyUpAction;
import org.repeato.model.action.MouseDownAction;
import org.repeato.model.action.MouseUpAction;
import org.repeato.model.action.MoveAction;
import org.repeato.model.action.ScrollAction;
import org.repeato.model.action.TypeTextAction;
import org.repeato.model.action.WaitAction;
import org.repeato.model.action.RunMacroAction;

import java.awt.event.KeyEvent;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Player-Kern gegen die {@link RecordingInputSink}-Attrappe und {@link FakeTimeSource}
 * (`docs/plan.md` §18, `docs/PROGRESS.md` S2).
 */
class PlayerTest {

    private final RecordingInputSink sink = new RecordingInputSink();
    private final FakeTimeSource time = new FakeTimeSource();
    private final Player player = new Player(sink, time);

    private static Macro macro(CoordinateMode mode, Action... actions) {
        Macro m = new Macro();
        m.formatVersion = 1;
        m.coordinateMode = mode;
        m.recordedScreens = List.of();
        m.actions = List.of(actions);
        return m;
    }

    @Test
    void fuehrtKlickAusUndSpringtVorherAnDiePosition() {
        ClickAction click = new ClickAction();
        click.delay = 0;
        click.screen = 0;
        click.x = 100;
        click.y = 200;
        click.button = MouseButton.LEFT;
        click.count = 1;

        Macro m = macro(CoordinateMode.ABSOLUTE, click);
        PlaybackResult result = player.play(m, PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(1, result.actionsExecuted());
        assertEquals(List.of(
                "moveMouse(100,200)",
                "mouseDown(LEFT)",
                "mouseUp(LEFT)"
        ), sink.calls);
    }

    @Test
    void doppelklickPresstUndLoestZweimal() {
        ClickAction click = new ClickAction();
        click.screen = 0;
        click.x = 10;
        click.y = 10;
        click.button = MouseButton.LEFT;
        click.count = 2;

        PlaybackResult result = player.play(macro(CoordinateMode.ABSOLUTE, click), PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(List.of(
                "moveMouse(10,10)",
                "mouseDown(LEFT)", "mouseUp(LEFT)",
                "mouseDown(LEFT)", "mouseUp(LEFT)"
        ), sink.calls);
    }

    @Test
    void wartetDasDelayJederAktionAb() {
        WaitAction w1 = new WaitAction();
        w1.delay = 250;
        ScrollAction w2 = new ScrollAction();
        w2.delay = 60;
        w2.amount = -3;

        player.play(macro(CoordinateMode.ABSOLUTE, w1, w2), PlaybackOptions.defaults());

        assertEquals(List.of(250L, 60L), time.sleeps);
    }

    @Test
    void ueberspringtSleepBeiDelayNull() {
        WaitAction w = new WaitAction();
        w.delay = 0;

        player.play(macro(CoordinateMode.ABSOLUTE, w), PlaybackOptions.defaults());

        assertTrue(time.sleeps.isEmpty());
    }

    @Test
    void springtVorDerErstenAktionHartAnDenStartpunktDesErstenPfades() {
        MoveAction move = new MoveAction();
        move.delay = 0;
        move.duration = 300;
        move.screen = 0;
        move.path = List.of(new double[]{10, 10}, new double[]{20, 20}, new double[]{30, 30});

        player.play(macro(CoordinateMode.ABSOLUTE, move), PlaybackOptions.defaults());

        // erster Aufruf ist der harte Sprung, danach läuft MOVE selbst durch den ganzen Pfad
        assertEquals("moveMouse(10,10)", sink.calls.get(0));
        assertEquals(List.of(
                "moveMouse(10,10)",
                "moveMouse(10,10)", "moveMouse(20,20)", "moveMouse(30,30)"
        ), sink.calls);
    }

    @Test
    void interpoliertPfadGleichmaessigUeberDuration() {
        WaitAction noJump = new WaitAction();
        noJump.delay = 0;

        MoveAction move = new MoveAction();
        move.delay = 0;
        move.duration = 300;
        move.screen = 0;
        move.path = List.of(new double[]{0, 0}, new double[]{10, 0}, new double[]{20, 0}, new double[]{30, 0});

        player.play(macro(CoordinateMode.ABSOLUTE, noJump, move), PlaybackOptions.defaults());

        assertEquals(List.of(100L, 100L, 100L), time.sleeps);
        assertEquals(List.of("moveMouse(0,0)", "moveMouse(10,0)", "moveMouse(20,0)", "moveMouse(30,0)"), sink.calls);
    }

    @Test
    void dragPresstNachErstemPunktUndLoestNachLetztem() {
        WaitAction noJump = new WaitAction();
        noJump.delay = 0;

        DragAction drag = new DragAction();
        drag.delay = 0;
        drag.duration = 200;
        drag.screen = 0;
        drag.button = MouseButton.LEFT;
        drag.from = new double[]{0, 0};
        drag.to = new double[]{20, 0};
        drag.path = List.of(new double[]{0, 0}, new double[]{10, 0}, new double[]{20, 0});

        player.play(macro(CoordinateMode.ABSOLUTE, noJump, drag), PlaybackOptions.defaults());

        assertEquals(List.of(
                "moveMouse(0,0)", "mouseDown(LEFT)",
                "moveMouse(10,0)", "moveMouse(20,0)",
                "mouseUp(LEFT)"
        ), sink.calls);
    }

    @Test
    void dragOhnePfadFaelltAufFromUndToZurueck() {
        WaitAction noJump = new WaitAction();
        noJump.delay = 0;

        DragAction drag = new DragAction();
        drag.duration = 100;
        drag.screen = 0;
        drag.button = MouseButton.RIGHT;
        drag.from = new double[]{5, 5};
        drag.to = new double[]{50, 50};

        player.play(macro(CoordinateMode.ABSOLUTE, noJump, drag), PlaybackOptions.defaults());

        assertEquals(List.of(
                "moveMouse(5,5)", "mouseDown(RIGHT)",
                "moveMouse(50,50)",
                "mouseUp(RIGHT)"
        ), sink.calls);
    }

    @Test
    void hotkeyPresstInReihenfolgeUndLoestInUmgekehrterReihenfolge() {
        HotkeyAction hotkey = new HotkeyAction();
        hotkey.keys = List.of("CTRL", "C");

        player.play(macro(CoordinateMode.ABSOLUTE, hotkey), PlaybackOptions.defaults());

        assertEquals(List.of(
                "keyDown(" + KeyEvent.VK_CONTROL + ")",
                "keyDown(" + KeyEvent.VK_C + ")",
                "keyUp(" + KeyEvent.VK_C + ")",
                "keyUp(" + KeyEvent.VK_CONTROL + ")"
        ), sink.calls);
    }

    @Test
    void keyPressDruecktUndLoestSofort() {
        KeyPressAction press = new KeyPressAction();
        press.key = "ENTER";

        player.play(macro(CoordinateMode.ABSOLUTE, press), PlaybackOptions.defaults());

        assertEquals(List.of(
                "keyDown(" + KeyEvent.VK_ENTER + ")",
                "keyUp(" + KeyEvent.VK_ENTER + ")"
        ), sink.calls);
    }

    @Test
    void typeTextTipptAsciiZeichenweiseMitShiftKlammerung() {
        TypeTextAction type = new TypeTextAction();
        type.delay = 0;
        type.text = "Ab1";
        type.charInterval = 15;

        player.play(macro(CoordinateMode.ABSOLUTE, type), PlaybackOptions.defaults());

        assertEquals(List.of(
                "keyDown(" + KeyEvent.VK_SHIFT + ")", "keyDown(" + KeyEvent.VK_A + ")",
                "keyUp(" + KeyEvent.VK_A + ")", "keyUp(" + KeyEvent.VK_SHIFT + ")",
                "keyDown(" + KeyEvent.VK_B + ")", "keyUp(" + KeyEvent.VK_B + ")",
                "keyDown(" + KeyEvent.VK_1 + ")", "keyUp(" + KeyEvent.VK_1 + ")"
        ), sink.calls);
        assertEquals(List.of(15L, 15L), time.sleeps);
    }

    @Test
    void typeTextFaelltBeiUmlautAufZwischenablageZurueckUndStelltSieWiederHer() {
        sink.clipboard("vorher");
        TypeTextAction type = new TypeTextAction();
        type.text = "ä";

        player.play(macro(CoordinateMode.ABSOLUTE, type), PlaybackOptions.defaults());

        assertEquals(List.of(
                "getClipboardText()",
                "setClipboardText(ä)",
                "keyDown(" + KeyEvent.VK_CONTROL + ")",
                "keyDown(" + KeyEvent.VK_V + ")",
                "keyUp(" + KeyEvent.VK_V + ")",
                "keyUp(" + KeyEvent.VK_CONTROL + ")",
                "setClipboardText(vorher)"
        ), sink.calls);
    }

    @Test
    void raeumtOffenGelasseneTasteUndMaustasteAmEndeAuf() {
        KeyDownAction ctrlDown = new KeyDownAction();
        ctrlDown.key = "CTRL";
        MouseDownAction mouseDown = new MouseDownAction();
        mouseDown.screen = 0;
        mouseDown.x = 1;
        mouseDown.y = 1;
        mouseDown.button = MouseButton.MIDDLE;

        PlaybackResult result = player.play(macro(CoordinateMode.ABSOLUTE, ctrlDown, mouseDown), PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(List.of(
                "keyDown(" + KeyEvent.VK_CONTROL + ")",
                "moveMouse(1,1)",
                "mouseDown(MIDDLE)"
        ), sink.calls.subList(0, 3));
        // Reihenfolge zwischen Tasten- und Maustasten-Cleanup ist nicht spezifiziert —
        // beide müssen nur am Ende passiert sein.
        assertEquals(5, sink.calls.size());
        assertTrue(sink.calls.subList(3, 5).contains("keyUp(" + KeyEvent.VK_CONTROL + ")"));
        assertTrue(sink.calls.subList(3, 5).contains("mouseUp(MIDDLE)"));
    }

    @Test
    void keyUpOhneVorherigesKeyDownWirdEinfachDurchgereicht() {
        KeyUpAction up = new KeyUpAction();
        up.key = "SHIFT";
        up.location = KeyLocation.STANDARD;

        PlaybackResult result = player.play(macro(CoordinateMode.ABSOLUTE, up), PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(List.of("keyUp(" + KeyEvent.VK_SHIFT + ")"), sink.calls);
    }

    @Test
    void brichtBeiRequestStopSofortAbUndRaeumtAuf() {
        KeyDownAction ctrlDown = new KeyDownAction();
        ctrlDown.key = "CTRL";
        WaitAction longWait = new WaitAction();
        longWait.delay = 30_000;
        KeyPressAction shouldNeverRun = new KeyPressAction();
        shouldNeverRun.key = "A";

        // der erste sleep()-Aufruf ist die lange WAIT-Aktion (KEY_DOWN hat delay=0, kein
        // sleep); requestStop() simuliert den Not-Aus, der interrupt() aus dieser
        // Wartezeit weckt (`docs/plan.md` §9)
        time.interruptAtCall(1, player::requestStop);

        PlaybackResult result = player.play(
                macro(CoordinateMode.ABSOLUTE, ctrlDown, longWait, shouldNeverRun), PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.ABORTED, result.status());
        assertEquals(1, result.actionsExecuted());
        assertEquals(List.of(
                "keyDown(" + KeyEvent.VK_CONTROL + ")",
                "keyUp(" + KeyEvent.VK_CONTROL + ")"
        ), sink.calls);
    }

    @Test
    void exceptionAusDerSenkeFuehrtZuStatusErrorUndRaeumtTrotzdemAuf() {
        KeyDownAction ctrlDown = new KeyDownAction();
        ctrlDown.key = "CTRL";
        ClickAction click = new ClickAction();
        click.screen = 0;
        click.x = 1;
        click.y = 1;
        click.button = MouseButton.LEFT;

        // Aufruf 2 ist der erste moveMouse() der CLICK-Aktion
        sink.throwOnCall(2, new RuntimeException("Robot kaputt"));

        PlaybackResult result = player.play(macro(CoordinateMode.ABSOLUTE, ctrlDown, click), PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.ERROR, result.status());
        assertEquals("Robot kaputt", result.errorMessage());
        assertEquals(1, result.actionsExecuted());
        assertTrue(sink.calls.contains("keyUp(" + KeyEvent.VK_CONTROL + ")"), "Cleanup muss trotz Exception laufen");
    }

    // --- Fehler im Log mit Stacktrace (`docs/plan.md` §43, KI-6) ---------------------------

    @Test
    void fehlerDerSenkeLandetMitStacktraceImLog() {
        sink.throwOnCall(1, new RuntimeException("Robot kaputt"));

        try (LogCapture logs = LogCapture.of(Player.class)) {
            player.play(macro(CoordinateMode.ABSOLUTE, absoluteClick(1, 1)), PlaybackOptions.defaults());

            ILoggingEvent error = singleError(logs);
            assertTrue(error.getFormattedMessage().contains("Robot kaputt"), error.getFormattedMessage());
            assertNotNull(error.getThrowableProxy(), "Stacktrace muss im Log stehen");
            assertEquals(RuntimeException.class.getName(), error.getThrowableProxy().getClassName());
        }
    }

    @Test
    void fehlerOhneNachrichtMeldetDenNamenDerException() {
        sink.throwOnCall(1, new NullPointerException());

        PlaybackResult result = player.play(macro(CoordinateMode.ABSOLUTE, absoluteClick(1, 1)), PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.ERROR, result.status());
        assertEquals("NullPointerException", result.errorMessage());
    }

    @Test
    void gescheiterteVorpruefungLandetMitExceptionImLog() {
        try (LogCapture logs = LogCapture.of(Player.class)) {
            PlaybackResult result = callingPlayer.play(macro(CoordinateMode.ABSOLUTE, runMacro("weg.macro.json")),
                    "haupt.macro.json", PlaybackOptions.defaults());

            assertEquals(PlaybackStatus.ERROR, result.status());
            ILoggingEvent error = singleError(logs);
            assertNotNull(error.getThrowableProxy(), "Exception muss im Log stehen");
            assertEquals(MacroLinkException.class.getName(), error.getThrowableProxy().getClassName());
            assertEquals(NoSuchFileException.class.getName(), error.getThrowableProxy().getCause().getClassName());
        }
    }

    private static ILoggingEvent singleError(LogCapture logs) {
        List<ILoggingEvent> errors = logs.events().stream().filter(e -> e.getLevel() == Level.ERROR).toList();
        assertEquals(1, errors.size(), "genau ein error-Eintrag erwartet: " + errors);
        return errors.get(0);
    }

    @Test
    void dryRunSendetKeineEchtenEingabenAberProtokolliert() {
        ClickAction click = new ClickAction();
        click.screen = 0;
        click.x = 5;
        click.y = 5;
        click.button = MouseButton.LEFT;
        WaitAction wait = new WaitAction();
        wait.delay = 100;

        PlaybackResult result = player.play(
                macro(CoordinateMode.ABSOLUTE, click, wait), new PlaybackOptions(true, 15, 1.0, false, 1, 500, 0));

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertTrue(sink.calls.isEmpty(), "Dry-Run darf keine echte Senke anfassen");
        assertFalse(result.log().isEmpty());
        assertEquals(List.of(100L), time.sleeps, "Zeiten werden auch im Dry-Run abgewartet");
    }

    @Test
    void warntBeiAbweichenderBildschirmanzahl() {
        Macro m = macro(CoordinateMode.SCREEN_RELATIVE);
        m.recordedScreens = List.of(
                new ScreenInfo(0, true, 0, 0, 1920, 1080),
                new ScreenInfo(1, false, 1920, 0, 1920, 1080));
        sink.screens(List.of(new ScreenInfo(0, true, 0, 0, 1920, 1080)));

        ClickAction click = new ClickAction();
        click.screen = 1;
        click.x = 0.5;
        click.y = 0.5;
        click.button = MouseButton.LEFT;
        m.actions = List.of(click);

        PlaybackResult result = player.play(m, PlaybackOptions.defaults());

        assertEquals(1, result.warnings().size());
    }

    @Test
    void unbekannterAktionstypWirdUebersprungenUndProtokolliertAlsWarnung() {
        Action unknown = new Action() {
        };

        PlaybackResult result = player.play(macro(CoordinateMode.ABSOLUTE, unknown), PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(1, result.actionsExecuted());
        assertEquals(1, result.warnings().size());
        assertTrue(sink.calls.isEmpty());
    }

    // --- S5: Geschwindigkeit, Wiederholungen, Pause, Delay-Kappung -----------------------

    @Test
    void geschwindigkeitsfaktorHalbiertWartezeitenMitUntergrenzeFuenfMillisekunden() {
        WaitAction w1 = new WaitAction();
        w1.delay = 100;
        WaitAction w2 = new WaitAction();
        w2.delay = 6; // 6/8 würde unter die Untergrenze rutschen

        PlaybackOptions options = new PlaybackOptions(false, 15, 8.0, false, 1, 500, 0);
        player.play(macro(CoordinateMode.ABSOLUTE, w1, w2), options);

        assertEquals(List.of(13L, 5L), time.sleeps);
    }

    @Test
    void delayKappungBegrenztWartezeitVorDerSkalierung() {
        WaitAction w = new WaitAction();
        w.delay = 2000;

        PlaybackOptions options = new PlaybackOptions(false, 15, 1.0, false, 1, 500, 500);
        player.play(macro(CoordinateMode.ABSOLUTE, w), options);

        assertEquals(List.of(500L), time.sleeps);
    }

    @Test
    void wiederholtDieAktionsfolgeMitPauseDazwischen() {
        ClickAction click = new ClickAction();
        click.screen = 0;
        click.x = 1;
        click.y = 1;
        click.button = MouseButton.LEFT;

        PlaybackOptions options = new PlaybackOptions(false, 15, 1.0, false, 3, 250, 0);
        PlaybackResult result = player.play(macro(CoordinateMode.ABSOLUTE, click), options);

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(3, result.runsCompleted());
        assertEquals(3, result.actionsExecuted());
        assertEquals(3, sink.calls.stream().filter(c -> c.equals("mouseDown(LEFT)")).count());
        assertEquals(List.of(250L, 250L), time.sleeps, "Pause nur zwischen, nicht nach dem letzten Durchlauf");
    }

    @Test
    void endlosWiederholungLaesstSichPerRequestStopMittenImLaufBeenden() {
        ClickAction click = new ClickAction();
        click.screen = 0;
        click.x = 1;
        click.y = 1;
        click.button = MouseButton.LEFT;

        PlaybackOptions options = new PlaybackOptions(false, 15, 1.0, true, 1, 100, 0);
        // erster sleep() ist die Wiederholungspause nach Durchlauf 1
        time.interruptAtCall(1, player::requestStop);

        PlaybackResult result = player.play(macro(CoordinateMode.ABSOLUTE, click), options);

        assertEquals(PlaybackStatus.ABORTED, result.status());
        assertEquals(1, result.runsCompleted());
    }

    /**
     * Deterministisch statt über feste Wartezeiten: {@code requestPause()} wird synchron
     * innerhalb des ersten (gefakten) {@code sleep()} ausgelöst — also garantiert, bevor die
     * zweite Aktion an der Reihe ist. Dass der Wiedergabe-Thread danach tatsächlich blockiert
     * (statt nur zufällig noch nicht so weit zu sein), wird über seinen echten
     * {@code Thread.State} abgewartet, nicht über eine geratene Wartezeit.
     */
    @Test
    void pauseHaeltVorDerNaechstenAktionAnUndFortsetzenLaeuftWeiter() throws InterruptedException {
        WaitAction firstDelay = new WaitAction();
        firstDelay.delay = 10; // erzwingt den sleep()-Aufruf, an den requestPause() gehängt wird
        ClickAction second = new ClickAction();
        second.screen = 0;
        second.x = 2;
        second.y = 2;
        second.button = MouseButton.RIGHT;

        time.runOnCall(1, player::requestPause);
        Thread playbackThread = new Thread(() ->
                player.play(macro(CoordinateMode.ABSOLUTE, firstDelay, second), PlaybackOptions.defaults()));
        playbackThread.start();

        awaitState(playbackThread, Thread.State.WAITING);
        assertTrue(sink.calls.isEmpty(), "vor der zweiten Aktion pausiert, die darf noch nicht gesendet worden sein");

        player.requestResume();
        playbackThread.join(2000);

        assertFalse(playbackThread.isAlive(), "Wiedergabe muss nach Fortsetzen zu Ende laufen");
        assertEquals(List.of("moveMouse(2,2)", "mouseDown(RIGHT)", "mouseUp(RIGHT)"), sink.calls);
    }

    @Test
    void notAusWeckSofortAusEinerLaufendenPause() throws InterruptedException {
        WaitAction firstDelay = new WaitAction();
        firstDelay.delay = 10;
        ClickAction second = new ClickAction();
        second.screen = 0;
        second.x = 1;
        second.y = 1;
        second.button = MouseButton.LEFT;

        time.runOnCall(1, player::requestPause);
        Thread playbackThread = new Thread(() ->
                player.play(macro(CoordinateMode.ABSOLUTE, firstDelay, second), PlaybackOptions.defaults()));
        playbackThread.start();

        awaitState(playbackThread, Thread.State.WAITING);

        player.requestStop();
        playbackThread.join(2000);

        assertFalse(playbackThread.isAlive(), "Not-Aus muss auch aus einer Pause sofort greifen");
        assertTrue(sink.calls.isEmpty(), "die pausierte Aktion darf nie gesendet worden sein");
    }

    private static void awaitState(Thread thread, Thread.State state) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 2000;
        while (thread.getState() != state) {
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("Thread erreichte " + state + " nicht rechtzeitig, war " + thread.getState());
            }
            Thread.sleep(5);
        }
    }

    // --- RUN_MACRO (`docs/plan.md` §27) ---------------------------------------------------

    private final Map<String, Macro> library = new HashMap<>();
    private final List<String> resolved = new ArrayList<>();
    private final Player callingPlayer = new Player(sink, time, path -> {
        resolved.add(path);
        Macro m = library.get(path);
        if (m == null) {
            throw new NoSuchFileException(path);
        }
        return m;
    });

    private static ClickAction absoluteClick(int x, int y) {
        ClickAction click = new ClickAction();
        click.x = x;
        click.y = y;
        click.button = MouseButton.LEFT;
        click.count = 1;
        return click;
    }

    private static RunMacroAction runMacro(String target) {
        RunMacroAction run = new RunMacroAction();
        run.macro = target;
        return run;
    }

    @Test
    void spieltUntermakroAnDerAufrufstelleUndMachtDanachWeiter() {
        library.put("sub.macro.json", macro(CoordinateMode.ABSOLUTE, absoluteClick(5, 5)));
        Macro main = macro(CoordinateMode.ABSOLUTE, absoluteClick(1, 1), runMacro("sub.macro.json"), absoluteClick(9, 9));

        PlaybackResult result = callingPlayer.play(main, "haupt.macro.json", PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.COMPLETED, result.status());
        assertEquals(List.of("moveMouse(1,1)", "mouseDown(LEFT)", "mouseUp(LEFT)",
                "moveMouse(5,5)", "mouseDown(LEFT)", "mouseUp(LEFT)",
                "moveMouse(9,9)", "mouseDown(LEFT)", "mouseUp(LEFT)"), sink.calls);
        assertEquals(4, result.actionsExecuted(), "drei Hauptschritte plus ein Untermakro-Schritt");
    }

    @Test
    void untermakroNutztSeinenEigenenKoordinatenmodus() {
        ScreenInfo screen = new ScreenInfo(0, true, 0, 0, 1000, 1000);
        sink.screens(List.of(screen));
        library.put("sub.macro.json", macro(CoordinateMode.ABSOLUTE, absoluteClick(100, 200)));
        Macro main = macro(CoordinateMode.SCREEN_RELATIVE, runMacro("sub.macro.json"));
        main.recordedScreens = List.of(screen);

        callingPlayer.play(main, "haupt.macro.json", PlaybackOptions.defaults());

        assertEquals("moveMouse(100,200)", sink.calls.get(0));
    }

    @Test
    void geschwindigkeitDesAufrufersGiltImUntermakro() {
        WaitAction wait = new WaitAction();
        wait.delay = 1000;
        library.put("sub.macro.json", macro(CoordinateMode.ABSOLUTE, wait));
        RunMacroAction run = runMacro("sub.macro.json");
        run.delay = 400;

        callingPlayer.play(macro(CoordinateMode.ABSOLUTE, run), "haupt.macro.json",
                new PlaybackOptions(false, 15, 2.0, false, 1, 500, 0));

        assertEquals(List.of(200L, 500L), time.sleeps);
    }

    @Test
    void notAusImUntermakroRaeumtGedrueckteTastenAuf() {
        KeyDownAction ctrl = new KeyDownAction();
        ctrl.key = "CTRL";
        WaitAction wait = new WaitAction();
        wait.delay = 1000;
        library.put("sub.macro.json", macro(CoordinateMode.ABSOLUTE, ctrl, wait, absoluteClick(5, 5)));
        time.interruptAtCall(1, callingPlayer::requestStop);

        PlaybackResult result = callingPlayer.play(
                macro(CoordinateMode.ABSOLUTE, runMacro("sub.macro.json"), absoluteClick(9, 9)),
                "haupt.macro.json", PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.ABORTED, result.status());
        assertEquals(List.of("keyDown(" + KeyEvent.VK_CONTROL + ")", "keyUp(" + KeyEvent.VK_CONTROL + ")"), sink.calls);
    }

    @Test
    void pauseUndNotAusGreifenZwischenZweiUntermakroSchritten() throws InterruptedException {
        WaitAction firstDelay = new WaitAction();
        firstDelay.delay = 10;
        library.put("sub.macro.json", macro(CoordinateMode.ABSOLUTE, firstDelay, absoluteClick(2, 2)));
        time.runOnCall(1, callingPlayer::requestPause);
        PlaybackResult[] result = new PlaybackResult[1];
        Thread playbackThread = new Thread(() -> result[0] = callingPlayer.play(
                macro(CoordinateMode.ABSOLUTE, runMacro("sub.macro.json"), absoluteClick(9, 9)),
                "haupt.macro.json", PlaybackOptions.defaults()));
        playbackThread.start();

        awaitState(playbackThread, Thread.State.WAITING);
        callingPlayer.requestStop();
        playbackThread.join(2000);

        assertFalse(playbackThread.isAlive());
        assertEquals(PlaybackStatus.ABORTED, result[0].status());
        assertTrue(sink.calls.isEmpty(), sink.calls.toString());
    }

    @Test
    void kaputterVerweisVerhindertDenStartOhneEineEingabe() {
        Macro main = macro(CoordinateMode.ABSOLUTE, absoluteClick(1, 1), runMacro("weg.macro.json"));

        PlaybackResult result = callingPlayer.play(main, "haupt.macro.json", PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.ERROR, result.status());
        assertEquals(0, result.actionsExecuted());
        assertTrue(sink.calls.isEmpty());
        assertTrue(result.errorMessage().contains("weg.macro.json"), result.errorMessage());
    }

    @Test
    void selbstaufrufVerhindertDenStart() {
        Macro main = macro(CoordinateMode.ABSOLUTE, runMacro("haupt.macro.json"));

        PlaybackResult result = callingPlayer.play(main, "haupt.macro.json", PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.ERROR, result.status());
        assertTrue(sink.calls.isEmpty());
    }

    @Test
    void playerOhneAblageLehntMakroAufrufAb() {
        PlaybackResult result = player.play(macro(CoordinateMode.ABSOLUTE, runMacro("sub.macro.json")),
                PlaybackOptions.defaults());

        assertEquals(PlaybackStatus.ERROR, result.status());
        assertTrue(sink.calls.isEmpty());
    }

    @Test
    void dryRunProtokolliertDenAufrufUndDieUntermakroSchritte() {
        library.put("sub.macro.json", macro(CoordinateMode.ABSOLUTE, absoluteClick(5, 5)));

        PlaybackResult result = callingPlayer.play(macro(CoordinateMode.ABSOLUTE, runMacro("sub.macro.json")),
                "haupt.macro.json", new PlaybackOptions(true, 15, 1.0, false, 1, 500, 0));

        assertEquals(List.of("RUN_MACRO sub.macro.json", "MOVE 5,5", "MOUSE_DOWN LEFT", "MOUSE_UP LEFT"), result.log());
        assertTrue(sink.calls.isEmpty());
    }

    @Test
    void untermakroWirdBeiWiederholungenNurEinmalGeladen() {
        library.put("sub.macro.json", macro(CoordinateMode.ABSOLUTE, absoluteClick(5, 5)));

        PlaybackResult result = callingPlayer.play(macro(CoordinateMode.ABSOLUTE, runMacro("sub.macro.json")),
                "haupt.macro.json", new PlaybackOptions(false, 15, 1.0, false, 3, 0, 0));

        assertEquals(3, result.runsCompleted());
        assertEquals(List.of("sub.macro.json"), resolved);
    }
}
