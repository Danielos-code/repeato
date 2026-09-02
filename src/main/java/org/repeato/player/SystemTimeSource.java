package org.repeato.player;

/** Produktiv-Implementierung von {@link TimeSource} über {@code Thread.sleep}. */
public final class SystemTimeSource implements TimeSource {

    @Override
    public void sleep(long millis) throws InterruptedException {
        if (millis > 0) {
            Thread.sleep(millis);
        }
    }
}
