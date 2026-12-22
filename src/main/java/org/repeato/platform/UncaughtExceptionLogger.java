package org.repeato.platform;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loggt jede Exception, die sonst niemand fängt, auch auf dem EDT (`docs/plan.md` §43). Meldet
 * bewusst nichts an den Nutzer: Ein Dialog von hier aus kann bei einem Fehler im Zeichnen eine
 * Dialogflut auslösen.
 */
public final class UncaughtExceptionLogger implements Thread.UncaughtExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(UncaughtExceptionLogger.class);

    @Override
    public void uncaughtException(Thread thread, Throwable e) {
        log.error("Unbehandelter Fehler im Thread {}", thread.getName(), e);
    }
}
