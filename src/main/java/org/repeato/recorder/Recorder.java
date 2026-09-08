package org.repeato.recorder;

import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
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

    private final Clock clock;
    private final ScreenCapture screenCapture;
    private final RecorderConfig config;
    private final List<RawEvent> events = new ArrayList<>();
    private final List<BufferedImage> thumbnails = new ArrayList<>();

    private boolean hasLastSample;
    private long lastSampleTime;
    private int lastSampleX;
    private int lastSampleY;

    public Recorder(Clock clock) {
        this(clock, ScreenCapture.NONE);
    }

    /**
     * Screenshots (`docs/plan.md` §11) müssen vor der Klick-Reaktion aufgenommen werden —
     * einzig möglicher Zeitpunkt ist synchron in {@link #onMouseDown}, deshalb hier
     * injiziert statt erst beim {@link Compactor}.
     */
    public Recorder(Clock clock, ScreenCapture screenCapture) {
        this(clock, screenCapture, RecorderConfig.defaults());
    }

    /** Konfigurierbare Abtastschwelle und Ausschnittgröße aus {@code settings.json} (S9, `docs/plan.md` §15). */
    public Recorder(Clock clock, ScreenCapture screenCapture, RecorderConfig config) {
        this.clock = clock;
        this.screenCapture = screenCapture;
        this.config = config;
    }

    public void reset() {
        events.clear();
        thumbnails.clear();
        hasLastSample = false;
    }

    public List<RawEvent> events() {
        return List.copyOf(events);
    }

    /**
     * Parallel zu {@link #events()}: das erfasste Bild an jedem Mouse-Down-Index, sonst
     * {@code null} — {@code List.copyOf} verträgt keine {@code null}-Elemente, deshalb hier
     * bewusst {@link Collections#unmodifiableList}.
     */
    public List<BufferedImage> thumbnails() {
        return Collections.unmodifiableList(new ArrayList<>(thumbnails));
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
            int index = it.previousIndex();
            RawEvent e = it.previous();
            if (e instanceof RawEvent.KeyDownEvent kd && remaining.remove(kd.key())) {
                it.remove();
                thumbnails.remove(index);
            }
        }
    }

    @Override
    public void onMouseMove(int x, int y) {
        long now = clock.millis();
        if (hasLastSample) {
            long elapsed = now - lastSampleTime;
            double distance = Math.hypot(x - lastSampleX, y - lastSampleY);
            if (elapsed < config.sampleIntervalMs() && distance <= config.sampleDistancePx()) {
                return;
            }
        }
        hasLastSample = true;
        lastSampleTime = now;
        lastSampleX = x;
        lastSampleY = y;
        addEvent(new RawEvent.MouseMoveEvent(now, x, y), null);
    }

    @Override
    public void onMouseDown(int x, int y, MouseButton button) {
        BufferedImage thumbnail = screenCapture.capture(x, y, config.thumbWidth(), config.thumbHeight());
        addEvent(new RawEvent.MouseDownEvent(clock.millis(), x, y, button), thumbnail);
        hasLastSample = false;
    }

    @Override
    public void onMouseUp(int x, int y, MouseButton button) {
        addEvent(new RawEvent.MouseUpEvent(clock.millis(), x, y, button), null);
        hasLastSample = false;
    }

    @Override
    public void onScroll(int amount, boolean horizontal) {
        addEvent(new RawEvent.ScrollEvent(clock.millis(), amount, horizontal), null);
    }

    @Override
    public void onKeyDown(String key, KeyLocation location) {
        addEvent(new RawEvent.KeyDownEvent(clock.millis(), key, location), null);
    }

    @Override
    public void onKeyUp(String key, KeyLocation location) {
        addEvent(new RawEvent.KeyUpEvent(clock.millis(), key, location), null);
    }

    @Override
    public void onKeyTyped(char character) {
        addEvent(new RawEvent.KeyTypedEvent(clock.millis(), character), null);
    }

    private void addEvent(RawEvent event, BufferedImage thumbnail) {
        events.add(event);
        thumbnails.add(thumbnail);
    }
}
