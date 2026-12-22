package org.repeato.platform;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.Test;
import org.repeato.LogCapture;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Globaler Handler für sonst ungefangene Exceptions (`docs/plan.md` §43, KI-9). */
class UncaughtExceptionLoggerTest {

    @Test
    void loggtThreadnameUndExceptionAlsError() {
        Thread thread = new Thread(() -> { }, "repeato-test-thread");
        IllegalStateException failure = new IllegalStateException("unerwartet");

        try (LogCapture logs = LogCapture.of(UncaughtExceptionLogger.class)) {
            new UncaughtExceptionLogger().uncaughtException(thread, failure);

            List<ILoggingEvent> events = logs.events();
            assertEquals(1, events.size());
            ILoggingEvent event = events.get(0);
            assertEquals(Level.ERROR, event.getLevel());
            assertTrue(event.getFormattedMessage().contains("repeato-test-thread"), event.getFormattedMessage());
            assertNotNull(event.getThrowableProxy(), "Stacktrace muss im Log stehen");
            assertEquals(IllegalStateException.class.getName(), event.getThrowableProxy().getClassName());
        }
    }
}
