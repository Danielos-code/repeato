package org.repeato.player;

import org.repeato.element.Element;
import org.repeato.element.ElementActions;
import org.repeato.element.ElementTree;
import org.repeato.model.MacroReference;
import org.repeato.coordinates.AbsolutePoint;
import org.repeato.coordinates.CoordinateConverter;
import org.repeato.coordinates.ResolvedScreen;
import org.repeato.model.CoordinateMode;
import org.repeato.model.Macro;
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
import org.repeato.model.action.RunMacroAction;
import org.repeato.model.action.ScrollAction;
import org.repeato.model.action.TypeTextAction;
import org.repeato.model.action.WaitAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Spielt ein {@link Macro} gegen einen {@link InputSink} ab (`docs/plan.md` §9,
 * `docs/PROGRESS.md` S2/S5) — inklusive Geschwindigkeitsfaktor, Wiederholungen mit Pause
 * dazwischen, Pausieren/Fortsetzen und Delay-Kappung. Hotkey-Verdrahtung und
 * Echo-Unterdrückung sitzen bewusst außerhalb dieser Klasse (`org.repeato.control`) — der
 * Player kennt weder Hotkeys noch, dass seine Ereignisse anderswo gefiltert werden.
 *
 * <p>Nicht threadsicher für überlappende {@code play()}-Aufrufe — ein {@code Player} spielt
 * jeweils ein Makro nach dem anderen ab, wie das Werkzeug selbst.
 */
public final class Player {

    private static final Logger log = LoggerFactory.getLogger(Player.class);

    /** Tastenkürzel für den Zwischenablage-Rückfall von TYPE_TEXT (`docs/plan.md` §5). */
    private static final int PASTE_MODIFIER = KeyEvent.VK_CONTROL;
    private static final int PASTE_KEY = KeyEvent.VK_V;

    private final InputSink sink;
    private final TimeSource timeSource;
    private final MacroResolver resolver;
    private final ElementTree elementTree;
    private final ElementLocator elementLocator;

    private final Set<Integer> pressedKeys = new LinkedHashSet<>();
    private final Set<MouseButton> pressedButtons = new LinkedHashSet<>();

    private volatile Thread runningThread;
    private volatile boolean stopRequested;
    private volatile boolean paused;
    private final Object pauseLock = new Object();
    private List<ScreenInfo> screensCache;
    private int executed;

    /** Player ohne Makro-Ablage — ein {@code RUN_MACRO} scheitert in der Vorprüfung. */
    public Player(InputSink sink, TimeSource timeSource) {
        this(sink, timeSource, MacroResolver.NONE);
    }

    /** @param resolver lädt die Ziele von {@code RUN_MACRO}-Schritten (`docs/plan.md` §27) */
    public Player(InputSink sink, TimeSource timeSource, MacroResolver resolver) {
        this(sink, timeSource, resolver, ElementTree.NONE);
    }

    /** @param elementTree Bedienelemente für {@code CLICK_ELEMENT} (`docs/plan.md` §36) */
    public Player(InputSink sink, TimeSource timeSource, MacroResolver resolver, ElementTree elementTree) {
        this.sink = sink;
        this.timeSource = timeSource;
        this.resolver = resolver;
        this.elementTree = elementTree;
        this.elementLocator = new ElementLocator(elementTree, timeSource);
    }

    /** Von einem anderen Thread aufrufbar: signalisiert Not-Aus und weckt aus einem laufenden {@code sleep} oder einer Pause. */
    public void requestStop() {
        stopRequested = true;
        synchronized (pauseLock) {
            pauseLock.notifyAll();
        }
        Thread t = runningThread;
        if (t != null) {
            t.interrupt();
        }
    }

    /** Wirkt erst zwischen zwei Aktionen bzw. zwischen zwei Wiederholungs-Durchläufen — anders als Not-Aus kein {@code interrupt()} aus einem laufenden {@code sleep} (`docs/plan.md` §9). */
    public void requestPause() {
        paused = true;
    }

    public void requestResume() {
        synchronized (pauseLock) {
            paused = false;
            pauseLock.notifyAll();
        }
    }

    public PlaybackResult play(Macro macro, PlaybackOptions options) {
        return play(macro, null, options);
    }

    /**
     * @param selfPath Verweis-Schreibweise des abgespielten Makros, damit ein Selbstaufruf
     *                 per {@code RUN_MACRO} als Zyklus erkannt wird; {@code null}, wenn unbekannt
     */
    public PlaybackResult play(Macro macro, String selfPath, PlaybackOptions options) {
        pressedKeys.clear();
        pressedButtons.clear();
        stopRequested = false;
        paused = false;
        screensCache = null;
        executed = 0;

        String macroLabel = macro.description != null ? macro.description : "(ohne Beschreibung)";
        Map<String, Macro> subMacros;
        try {
            subMacros = MacroLinker.link(macro, selfPath, resolver);
        } catch (MacroLinkException e) {
            // Vorprüfung vor der ersten Eingabe (`docs/plan.md` §27) — nichts gesendet, nichts aufzuräumen
            log.error("Wiedergabe nicht gestartet: {} — {}", macroLabel, e.getMessage(), e);
            return new PlaybackResult(PlaybackStatus.ERROR, 0, 0, List.of(), List.of(), e.getMessage());
        }
        runningThread = Thread.currentThread();
        log.info("Wiedergabe gestartet: {} ({} Schritte{})", macroLabel, macro.actions.size(),
                options.dryRun() ? ", Dry-Run" : "");

        PlaybackContext ctx = new PlaybackContext(macro, options, new ArrayList<>(), new ArrayList<>(), subMacros);
        Thread shutdownHook = null;
        if (!options.dryRun()) {
            shutdownHook = new Thread(() -> cleanup(ctx));
            try {
                Runtime.getRuntime().addShutdownHook(shutdownHook);
            } catch (IllegalStateException ignored) {
                // JVM fährt bereits herunter — kein Hook nötig, das Aufräumen läuft ohnehin im finally
                shutdownHook = null;
            }
        }

        int runsCompleted = 0;
        PlaybackStatus status = PlaybackStatus.COMPLETED;
        String errorMessage = null;
        RuntimeException failure = null;
        try {
            runs:
            for (int run = 0; options.infiniteRepeat() || run < options.repeatCount(); run++) {
                if (run > 0) {
                    timeSource.sleep(options.repeatPauseMs());
                }
                awaitIfPaused();
                if (stopRequested) {
                    status = PlaybackStatus.ABORTED;
                    break;
                }
                jumpToStartPoint(ctx);
                if (!runActions(ctx)) {
                    status = PlaybackStatus.ABORTED;
                    break runs;
                }
                runsCompleted++;
            }
        } catch (InterruptedException e) {
            status = PlaybackStatus.ABORTED;
        } catch (RuntimeException e) {
            status = PlaybackStatus.ERROR;
            failure = e;
            // Ohne Nachricht stünde sonst „null“ in der Statuszeile (`docs/plan.md` §43)
            errorMessage = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        } finally {
            cleanup(ctx);
            if (shutdownHook != null) {
                try {
                    Runtime.getRuntime().removeShutdownHook(shutdownHook);
                } catch (IllegalStateException ignored) {
                    // JVM fährt bereits herunter — der Hook läuft ohnehin gleich
                }
            }
            runningThread = null;
        }
        for (String warning : ctx.warnings()) {
            log.warn("Wiedergabe-Warnung ({}): {}", macroLabel, warning);
        }
        if (status == PlaybackStatus.ERROR) {
            log.error("Wiedergabe beendet mit Fehler: {} — {} Schritte, {} Durchläufe, Fehler: {}",
                    macroLabel, executed, runsCompleted, errorMessage, failure);
        } else {
            log.info("Wiedergabe beendet: {} — Status {}, {} Schritte, {} Durchläufe",
                    macroLabel, status, executed, runsCompleted);
        }
        return new PlaybackResult(status, executed, runsCompleted, ctx.warnings(), ctx.log(), errorMessage);
    }

    /**
     * Spielt die Aktionen von {@code ctx.macro()} einmal ab — für das Hauptmakro wie für jedes
     * per {@code RUN_MACRO} aufgerufene Untermakro, damit Pause und Not-Aus zwischen jeder
     * einzelnen Aktion greifen, egal auf welcher Ebene (`docs/plan.md` §27).
     *
     * @return {@code false}, wenn ein Not-Aus den Durchlauf beendet hat
     */
    private boolean runActions(PlaybackContext ctx) throws InterruptedException {
        for (Action action : ctx.macro().actions) {
            awaitIfPaused();
            if (stopRequested) {
                return false;
            }
            waitDelay(action.delay, ctx);
            if (action instanceof RunMacroAction run) {
                executed++; // der Aufruf selbst zählt, die Untermakro-Schritte kommen einzeln dazu
                if (!runSubMacro(run, ctx)) {
                    return false;
                }
            } else {
                executeAction(action, ctx);
                executed++;
            }
        }
        return true;
    }

    /** Untermakro mit eigenen Koordinaten-Kopfdaten, aber den Optionen des Aufrufers (`docs/plan.md` §27). */
    private boolean runSubMacro(RunMacroAction run, PlaybackContext ctx) throws InterruptedException {
        String target = MacroReference.normalize(run.macro);
        if (ctx.options().dryRun()) {
            ctx.log().add("RUN_MACRO " + target);
        }
        log.debug("Makro-Aufruf: {}", target);
        return runActions(ctx.withMacro(ctx.subMacros().get(target)));
    }

    private void awaitIfPaused() throws InterruptedException {
        synchronized (pauseLock) {
            while (paused && !stopRequested) {
                pauseLock.wait();
            }
        }
    }

    private void waitDelay(int delay, PlaybackContext ctx) throws InterruptedException {
        if (delay <= 0) {
            return;
        }
        int capped = ctx.options().delayCapMs() > 0 ? Math.min(delay, ctx.options().delayCapMs()) : delay;
        int wait = scaledWait(capped, ctx.options());
        if (wait > 0) {
            timeSource.sleep(wait);
        }
    }

    /** Geschwindigkeitsfaktor mit Untergrenze 5 ms pro Wartezeit (`docs/plan.md` §7), {@code 0} bleibt {@code 0}. */
    private static int scaledWait(int rawMs, PlaybackOptions options) {
        if (rawMs <= 0) {
            return 0;
        }
        return Math.max(5, (int) Math.round(rawMs / options.speedFactor()));
    }

    private void jumpToStartPoint(PlaybackContext ctx) {
        Macro macro = ctx.macro();
        if (macro.actions.isEmpty()) {
            return;
        }
        Action first = macro.actions.get(0);
        CoordinateMode mode = effectiveMode(macro, first);
        List<double[]> path = null;
        int screen = 0;
        if (first instanceof MoveAction m && m.path != null && !m.path.isEmpty()) {
            path = m.path;
            screen = m.screen;
        } else if (first instanceof DragAction d) {
            if (d.path != null && !d.path.isEmpty()) {
                path = d.path;
                screen = d.screen;
            } else if (d.from != null) {
                path = List.of(d.from);
                screen = d.screen;
            }
        }
        if (path == null || path.isEmpty()) {
            return;
        }
        double[] p0 = path.get(0);
        moveTo(resolvePoint(mode, screen, p0[0], p0[1], ctx), ctx);
    }

    private void executeAction(Action action, PlaybackContext ctx) throws InterruptedException {
        switch (action) {
            case MoveAction a -> executeMove(a, ctx);
            case DragAction a -> executeDrag(a, ctx);
            case ClickElementAction a -> executeClickElement(a, ctx); // vor ClickAction: Unterklasse
            case ClickAction a -> executeClick(a, ctx);
            case MouseDownAction a -> executeMouseDown(a, ctx);
            case MouseUpAction a -> executeMouseUp(a, ctx);
            case ScrollAction a -> executeScroll(a, ctx);
            case HotkeyAction a -> executeHotkey(a, ctx);
            case KeyPressAction a -> {
                int code = KeyCodes.forName(a.key, a.location);
                press(code, ctx);
                release(code, ctx);
            }
            case KeyDownAction a -> press(KeyCodes.forName(a.key, a.location), ctx);
            case KeyUpAction a -> release(KeyCodes.forName(a.key, a.location), ctx);
            case TypeTextAction a -> executeTypeText(a, ctx);
            case WaitAction ignored -> {
                // nur das gemeinsame delay, bereits abgewartet
            }
            default -> ctx.warnings().add(
                    "Unbekannter Aktionstyp übersprungen: " + action.getClass().getSimpleName());
        }
    }

    private void executeMove(MoveAction a, PlaybackContext ctx) throws InterruptedException {
        if (a.path == null || a.path.isEmpty()) {
            return;
        }
        CoordinateMode mode = effectiveMode(ctx.macro(), a);
        animate(resolvePath(mode, a.screen, a.path, ctx), a.duration, ctx);
    }

    private void executeDrag(DragAction a, PlaybackContext ctx) throws InterruptedException {
        CoordinateMode mode = effectiveMode(ctx.macro(), a);
        List<double[]> rawPath = (a.path != null && !a.path.isEmpty()) ? a.path : List.of(a.from, a.to);
        List<AbsolutePoint> points = resolvePath(mode, a.screen, rawPath, ctx);

        moveTo(points.get(0), ctx);
        pressButton(a.button, ctx);
        animateSegments(points, a.duration, ctx);
        releaseButton(a.button, ctx);
    }

    private void executeClick(ClickAction a, PlaybackContext ctx) {
        CoordinateMode mode = effectiveMode(ctx.macro(), a);
        clickAt(resolvePoint(mode, a.screen, a.x, a.y, ctx), a, ctx);
    }

    /**
     * Entscheidungskette von {@code CLICK_ELEMENT} (`docs/plan.md` §36): Element per AT-SPI
     * auslösen, sonst auf die gespeicherten Koordinaten klicken und den Grund als Warnung
     * melden. Die Koordinaten werden nur einmal aufgelöst, damit eine
     * Bildschirm-Rückfall-Warnung nicht doppelt erscheint.
     */
    private void executeClickElement(ClickElementAction a, PlaybackContext ctx) throws InterruptedException {
        AbsolutePoint point = resolvePoint(effectiveMode(ctx.macro(), a), a.screen, a.x, a.y, ctx);
        String reason = triggerElement(a, point, ctx);
        if (reason != null) {
            ctx.warnings().add("Element " + a.targetLabel() + ": " + reason
                    + " — Klick auf die gespeicherten Koordinaten");
            clickAt(point, a, ctx);
        }
    }

    /** @return {@code null}, wenn das Element ausgelöst wurde, sonst der Grund für den Rückfall */
    private String triggerElement(ClickElementAction a, AbsolutePoint point, PlaybackContext ctx)
            throws InterruptedException {
        String notTriggerable = reasonNotTriggerable(a);
        if (notTriggerable != null) {
            return notTriggerable;
        }
        Optional<Element> found = elementLocator.find(a.element, point, a.effectiveTimeout());
        if (found.isEmpty()) {
            return accessibilityEnabled() ? "nicht gefunden"
                    : "nicht gefunden (Barrierefreiheit ist ausgeschaltet, siehe Einstellungen)";
        }
        return performClickAction(found.get(), a, ctx);
    }

    /** Vorbedingungen, die schon ohne Suche gegen ein Auslösen per Aktion sprechen. */
    private String reasonNotTriggerable(ClickElementAction a) {
        if (a.element == null || a.element.isEmpty()) {
            return "kein Selektor angegeben";
        }
        if (a.button != MouseButton.LEFT) {
            return "Maustaste " + a.button + " ist per Aktion nicht auslösbar";
        }
        if (a.count != 1) {
            return "Doppelklick ist per Aktion nicht auslösbar";
        }
        if (!pressedKeys.isEmpty() || !pressedButtons.isEmpty()) {
            // Strg+Klick o. ä. ginge beim Auslösen per Aktion verloren
            return "eine Taste ist gedrückt";
        }
        if (!elementTree.isAvailable()) {
            return "Erkennung von Bedienelementen nicht verfügbar";
        }
        return null;
    }

    /** Löst die klickartige Aktion des gefundenen Elements aus — im Dry-Run nur protokolliert. */
    private String performClickAction(Element element, ClickElementAction a, PlaybackContext ctx) {
        int index;
        try {
            index = ElementActions.clickActionIndex(element.actions());
        } catch (RuntimeException e) {
            return "Aktionen nicht abfragbar (" + e.getMessage() + ")";
        }
        if (index < 0) {
            return "Element hat keine Aktion";
        }
        if (ctx.options().dryRun()) {
            ctx.log().add("CLICK_ELEMENT " + a.targetLabel());
            return null;
        }
        try {
            return element.doAction(index) ? null : "Auslösen vom Programm abgelehnt";
        } catch (RuntimeException e) {
            return "Auslösen fehlgeschlagen (" + e.getMessage() + ")";
        }
    }

    private boolean accessibilityEnabled() {
        try {
            return elementTree.isAccessibilityEnabled();
        } catch (RuntimeException e) {
            return true; // unbekannt — dann keinen falschen Hinweis geben
        }
    }

    private void clickAt(AbsolutePoint point, ClickAction a, PlaybackContext ctx) {
        moveTo(point, ctx);
        for (int i = 0; i < a.count; i++) {
            pressButton(a.button, ctx);
            releaseButton(a.button, ctx);
        }
    }

    private void executeMouseDown(MouseDownAction a, PlaybackContext ctx) {
        CoordinateMode mode = effectiveMode(ctx.macro(), a);
        moveTo(resolvePoint(mode, a.screen, a.x, a.y, ctx), ctx);
        pressButton(a.button, ctx);
    }

    private void executeMouseUp(MouseUpAction a, PlaybackContext ctx) {
        CoordinateMode mode = effectiveMode(ctx.macro(), a);
        moveTo(resolvePoint(mode, a.screen, a.x, a.y, ctx), ctx);
        releaseButton(a.button, ctx);
    }

    private void executeScroll(ScrollAction a, PlaybackContext ctx) {
        boolean horizontal = a.horizontal != null && a.horizontal;
        perform(ctx, "SCROLL " + a.amount + (horizontal ? " horizontal" : ""),
                () -> sink.scroll(a.amount, horizontal));
    }

    private void executeHotkey(HotkeyAction a, PlaybackContext ctx) {
        List<Integer> codes = a.keys.stream().map(k -> KeyCodes.forName(k, null)).toList();
        for (int code : codes) {
            press(code, ctx);
        }
        for (int i = codes.size() - 1; i >= 0; i--) {
            release(codes.get(i), ctx);
        }
    }

    private void executeTypeText(TypeTextAction a, PlaybackContext ctx) throws InterruptedException {
        int interval = a.charInterval != null ? a.charInterval : ctx.options().typeTextIntervalMs();
        String savedClipboard = null;
        boolean clipboardTouched = false;
        for (int i = 0; i < a.text.length(); i++) {
            char c = a.text.charAt(i);
            if (i > 0 && interval > 0) {
                timeSource.sleep(scaledWait(interval, ctx.options()));
            }
            Optional<CharTyping.KeySequence> seq = CharTyping.resolve(c);
            if (seq.isPresent()) {
                typeDirect(seq.get(), ctx);
            } else {
                if (!clipboardTouched) {
                    savedClipboard = readClipboard(ctx);
                    clipboardTouched = true;
                }
                pasteChar(c, ctx);
            }
        }
        if (clipboardTouched) {
            restoreClipboard(savedClipboard, ctx);
        }
    }

    private void typeDirect(CharTyping.KeySequence seq, PlaybackContext ctx) {
        if (seq.shift()) {
            press(KeyEvent.VK_SHIFT, ctx);
        }
        press(seq.keyCode(), ctx);
        release(seq.keyCode(), ctx);
        if (seq.shift()) {
            release(KeyEvent.VK_SHIFT, ctx);
        }
    }

    private void pasteChar(char c, PlaybackContext ctx) {
        setClipboard(String.valueOf(c), ctx);
        press(PASTE_MODIFIER, ctx);
        press(PASTE_KEY, ctx);
        release(PASTE_KEY, ctx);
        release(PASTE_MODIFIER, ctx);
    }

    /** Best-effort — Zugriffsfehler auf die Zwischenablage brechen die Wiedergabe nicht ab (`docs/plan.md` §17). */
    private String readClipboard(PlaybackContext ctx) {
        if (ctx.options().dryRun()) {
            ctx.log().add("CLIPBOARD_READ");
            return null;
        }
        try {
            return sink.getClipboardText();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void restoreClipboard(String saved, PlaybackContext ctx) {
        if (saved == null) {
            return;
        }
        setClipboard(saved, ctx);
    }

    private void setClipboard(String text, PlaybackContext ctx) {
        if (ctx.options().dryRun()) {
            ctx.log().add("CLIPBOARD_WRITE " + text);
            return;
        }
        try {
            sink.setClipboardText(text);
        } catch (RuntimeException ignored) {
            // Sichern/Wiederherstellen ist best-effort (`docs/plan.md` §17)
        }
    }

    private List<AbsolutePoint> resolvePath(CoordinateMode mode, int screen, List<double[]> path,
                                             PlaybackContext ctx) {
        List<AbsolutePoint> resolved = new ArrayList<>(path.size());
        for (double[] p : path) {
            resolved.add(resolvePoint(mode, screen, p[0], p[1], ctx));
        }
        return resolved;
    }

    private void animate(List<AbsolutePoint> points, int duration, PlaybackContext ctx) throws InterruptedException {
        moveTo(points.get(0), ctx);
        animateSegments(points, duration, ctx);
    }

    /** Gemeinsame Restlogik von {@code MOVE} und {@code DRAG}: `duration` gleichmäßig auf die Segmente verteilt. */
    private void animateSegments(List<AbsolutePoint> points, int duration, PlaybackContext ctx)
            throws InterruptedException {
        int segments = points.size() - 1;
        if (segments <= 0) {
            return;
        }
        int segmentDuration = duration / segments;
        for (int i = 1; i < points.size(); i++) {
            int wait = scaledWait(segmentDuration, ctx.options());
            if (wait > 0) {
                timeSource.sleep(wait);
            }
            moveTo(points.get(i), ctx);
        }
    }

    private AbsolutePoint resolvePoint(CoordinateMode mode, int screenIndex, double x, double y,
                                        PlaybackContext ctx) {
        Macro macro = ctx.macro();
        if (mode == CoordinateMode.SCREEN_RELATIVE) {
            List<ScreenInfo> current = currentScreens();
            ResolvedScreen resolved = CoordinateConverter.resolveScreen(screenIndex, macro.recordedScreens, current);
            if (resolved.fallbackToPrimary()) {
                ctx.warnings().add("Bildschirm " + screenIndex + " nicht gefunden, Primärmonitor verwendet");
            }
            return CoordinateConverter.toAbsolute(mode, screenIndex, x, y, macro.recordedScreens, current);
        }
        return CoordinateConverter.toAbsolute(mode, screenIndex, x, y, macro.recordedScreens, List.of());
    }

    private List<ScreenInfo> currentScreens() {
        if (screensCache == null) {
            screensCache = sink.currentScreens();
        }
        return screensCache;
    }

    private CoordinateMode effectiveMode(Macro macro, Action a) {
        return a.coordinateMode != null ? a.coordinateMode : macro.coordinateMode;
    }

    private void moveTo(AbsolutePoint p, PlaybackContext ctx) {
        perform(ctx, "MOVE " + p.x() + "," + p.y(), () -> sink.moveMouse(p.x(), p.y()));
    }

    private void press(int code, PlaybackContext ctx) {
        pressedKeys.add(code);
        perform(ctx, "KEY_DOWN " + code, () -> sink.keyDown(code));
    }

    private void release(int code, PlaybackContext ctx) {
        pressedKeys.remove(code);
        perform(ctx, "KEY_UP " + code, () -> sink.keyUp(code));
    }

    private void pressButton(MouseButton button, PlaybackContext ctx) {
        pressedButtons.add(button);
        perform(ctx, "MOUSE_DOWN " + button, () -> sink.mouseDown(button));
    }

    private void releaseButton(MouseButton button, PlaybackContext ctx) {
        pressedButtons.remove(button);
        perform(ctx, "MOUSE_UP " + button, () -> sink.mouseUp(button));
    }

    /** Führt {@code action} real aus, oder hängt nur {@code logEntry} an — je nach Dry-Run (`docs/plan.md` §9). */
    private void perform(PlaybackContext ctx, String logEntry, Runnable action) {
        if (ctx.options().dryRun()) {
            ctx.log().add(logEntry);
        } else {
            action.run();
        }
    }

    private void safely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ignored) {
            // Cleanup darf nicht selbst scheitern lassen — weiterräumen
        }
    }

    /**
     * Löst jede noch gedrückte Taste/Maustaste. Läuft bei normalem Ende, Abbruch,
     * Exception und über den Shutdown-Hook (`docs/plan.md` §9) — ohne das bleibt eine
     * Modifiertaste systemweit hängen.
     */
    private void cleanup(PlaybackContext ctx) {
        for (Integer code : new ArrayList<>(pressedKeys)) {
            safely(() -> perform(ctx, "KEY_UP " + code, () -> sink.keyUp(code)));
        }
        pressedKeys.clear();
        for (MouseButton button : new ArrayList<>(pressedButtons)) {
            safely(() -> perform(ctx, "MOUSE_UP " + button, () -> sink.mouseUp(button)));
        }
        pressedButtons.clear();
    }

    /** Bündelt den pro-Durchlauf-Kontext, statt ihn durch jede Methode einzeln durchzureichen. */
    private record PlaybackContext(Macro macro, PlaybackOptions options, List<String> log, List<String> warnings,
                                   Map<String, Macro> subMacros) {

        /** Derselbe Lauf (Optionen, Protokoll, Warnungen), aber für ein aufgerufenes Untermakro. */
        PlaybackContext withMacro(Macro other) {
            return new PlaybackContext(other, options, log, warnings, subMacros);
        }
    }
}
