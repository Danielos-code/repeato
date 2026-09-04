package org.repeato.recorder;

import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Set;

/**
 * Sammelt rohe Eingabeereignisse ein (`docs/plan.md` §8) — der Callback bleibt dumm und
 * schnell, jede Verdichtung zu semantischen Aktionen passiert erst später im {@link
 * Compactor}. Einzige Entscheidung, die hier schon fällt: die Abtastschwelle für
 * Mausbewegung (15 ms ODER 5 px), weil sie sonst jedes Pixel-Zittern des Sensors
 * mitschreiben würde.
 */
public final class Recorder implements InputSource.Listener {

    private static final long MIN_SAMPLE_INTERVAL_MS = 15;
    private static final int MIN_SAMPLE_DISTANCE_PX = 5;

    private final Clock clock;
    private final List<RawEvent> events = new ArrayList<>();

    private boolean hasLastSample;
    private long lastSampleTime;
    private int lastSampleX;
    private int lastSampleY;

    public Recorder(Clock clock) {
        this.clock = clock;
    }

    public void reset() {
        events.clear();
        hasLastSample = false;
    }

    public List<RawEvent> events() {
        return List.copyOf(events);
    }

    /**
     * Entfernt rückwirkend die letzten {@code KeyDownEvent}s der angegebenen Tasten —
     * Selbstfilterung der eigenen Steuertasten (`docs/plan.md` §8): der Hotkey-Chord feuert
     * erst beim letzten Tastendruck, die vorherigen Tasten des Chords wurden bis dahin schon
     * normal aufgezeichnet. Sucht rückwärts und entfernt gezielt, ohne dazwischenliegende,
     * unbeteiligte Ereignisse anzutasten.
     */
    public void removeKeyDownEvents(Set<String> keys) {
        Set<String> remaining = new HashSet<>(keys);
        ListIterator<RawEvent> it = events.listIterator(events.size());
        while (it.hasPrevious() && !remaining.isEmpty()) {
            RawEvent e = it.previous();
            if (e instanceof RawEvent.KeyDownEvent kd && remaining.remove(kd.key())) {
                it.remove();
            }
        }
    }

    @Override
    public void onMouseMove(int x, int y) {
        long now = clock.millis();
        if (hasLastSample) {
            long elapsed = now - lastSampleTime;
            double distance = Math.hypot(x - lastSampleX, y - lastSampleY);
            if (elapsed < MIN_SAMPLE_INTERVAL_MS && distance <= MIN_SAMPLE_DISTANCE_PX) {
                return;
            }
        }
        hasLastSample = true;
        lastSampleTime = now;
        lastSampleX = x;
        lastSampleY = y;
        events.add(new RawEvent.MouseMoveEvent(now, x, y));
    }

    @Override
    public void onMouseDown(int x, int y, MouseButton button) {
        events.add(new RawEvent.MouseDownEvent(clock.millis(), x, y, button));
        hasLastSample = false;
    }

    @Override
    public void onMouseUp(int x, int y, MouseButton button) {
        events.add(new RawEvent.MouseUpEvent(clock.millis(), x, y, button));
        hasLastSample = false;
    }

    @Override
    public void onScroll(int amount, boolean horizontal) {
        events.add(new RawEvent.ScrollEvent(clock.millis(), amount, horizontal));
    }

    @Override
    public void onKeyDown(String key, KeyLocation location) {
        events.add(new RawEvent.KeyDownEvent(clock.millis(), key, location));
    }

    @Override
    public void onKeyUp(String key, KeyLocation location) {
        events.add(new RawEvent.KeyUpEvent(clock.millis(), key, location));
    }

    @Override
    public void onKeyTyped(char character) {
        events.add(new RawEvent.KeyTypedEvent(clock.millis(), character));
    }
}
