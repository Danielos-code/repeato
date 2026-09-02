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

    void interruptAtCall(int callIndex, Runnable onInterrupt) {
        this.interruptAtCall = callIndex;
        this.onInterrupt = onInterrupt;
    }

    @Override
    public void sleep(long millis) throws InterruptedException {
        sleeps.add(millis);
        if (sleeps.size() == interruptAtCall) {
            if (onInterrupt != null) {
                onInterrupt.run();
            }
            throw new InterruptedException();
        }
    }
}
