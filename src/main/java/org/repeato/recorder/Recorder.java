package org.repeato.recorder;

import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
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

    /**
     * Mindestdauer eines Stillstands der Maus, ab dem {@link #removeTrailingClick()} die
     * Bewegung als Anfahrt zum Stopp-Knopf ansieht (`docs/plan.md` §41).
     */
    static final long APPROACH_STANDSTILL_MS = 500;

    /** Marke für „nicht gesetzt" bei {@link #stoppedAt} und {@link #trailingCutAt}. */
    private static final long UNSET = -1;

    private final Clock clock;
    private final ScreenCapture screenCapture;
    private final RecorderConfig config;
    private final ElementProbe elementProbe;
    private final List<Entry> entries = new ArrayList<>();
    /** Maustasten, deren {@code MOUSE_DOWN} aufgezeichnet und noch nicht losgelassen wurde. */
    private final Set<MouseButton> pressedButtons = EnumSet.noneOf(MouseButton.class);
    private volatile boolean suspended;
    private long startedAt;
    private long stoppedAt = UNSET;
    /** Zeitpunkt des ersten von {@link #removeTrailingClick()} gestrichenen Ereignisses. */
    private long trailingCutAt = UNSET;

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
        this(clock, screenCapture, config, ElementProbe.NONE);
    }

    /** Zusätzlich mit Suche nach dem angeklickten Bedienelement (`docs/plan.md` §36, S22). */
    public Recorder(Clock clock, ScreenCapture screenCapture, RecorderConfig config, ElementProbe elementProbe) {
        this.clock = clock;
        this.screenCapture = screenCapture;
        this.config = config;
        this.elementProbe = elementProbe;
        this.startedAt = clock.millis();
    }

    public synchronized void reset() {
        entries.clear();
        pressedButtons.clear();
        hasLastSample = false;
        startedAt = clock.millis();
        stoppedAt = UNSET;
        trailingCutAt = UNSET;
    }

    /** Hält den Stopp-Zeitpunkt fest, das Ende der Pause nach dem letzten Schritt (`docs/plan.md` §41). */
    public synchronized void stop() {
        stoppedAt = clock.millis();
    }

    /** Beginn der Aufnahme: Anlegen oder letztes {@link #reset()}. */
    public synchronized long startedAt() {
        return startedAt;
    }

    /**
     * Ende der Aufnahme (`docs/plan.md` §41): der Beginn der gestrichenen Stopp-Geste, sonst
     * der Zeitpunkt von {@link #stop()}, vor dem Stopp die aktuelle Zeit.
     */
    public synchronized long endedAt() {
        if (trailingCutAt != UNSET) {
            return trailingCutAt;
        }
        return stoppedAt != UNSET ? stoppedAt : clock.millis();
    }

    public synchronized List<RawEvent> events() {
        return entries.stream().map(Entry::event).toList();
    }

    /**
     * Die Aufnahme samt Screenshots und Selektoren. Wartet auf noch laufende Elementsuchen,
     * höchstens bis zum Ende ihres Zeitbudgets — außerhalb der Sperre, damit der Hook-Thread
     * weiterläuft.
     */
    public List<RecordedEvent> recording() {
        List<Entry> snapshot;
        synchronized (this) {
            snapshot = List.copyOf(entries);
        }
        return snapshot.stream().map(Entry::resolve).toList();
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
        ListIterator<Entry> it = entries.listIterator(entries.size());
        while (it.hasPrevious() && !remaining.isEmpty()) {
            if (it.previous().event() instanceof RawEvent.KeyDownEvent kd && remaining.remove(kd.key())) {
                it.remove();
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
     * Als Anfahrt gilt nur die Bewegung seit dem letzten Stillstand (§41).
     */
    public synchronized void removeTrailingClick() {
        int i = skipMovesBackwards(entries.size() - 1);
        MouseButton released = null;
        if (i >= 0 && entries.get(i).event() instanceof RawEvent.MouseUpEvent up) {
            released = up.button();
            i = skipMovesBackwards(i - 1);
        }
        if (i < 0 || !(entries.get(i).event() instanceof RawEvent.MouseDownEvent down)) {
            return;
        }
        if (released != null && released != down.button()) {
            return;
        }
        if (clock.millis() - down.timestamp() > TRAILING_CLICK_MAX_AGE_MS) {
            return;
        }
        int from = approachStart(i);
        trailingCutAt = entries.get(from).event().timestamp();
        entries.subList(from, entries.size()).clear();
        pressedButtons.remove(down.button());
        hasLastSample = false;
    }

    /**
     * Index, ab dem vor dem Klick bei {@code clickIndex} gestrichen wird: die Bewegungen davor
     * bis einschließlich der ersten nach einem Stillstand von {@link #APPROACH_STANDSTILL_MS}.
     * Der Abstand zwischen letzter Bewegung und Klick zählt nicht — wer auf dem Knopf
     * verharrt, behielte sonst die Anfahrt (`docs/plan.md` §41).
     */
    private int approachStart(int clickIndex) {
        int from = clickIndex;
        while (from > 0 && entries.get(from - 1).event() instanceof RawEvent.MouseMoveEvent move) {
            from--;
            boolean afterStandstill = from == 0
                    || move.timestamp() - entries.get(from - 1).event().timestamp() >= APPROACH_STANDSTILL_MS;
            if (afterStandstill) {
                break;
            }
        }
        return from;
    }

    /** Index des letzten Nicht-Bewegungs-Ereignisses ab {@code index} rückwärts, sonst {@code -1}. */
    private int skipMovesBackwards(int index) {
        int i = index;
        while (i >= 0 && entries.get(i).event() instanceof RawEvent.MouseMoveEvent) {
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
        addEvent(new RawEvent.MouseMoveEvent(now, x, y));
    }

    @Override
    public void onMouseDown(int x, int y, MouseButton button) {
        if (suspended) {
            return;
        }
        // Zuerst die Suche anstoßen: Sie muss das Element sehen, bevor die Oberfläche reagiert
        ElementProbe.Pending element = button == MouseButton.LEFT ? elementProbe.start(x, y) : null;
        // Screenshot bewusst außerhalb der Sperre — er kann dauern, und der EDT soll beim
        // Auslesen nicht darauf warten
        BufferedImage thumbnail = screenCapture.capture(x, y, config.thumbWidth(), config.thumbHeight());
        synchronized (this) {
            if (suspended) {
                return;
            }
            pressedButtons.add(button);
            trailingCutAt = UNSET;
            entries.add(new Entry(new RawEvent.MouseDownEvent(clock.millis(), x, y, button), thumbnail, element));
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
        addEvent(new RawEvent.MouseUpEvent(clock.millis(), x, y, button));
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
            addEvent(event);
        }
    }

    /** Jedes neue Ereignis hebt eine frühere gestrichene Stopp-Geste als Ende auf („Weiter aufnehmen", §28). */
    private void addEvent(RawEvent event) {
        trailingCutAt = UNSET;
        entries.add(new Entry(event, null, null));
    }

    /** Ein Ereignis mit seinen Beigaben — die Elementsuche kann noch laufen. */
    private record Entry(RawEvent event, BufferedImage thumbnail, ElementProbe.Pending element) {
        RecordedEvent resolve() {
            return new RecordedEvent(event, thumbnail, element == null ? null : element.await());
        }
    }
}
