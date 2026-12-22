package org.repeato.recorder;

import org.repeato.coordinates.CoordinateConverter;
import org.repeato.coordinates.RelativePoint;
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
import org.repeato.model.action.PointerAction;
import org.repeato.model.action.ScrollAction;
import org.repeato.model.action.TypeTextAction;
import org.repeato.model.action.WaitAction;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Verdichtet rohe Aufnahme-Ereignisse zu Aktionen (`docs/plan.md` §8) — reine Funktion,
 * keine Abhängigkeit auf Bildschirm oder Zeit, deshalb ohne Bildschirm testbar. Läuft in
 * Stufen über eine interne {@link Unit}-Liste: Hotkey-Faltung, TYPE_TEXT-Faltung,
 * Maus-Faltung (inkl. Doppelklick und Pfadvereinfachung), verbleibende Einzeltasten,
 * Koordinatenauflösung, Delay-Berechnung. Konstanten und Begründungen stehen in
 * `docs/plan.md` §8 ("Ergänzung S3-Umsetzung").
 */
public final class Compactor {

    private static final long HELD_KEY_THRESHOLD_MS = 300;
    private static final long DOUBLE_CLICK_TIME_MS = 400;
    private static final int DOUBLE_CLICK_DISTANCE_PX = 5;
    private static final int MIN_DRAG_DISTANCE_PX = 5;
    private static final double MOVE_SIMPLIFY_EPSILON_PX = 3.0;
    private static final double DRAG_SIMPLIFY_EPSILON_PX = 0.5;
    private static final long TYPE_TEXT_MAX_GAP_MS = 1000;
    private static final int TYPE_TEXT_MIN_LENGTH = 3;

    private static final Set<String> MODIFIERS = Set.of("CTRL", "ALT", "ALT_GRAPH", "SHIFT", "META");
    private static final Set<String> CONTROL_KEYS = Set.of("ENTER", "TAB", "ESCAPE", "UP", "DOWN", "LEFT", "RIGHT");

    /**
     * SHIFT/ALT_GRAPH allein mit einer Taste ist kein Hotkey, sondern ein Großbuchstabe bzw.
     * layoutabhängiges Sonderzeichen (`docs/plan.md` "TYPE_TEXT vs. KEY_PRESS") — erst in
     * Kombination mit einem dieser echten Hotkey-Modifier zählt ein Chord als Tastenkombination.
     */
    private static final Set<String> HOTKEY_TRIGGER_MODIFIERS = Set.of("CTRL", "ALT", "META");

    private Compactor() {
    }

    public static List<Action> compact(List<RawEvent> events, CoordinateMode mode,
                                        List<ScreenInfo> screens, boolean typeTextCompaction) {
        List<RecordedEvent> recording = events.stream().map(e -> new RecordedEvent(e, null, null)).toList();
        return compactRecording(recording, mode, screens, typeTextCompaction);
    }

    /**
     * Wie {@link #compact}, zusätzlich mit den während der Aufnahme erfassten Klick-Screenshots
     * (`docs/plan.md` §11) und Element-Selektoren (§36). Bleibt trotzdem eine reine Funktion:
     * dieselben Eingaben liefern dieselbe Ausgabe.
     */
    public static List<Action> compactRecording(List<RecordedEvent> recording, CoordinateMode mode,
                                                List<ScreenInfo> screens, boolean typeTextCompaction) {
        return compactUnits(recording, mode, screens, typeTextCompaction, null);
    }

    /**
     * Wie {@link #compactRecording(List, CoordinateMode, List, boolean)}, zusätzlich mit den
     * Grenzen der Aufnahme (`docs/plan.md` §41): Die Zeit vor dem ersten Schritt wird dessen
     * {@code delay}, die Zeit nach dem letzten Schritt ein {@code WAIT} am Ende.
     */
    public static List<Action> compactRecording(List<RecordedEvent> recording, long startedAt, long endedAt,
                                                CoordinateMode mode, List<ScreenInfo> screens,
                                                boolean typeTextCompaction) {
        return compactUnits(recording, mode, screens, typeTextCompaction, new Span(startedAt, endedAt));
    }

    private static List<Action> compactUnits(List<RecordedEvent> recording, CoordinateMode mode,
                                             List<ScreenInfo> screens, boolean typeTextCompaction, Span span) {
        Map<RawEvent.MouseDownEvent, RecordedEvent> recordedDowns = indexByMouseDown(recording);
        List<Unit> units = foldHotkeys(recording.stream().map(RecordedEvent::event).toList());
        units = foldTypeText(units, typeTextCompaction);
        units = foldMouseGestures(units, recordedDowns);
        units = foldRemainingKeys(units);
        units = resolveMouseCoordinates(units, mode, screens);
        return assignDelaysAndCollect(units, span);
    }

    /**
     * Ordnet jedem {@code MouseDownEvent} seine Beigaben über Objektidentität zu (nicht
     * Wertgleichheit) — vermeidet Kollisionen zwischen zwei wertgleichen Down-Events an
     * derselben Position. Bei gehaltener Taste entfällt der Selektor: Strg+Klick ginge beim
     * Auslösen per Aktion verloren (`docs/plan.md` §36).
     */
    private static Map<RawEvent.MouseDownEvent, RecordedEvent> indexByMouseDown(List<RecordedEvent> recording) {
        Map<RawEvent.MouseDownEvent, RecordedEvent> recordedDowns = new IdentityHashMap<>();
        Set<String> heldKeys = new HashSet<>();
        for (RecordedEvent recorded : recording) {
            switch (recorded.event()) {
                case RawEvent.KeyDownEvent kd -> heldKeys.add(kd.key());
                case RawEvent.KeyUpEvent ku -> heldKeys.remove(ku.key());
                case RawEvent.MouseDownEvent down -> recordedDowns.put(down, heldKeys.isEmpty()
                        ? recorded : new RecordedEvent(down, recorded.thumbnail(), null));
                default -> {
                }
            }
        }
        return recordedDowns;
    }

    // ---------------------------------------------------------------- Stufe 1: Hotkeys

    private static List<Unit> foldHotkeys(List<RawEvent> events) {
        List<Unit> result = new ArrayList<>();
        List<HeldModifier> held = new ArrayList<>();
        int i = 0;
        while (i < events.size()) {
            RawEvent e = events.get(i);
            if (e instanceof RawEvent.KeyDownEvent kd && MODIFIERS.contains(kd.key())) {
                // Sofort an der echten Position einfügen (nicht erst beim Loslassen) — sonst
                // verschiebt sich ein gehaltener Modifier hinter zwischenzeitliche
                // Nicht-Tasten-Ereignisse (z.B. Strg gedrückt halten + klicken).
                RawUnit unit = new RawUnit(kd);
                result.add(unit);
                held.add(new HeldModifier(kd.key(), unit));
                i++;
            } else if (e instanceof RawEvent.KeyUpEvent ku && MODIFIERS.contains(ku.key())) {
                HeldModifier match = removeMatching(held, ku.key());
                if (match == null || !match.participated) {
                    result.add(new RawUnit(ku));
                }
                // participated: der Press wurde beim Falten schon entfernt, der Release
                // wird stillschweigend mitverworfen.
                i++;
            } else if (e instanceof RawEvent.KeyDownEvent kd && !held.isEmpty()) {
                int j = i + 1;
                while (j < events.size() && events.get(j) instanceof RawEvent.KeyTypedEvent) {
                    j++;
                }
                if (j < events.size() && events.get(j) instanceof RawEvent.KeyUpEvent ku && ku.key().equals(kd.key())
                        && held.stream().anyMatch(m -> HOTKEY_TRIGGER_MODIFIERS.contains(m.key))) {
                    List<String> keys = new ArrayList<>();
                    for (HeldModifier m : held) {
                        keys.add(m.key);
                        if (!m.participated) {
                            m.participated = true;
                            result.removeIf(u -> u == m.downUnit);
                        }
                    }
                    keys.add(kd.key());
                    HotkeyAction action = new HotkeyAction();
                    action.keys = keys;
                    result.add(new ActionUnit(action, kd.timestamp(), ku.timestamp()));
                    i = j + 1;
                } else {
                    result.add(new RawUnit(e));
                    i++;
                }
            } else {
                result.add(new RawUnit(e));
                i++;
            }
        }
        return result;
    }

    private static HeldModifier removeMatching(List<HeldModifier> held, String key) {
        for (int i = held.size() - 1; i >= 0; i--) {
            if (held.get(i).key.equals(key)) {
                return held.remove(i);
            }
        }
        return null;
    }

    private static final class HeldModifier {
        final String key;
        final Unit downUnit;
        boolean participated;

        HeldModifier(String key, Unit downUnit) {
            this.key = key;
            this.downUnit = downUnit;
        }
    }

    // ------------------------------------------------------------- Stufe 2: TYPE_TEXT

    private static List<Unit> foldTypeText(List<Unit> units, boolean enabled) {
        if (!enabled) {
            return dropKeyTyped(units);
        }
        List<Unit> result = new ArrayList<>();
        List<CharCandidate> buffer = new ArrayList<>();
        int i = 0;
        while (i < units.size()) {
            CharCandidate candidate = matchCandidate(units, i);
            if (candidate != null) {
                if (!buffer.isEmpty()
                        && candidate.downTime - buffer.get(buffer.size() - 1).upTime > TYPE_TEXT_MAX_GAP_MS) {
                    flushTypeText(buffer, result);
                    buffer.clear();
                }
                buffer.add(candidate);
                i += candidate.consumed;
            } else {
                flushTypeText(buffer, result);
                buffer.clear();
                Unit u = units.get(i);
                if (!(u instanceof RawUnit(RawEvent.KeyTypedEvent ignored))) {
                    result.add(u);
                }
                i++;
            }
        }
        flushTypeText(buffer, result);
        return result;
    }

    private static List<Unit> dropKeyTyped(List<Unit> units) {
        List<Unit> result = new ArrayList<>();
        for (Unit u : units) {
            if (!(u instanceof RawUnit(RawEvent.KeyTypedEvent ignored))) {
                result.add(u);
            }
        }
        return result;
    }

    private static void flushTypeText(List<CharCandidate> buffer, List<Unit> result) {
        if (buffer.isEmpty()) {
            return;
        }
        if (buffer.size() >= TYPE_TEXT_MIN_LENGTH) {
            StringBuilder text = new StringBuilder();
            for (CharCandidate c : buffer) {
                text.append(c.character);
            }
            TypeTextAction action = new TypeTextAction();
            action.text = text.toString();
            result.add(new ActionUnit(action, buffer.get(0).downTime, buffer.get(buffer.size() - 1).upTime));
        } else {
            for (CharCandidate c : buffer) {
                result.addAll(c.rawUnits);
            }
        }
    }

    private static CharCandidate matchCandidate(List<Unit> units, int i) {
        List<Unit> consumed = new ArrayList<>();
        int idx = i;
        boolean shiftWrapped = false;

        if (unitAt(units, idx) instanceof RawUnit(RawEvent.KeyDownEvent shiftDown) && shiftDown.key().equals("SHIFT")) {
            shiftWrapped = true;
            consumed.add(units.get(idx));
            idx++;
        }

        if (!(unitAt(units, idx) instanceof RawUnit(RawEvent.KeyDownEvent kd))
                || MODIFIERS.contains(kd.key()) || isControlKey(kd.key())) {
            return null;
        }
        consumed.add(units.get(idx));
        idx++;

        if (!(unitAt(units, idx) instanceof RawUnit(RawEvent.KeyTypedEvent kt)) || !isPrintable(kt.character())) {
            return null;
        }
        idx++; // KeyTypedEvent selbst wird nie übernommen — kein eigener Aktionstyp dafür

        if (!(unitAt(units, idx) instanceof RawUnit(RawEvent.KeyUpEvent ku)) || !ku.key().equals(kd.key())) {
            return null;
        }
        consumed.add(units.get(idx));
        idx++;

        long downTime = kd.timestamp();
        long upTime = ku.timestamp();

        if (shiftWrapped) {
            if (!(unitAt(units, idx) instanceof RawUnit(RawEvent.KeyUpEvent shiftUp)) || !shiftUp.key().equals("SHIFT")) {
                return null;
            }
            consumed.add(units.get(idx));
            idx++;
            upTime = shiftUp.timestamp();
        }

        return new CharCandidate(kt.character(), downTime, upTime, consumed, idx - i);
    }

    private static boolean isControlKey(String key) {
        if (CONTROL_KEYS.contains(key)) {
            return true;
        }
        return key.length() >= 2 && key.charAt(0) == 'F' && key.chars().skip(1).allMatch(Character::isDigit);
    }

    private static boolean isPrintable(char c) {
        return c >= 0x20 && c != 0x7F;
    }

    private static Unit unitAt(List<Unit> units, int index) {
        return index >= 0 && index < units.size() ? units.get(index) : null;
    }

    private static final class CharCandidate {
        final char character;
        final long downTime;
        final long upTime;
        final List<Unit> rawUnits;
        final int consumed;

        CharCandidate(char character, long downTime, long upTime, List<Unit> rawUnits, int consumed) {
            this.character = character;
            this.downTime = downTime;
            this.upTime = upTime;
            this.rawUnits = rawUnits;
            this.consumed = consumed;
        }
    }

    // ------------------------------------------------------------------ Stufe 3: Maus

    private static List<Unit> foldMouseGestures(List<Unit> units,
                                                Map<RawEvent.MouseDownEvent, RecordedEvent> recordedDowns) {
        List<Unit> result = new ArrayList<>();
        ClickGesture previousClick = null;
        int i = 0;
        while (i < units.size()) {
            Unit u = units.get(i);
            if (u instanceof RawUnit(RawEvent.MouseDownEvent down)) {
                RecordedEvent recorded = recordedDowns.get(down);
                BufferedImage thumbnail = recorded.thumbnail();
                int j = i + 1;
                List<int[]> path = new ArrayList<>();
                path.add(new int[]{down.x(), down.y()});
                while (j < units.size() && units.get(j) instanceof RawUnit(RawEvent.MouseMoveEvent m)) {
                    path.add(new int[]{m.x(), m.y()});
                    j++;
                }
                if (j < units.size() && units.get(j) instanceof RawUnit(RawEvent.MouseUpEvent up)
                        && up.button() == down.button()) {
                    path.add(new int[]{up.x(), up.y()});
                    if (maxDistanceFromFirst(path) <= MIN_DRAG_DISTANCE_PX) {
                        ClickGesture merged = tryMergeDoubleClick(previousClick, down, up);
                        if (merged != null) {
                            result.set(result.size() - 1, new GestureUnit(merged));
                            previousClick = merged;
                        } else {
                            ClickGesture click = new ClickGesture(
                                    down.timestamp(), up.timestamp(), down.x(), down.y(), down.button(), 1, thumbnail,
                                    recorded.selector());
                            result.add(new GestureUnit(click));
                            previousClick = click;
                        }
                    } else {
                        previousClick = null;
                        List<int[]> simplified = PathSimplifier.simplify(path, DRAG_SIMPLIFY_EPSILON_PX);
                        int[] first = path.get(0);
                        int[] last = path.get(path.size() - 1);
                        result.add(new GestureUnit(new DragGesture(down.timestamp(), up.timestamp(),
                                first[0], first[1], last[0], last[1], simplified, down.button(), thumbnail)));
                    }
                    i = j + 1;
                } else {
                    previousClick = null;
                    result.add(new GestureUnit(new MouseDownGesture(down.timestamp(), down.x(), down.y(), down.button(), thumbnail)));
                    i++;
                }
            } else if (u instanceof RawUnit(RawEvent.MouseUpEvent up)) {
                previousClick = null;
                result.add(new GestureUnit(new MouseUpGesture(up.timestamp(), up.x(), up.y(), up.button())));
                i++;
            } else if (u instanceof RawUnit(RawEvent.MouseMoveEvent ignored)) {
                int j = i;
                List<int[]> path = new ArrayList<>();
                long start = -1;
                long end = -1;
                while (j < units.size() && units.get(j) instanceof RawUnit(RawEvent.MouseMoveEvent m)) {
                    if (path.isEmpty()) {
                        start = m.timestamp();
                    }
                    end = m.timestamp();
                    path.add(new int[]{m.x(), m.y()});
                    j++;
                }
                previousClick = null;
                List<int[]> simplified = PathSimplifier.simplify(path, MOVE_SIMPLIFY_EPSILON_PX);
                result.add(new GestureUnit(new MoveGesture(start, end, simplified)));
                i = j;
            } else {
                previousClick = null;
                result.add(u);
                i++;
            }
        }
        return result;
    }

    private static ClickGesture tryMergeDoubleClick(ClickGesture previous, RawEvent.MouseDownEvent down,
                                                      RawEvent.MouseUpEvent up) {
        if (previous == null || previous.count != 1 || previous.button != down.button()) {
            return null;
        }
        if (down.timestamp() - previous.end > DOUBLE_CLICK_TIME_MS) {
            return null;
        }
        if (distance(down.x(), down.y(), previous.x, previous.y) > DOUBLE_CLICK_DISTANCE_PX) {
            return null;
        }
        // Bewusst das Bild des ERSTEN Klicks: der früheste Screenshot, bevor irgendeine
        // Reaktion auf der Oberfläche sichtbar wurde (`docs/plan.md` §11).
        return new ClickGesture(previous.start, up.timestamp(), previous.x, previous.y, previous.button, 2,
                previous.thumbnail, null);
    }

    private static double maxDistanceFromFirst(List<int[]> path) {
        int[] first = path.get(0);
        double max = 0;
        for (int[] p : path) {
            max = Math.max(max, distance(p[0], p[1], first[0], first[1]));
        }
        return max;
    }

    private static double distance(int x1, int y1, int x2, int y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }

    private sealed interface Gesture {
    }

    private record ClickGesture(long start, long end, int x, int y, MouseButton button, int count,
                                 BufferedImage thumbnail, List<ElementLevel> selector) implements Gesture {
    }

    private record DragGesture(long start, long end, int fromX, int fromY, int toX, int toY,
                                List<int[]> path, MouseButton button, BufferedImage thumbnail) implements Gesture {
    }

    private record MoveGesture(long start, long end, List<int[]> path) implements Gesture {
    }

    private record MouseDownGesture(long start, int x, int y, MouseButton button, BufferedImage thumbnail) implements Gesture {
    }

    private record MouseUpGesture(long start, int x, int y, MouseButton button) implements Gesture {
    }

    // --------------------------------------------------- Stufe 4: verbleibende Tasten

    private static List<Unit> foldRemainingKeys(List<Unit> units) {
        List<Unit> result = new ArrayList<>();
        int i = 0;
        while (i < units.size()) {
            Unit u = units.get(i);
            if (u instanceof RawUnit(RawEvent.KeyDownEvent down)) {
                RawEvent.KeyUpEvent match = null;
                if (i + 1 < units.size()
                        && units.get(i + 1) instanceof RawUnit(RawEvent.KeyUpEvent up)
                        && up.key().equals(down.key())) {
                    match = up;
                }
                if (match != null) {
                    if (match.timestamp() - down.timestamp() <= HELD_KEY_THRESHOLD_MS) {
                        KeyPressAction action = new KeyPressAction();
                        action.key = down.key();
                        action.location = down.location();
                        result.add(new ActionUnit(action, down.timestamp(), match.timestamp()));
                    } else {
                        addKeyDown(result, down.key(), down.location(), down.timestamp());
                        addKeyUp(result, down.key(), down.location(), match.timestamp());
                    }
                    i += 2;
                } else {
                    // Aufnahmeende während gehaltener Taste -> einzelnes KEY_DOWN (Notausgang)
                    addKeyDown(result, down.key(), down.location(), down.timestamp());
                    i++;
                }
            } else if (u instanceof RawUnit(RawEvent.KeyUpEvent up)) {
                // KEY_UP ohne bekanntes KEY_DOWN (Aufnahme startete mitten in gehaltener Taste)
                addKeyUp(result, up.key(), up.location(), up.timestamp());
                i++;
            } else if (u instanceof RawUnit(RawEvent.ScrollEvent scroll)) {
                ScrollAction action = new ScrollAction();
                action.amount = scroll.amount();
                action.horizontal = scroll.horizontal();
                result.add(new ActionUnit(action, scroll.timestamp(), scroll.timestamp()));
                i++;
            } else {
                result.add(u);
                i++;
            }
        }
        return result;
    }

    private static void addKeyDown(List<Unit> result, String key, KeyLocation location, long timestamp) {
        KeyDownAction action = new KeyDownAction();
        action.key = key;
        action.location = location;
        result.add(new ActionUnit(action, timestamp, timestamp));
    }

    private static void addKeyUp(List<Unit> result, String key, KeyLocation location, long timestamp) {
        KeyUpAction action = new KeyUpAction();
        action.key = key;
        action.location = location;
        result.add(new ActionUnit(action, timestamp, timestamp));
    }

    // ------------------------------------------------- Koordinatenauflösung + Delays

    private static List<Unit> resolveMouseCoordinates(List<Unit> units, CoordinateMode mode, List<ScreenInfo> screens) {
        List<Unit> result = new ArrayList<>();
        for (Unit u : units) {
            if (u instanceof GestureUnit(Gesture g)) {
                result.add(resolveGesture(g, mode, screens));
            } else {
                result.add(u);
            }
        }
        return result;
    }

    private static Unit resolveGesture(Gesture g, CoordinateMode mode, List<ScreenInfo> screens) {
        return switch (g) {
            case ClickGesture c -> {
                ClickAction action = newClickAction(c);
                action.button = c.button();
                action.count = c.count();
                action.capturedThumbnail = c.thumbnail();
                assignPoint(action, mode, c.x(), c.y(), screens);
                yield new ActionUnit(action, c.start(), c.end());
            }
            case DragGesture d -> {
                DragAction action = new DragAction();
                action.button = d.button();
                action.duration = (int) (d.end() - d.start());
                action.capturedThumbnail = d.thumbnail();
                RelativePoint from = CoordinateConverter.toRelative(mode, d.fromX(), d.fromY(), screens);
                RelativePoint to = CoordinateConverter.toRelative(mode, d.toX(), d.toY(), screens);
                action.from = new double[]{from.x(), from.y()};
                action.to = new double[]{to.x(), to.y()};
                action.screen = from.screenIndex();
                action.path = toRelativePath(d.path(), mode, screens);
                yield new ActionUnit(action, d.start(), d.end());
            }
            case MoveGesture m -> {
                MoveAction action = new MoveAction();
                action.duration = (int) (m.end() - m.start());
                int[] firstPoint = m.path().get(0);
                action.screen = CoordinateConverter.toRelative(mode, firstPoint[0], firstPoint[1], screens).screenIndex();
                action.path = toRelativePath(m.path(), mode, screens);
                yield new ActionUnit(action, m.start(), m.end());
            }
            case MouseDownGesture md -> {
                MouseDownAction action = new MouseDownAction();
                action.button = md.button();
                action.capturedThumbnail = md.thumbnail();
                assignPoint(action, mode, md.x(), md.y(), screens);
                yield new ActionUnit(action, md.start(), md.start());
            }
            case MouseUpGesture mu -> {
                MouseUpAction action = new MouseUpAction();
                action.button = mu.button();
                assignPoint(action, mode, mu.x(), mu.y(), screens);
                yield new ActionUnit(action, mu.start(), mu.start());
            }
        };
    }

    /**
     * Per Aktion auslösbar ist nur ein einfacher Linksklick (`docs/plan.md` §36); beim
     * Verschmelzen zum Doppelklick entfällt der Selektor schon in {@link #tryMergeDoubleClick}.
     */
    private static ClickAction newClickAction(ClickGesture c) {
        if (c.selector() == null || c.button() != MouseButton.LEFT) {
            return new ClickAction();
        }
        ClickElementAction action = new ClickElementAction();
        action.element = c.selector();
        return action;
    }

    private static void assignPoint(PointerAction action, CoordinateMode mode, int x, int y, List<ScreenInfo> screens) {
        RelativePoint p = CoordinateConverter.toRelative(mode, x, y, screens);
        action.x = p.x();
        action.y = p.y();
        action.screen = p.screenIndex();
    }

    private static List<double[]> toRelativePath(List<int[]> path, CoordinateMode mode, List<ScreenInfo> screens) {
        List<double[]> result = new ArrayList<>(path.size());
        for (int[] p : path) {
            RelativePoint rp = CoordinateConverter.toRelative(mode, p[0], p[1], screens);
            result.add(new double[]{rp.x(), rp.y()});
        }
        return result;
    }

    /**
     * Wartezeiten ab Beginn der Aufnahme, zwischen den Schritten und bis zu ihrem Ende als {@code
     * WAIT} (`docs/plan.md` §41). Ohne {@code span} reicht die Aufnahme vom ersten bis zum letzten
     * Schritt — dann zählen nur die Zeiten dazwischen.
     */
    private static List<Action> assignDelaysAndCollect(List<Unit> units, Span span) {
        List<ActionUnit> steps = units.stream()
                .filter(ActionUnit.class::isInstance).map(ActionUnit.class::cast).toList();
        List<Action> actions = new ArrayList<>();
        if (steps.isEmpty()) {
            return actions;
        }
        long prevEnd = span == null ? steps.getFirst().start() : span.startedAt();
        for (ActionUnit step : steps) {
            step.action().delay = gap(prevEnd, step.start());
            actions.add(step.action());
            prevEnd = step.end();
        }
        int trailingPause = gap(prevEnd, span == null ? prevEnd : span.endedAt());
        if (trailingPause > 0) {
            WaitAction wait = new WaitAction();
            wait.delay = trailingPause;
            actions.add(wait);
        }
        return actions;
    }

    /** Wartezeit von {@code from} bis {@code to} in ms, nie negativ und höchstens {@link Integer#MAX_VALUE}. */
    private static int gap(long from, long to) {
        return Math.clamp(to - from, 0, Integer.MAX_VALUE);
    }

    // ------------------------------------------------------------------- Interne Einheiten

    private sealed interface Unit {
    }

    private record RawUnit(RawEvent event) implements Unit {
    }

    private record ActionUnit(Action action, long start, long end) implements Unit {
    }

    /** Beginn und Ende der Aufnahme (`docs/plan.md` §41). */
    private record Span(long startedAt, long endedAt) {
    }

    private record GestureUnit(Gesture gesture) implements Unit {
    }
}
