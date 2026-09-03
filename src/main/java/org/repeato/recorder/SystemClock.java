package org.repeato.recorder;

/** Produktiv-Implementierung von {@link Clock} über {@code System.currentTimeMillis()}. */
public final class SystemClock implements Clock {

    @Override
    public long millis() {
        return System.currentTimeMillis();
    }
}
