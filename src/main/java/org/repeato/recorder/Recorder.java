package org.repeato.recorder;

import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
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
 *
 * <p>Die Callbacks kommen vom Hook-Thread, Auslesen und rückwirkendes Entfernen vom EDT —
 * deshalb sind alle Zugriffe auf die Ereignisliste {@code synchronized} (`docs/plan.md` §28).
 */
public final class Recorder implements InputSource.Listener {

    /**
     * Höchstalter des Klicks, den {@link #removeTrailingClick()} als Auslöser des Stopps
     * ansieht — älter ist er ein echter Schritt und bleibt (`docs/plan.md` §28).
     */
    static final long TRAILING_CLICK_MAX_AGE_MS = 2000;

    private final Clock clock;
    private final ScreenCapture screenCapture;
    private final RecorderConfig config;
    private final List<RawEvent> events = new ArrayList<>();
    private final List<BufferedImage> thumbnails = new ArrayList<>();
    /** Maustasten, deren {@code MOUSE_DOWN} aufgezeichnet und noch nicht losgelassen wurde. */
    private final Set<MouseButton> pressedButtons = EnumSet.noneOf(MouseButton.class);
    private volatile boolean suspended;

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

    public synchronized void reset() {
        events.clear();
        thumbnails.clear();
        pressedButtons.clear();
        hasLastSample = false;
    }

    public synchronized List<RawEvent> events() {
        return List.copyOf(events);
    }

    /**
     * Parallel zu {@link #events()}: das erfasste Bild an jedem Mouse-Down-Index, sonst
     * {@code null} — {@code List.copyOf} verträgt keine {@code null}-Elemente, deshalb hier
     * bewusst {@link Collections#unmodifiableList}.
     */
    public synchronized List<BufferedImage> thumbnails() {
        return Collections.unmodifiableList(new ArrayList<>(thumbnails));
    }

    /**
     * Entfernt rückwirkend die letzten {@code KeyDownEvent}s der angegebenen Tasten —
     * Selbstfilterung der eigenen Steuertasten (`docs/plan.md` §8): der Hotkey-Chord feuert
     * erst beim letzten Tastendruck, die vorherigen Tasten des Chords wurden bis dahin schon
     * normal aufgezeichnet. Sucht rückwärts und entfernt gezielt, ohne dazwischenliegende,
     * unbeteiligte Ereignisse anzutasten.
     */
    public synchronized void removeKeyDownEvents(Set<String> keys) {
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

    /**
     * Stummschaltung, solange die eigene Verwerfen-Rückfrage offen ist (`docs/plan.md` §28):
     * Klicks und Tasten darin gehören nicht in die Aufnahme.
     */
    public synchronized void setSuspended(boolean suspended) {
        this.suspended = suspended;
        hasLastSample = false;
    }

    /**
     * Entfernt rückwirkend die Klick-Geste, mit der die Aufnahme über die eigene Oberfläche
     * beendet wurde, samt der Anfahrt dorthin (`docs/plan.md` §28) — sonst endet das Makro
     * mit einem {@code MOUSE_DOWN} ohne Gegenstück auf dem Stopp-Knopf. Entfernt nur, wenn
     * zuletzt (von Bewegungen abgesehen) wirklich ein höchstens {@link
     * #TRAILING_CLICK_MAX_AGE_MS} alter Klick steht; im Zweifel bleibt alles unangetastet.
     */
    public synchronized void removeTrailingClick() {
        int i = skipMovesBackwards(events.size() - 1);
        MouseButton released = null;
        if (i >= 0 && events.get(i) instanceof RawEvent.MouseUpEvent up) {
            released = up.button();
            i = skipMovesBackwards(i - 1);
        }
        if (i < 0 || !(events.get(i) instanceof RawEvent.MouseDownEvent down)) {
            return;
        }
        if (released != null && released != down.button()) {
            return;
        }
        if (clock.millis() - down.timestamp() > TRAILING_CLICK_MAX_AGE_MS) {
            return;
        }
        int from = skipMovesBackwards(i - 1) + 1;
        events.subList(from, events.size()).clear();
        thumbnails.subList(from, thumbnails.size()).clear();
        pressedButtons.remove(down.button());
        hasLastSample = false;
    }

    /** Index des letzten Nicht-Bewegungs-Ereignisses ab {@code index} rückwärts, sonst {@code -1}. */
    private int skipMovesBackwards(int index) {
        int i = index;
        while (i >= 0 && events.get(i) instanceof RawEvent.MouseMoveEvent) {
            i--;
        }
        return i;
    }

    @Override
    public synchronized void onMouseMove(int x, int y) {
        if (suspended) {
            return;
        }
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
        if (suspended) {
            return;
        }
        // Screenshot bewusst außerhalb der Sperre — er kann dauern, und der EDT soll beim
        // Auslesen nicht darauf warten
        BufferedImage thumbnail = screenCapture.capture(x, y, config.thumbWidth(), config.thumbHeight());
        synchronized (this) {
            if (suspended) {
                return;
            }
            pressedButtons.add(button);
            addEvent(new RawEvent.MouseDownEvent(clock.millis(), x, y, button), thumbnail);
            hasLastSample = false;
        }
    }

    @Override
    public synchronized void onMouseUp(int x, int y, MouseButton button) {
        // Loslassen ohne aufgezeichnetes Drücken (verworfener Klick, Knopf der Rückfrage,
        // beim Start schon gedrückt) wäre bei der Wiedergabe ein verwaistes MOUSE_UP (§28)
        if (suspended || !pressedButtons.remove(button)) {
            return;
        }
        addEvent(new RawEvent.MouseUpEvent(clock.millis(), x, y, button), null);
        hasLastSample = false;
    }

    @Override
    public synchronized void onScroll(int amount, boolean horizontal) {
        recordUnlessSuspended(new RawEvent.ScrollEvent(clock.millis(), amount, horizontal));
    }

    @Override
    public synchronized void onKeyDown(String key, KeyLocation location) {
        recordUnlessSuspended(new RawEvent.KeyDownEvent(clock.millis(), key, location));
    }

    @Override
    public synchronized void onKeyUp(String key, KeyLocation location) {
        recordUnlessSuspended(new RawEvent.KeyUpEvent(clock.millis(), key, location));
    }

    @Override
    public synchronized void onKeyTyped(char character) {
        recordUnlessSuspended(new RawEvent.KeyTypedEvent(clock.millis(), character));
    }

    /** Für Ereignisse ohne eigenen Zustand (Scroll, Tasten): während der Stummschaltung verworfen. */
    private void recordUnlessSuspended(RawEvent event) {
        if (!suspended) {
            addEvent(event, null);
        }
    }

    private void addEvent(RawEvent event, BufferedImage thumbnail) {
        events.add(event);
        thumbnails.add(thumbnail);
    }
}
