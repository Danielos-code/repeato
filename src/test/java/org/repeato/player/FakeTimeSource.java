package org.repeato.player;

import java.util.ArrayList;
import java.util.List;

/**
 * Einspeisbare {@link TimeSource}-Attrappe: wartet nie wirklich, protokolliert nur die
 * angeforderten Wartezeiten. Kann so konfiguriert werden, dass ein bestimmter Aufruf eine
 * {@link InterruptedException} wirft — simuliert einen Not-Aus, der die Wiedergabe mitten
 * in einer Wartezeit unterbricht, ohne dass der Test real warten muss (`docs/plan.md` §18).
 */
class FakeTimeSource implements TimeSource {

    final List<Long> sleeps = new ArrayList<>();

    private int interruptAtCall = -1;
    private Runnable onInterrupt;
    private int runAtCall = -1;
    private Runnable toRun;

    void interruptAtCall(int callIndex, Runnable onInterrupt) {
        this.interruptAtCall = callIndex;
        this.onInterrupt = onInterrupt;
    }

    /** Wie {@link #interruptAtCall}, aber ohne die Wartezeit selbst abzubrechen — z. B. um mitten in der Wiedergabe {@code requestPause()} auszulösen. */
    void runOnCall(int callIndex, Runnable toRun) {
        this.runAtCall = callIndex;
        this.toRun = toRun;
    }

    /** Fiktive Uhr: vergeht nur durch {@link #sleep}, Arbeit dazwischen kostet keine Zeit. */
    @Override
    public long millis() {
        return sleeps.stream().mapToLong(Long::longValue).sum();
    }

    @Override
    public void sleep(long millis) throws InterruptedException {
        sleeps.add(millis);
        if (sleeps.size() == runAtCall) {
            toRun.run();
        }
        if (sleeps.size() == interruptAtCall) {
            if (onInterrupt != null) {
                onInterrupt.run();
            }
            throw new InterruptedException();
        }
    }
}
