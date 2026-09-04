package org.repeato.control;

import org.repeato.model.MouseButton;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Unterdrückt Ereignisse, die der {@code Player} selbst gerade gesendet hat, bevor sie den
 * Aufnahme-/Hotkey-Pfad erreichen (`docs/plan.md` §9 „Echo-Unterdrückung"). Ohne das könnte
 * eine laufende Wiedergabe ihren eigenen Not-Aus auslösen oder sich selbst aufzeichnen.
 *
 * <p>{@code expect} wird vom Wiedergabe-Thread aufgerufen (kurz bevor die reale Aktion
 * gesendet wird), {@code consume} vom Hook-Thread — deshalb threadsicher. Fenster bewusst
 * großzügig (Standard 500 ms): ein zu kurzes Fenster wäre das gefährlichere Versagen, weil
 * ein verpasstes Echo den Not-Aus fälschlich auslösen kann.
 */
public final class EchoSuppressor {

    private final LongSupplier clock;
    private final long windowMillis;
    private final ConcurrentHashMap<Object, Deque<Long>> expected = new ConcurrentHashMap<>();

    public EchoSuppressor(LongSupplier clock, long windowMillis) {
        this.clock = clock;
        this.windowMillis = windowMillis;
    }

    public void expect(Object key) {
        Deque<Long> deadlines = expected.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deadlines) {
            deadlines.addLast(clock.getAsLong() + windowMillis);
        }
    }

    public boolean consume(Object key) {
        Deque<Long> deadlines = expected.get(key);
        if (deadlines == null) {
            return false;
        }
        synchronized (deadlines) {
            long now = clock.getAsLong();
            Long deadline;
            while ((deadline = deadlines.peekFirst()) != null && deadline < now) {
                deadlines.pollFirst();
            }
            if (deadline == null) {
                return false;
            }
            deadlines.pollFirst();
            return true;
        }
    }

    /** Schlüssel für einen Tastendruck/-loslass — Robot-Tastencode, nicht der kanonische Name. */
    public record KeyEcho(boolean down, int keyCode) {
    }

    /** Schlüssel für eine Maustasten-Aktion. */
    public record ButtonEcho(boolean down, MouseButton button) {
    }
}
