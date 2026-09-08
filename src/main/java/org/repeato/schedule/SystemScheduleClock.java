package org.repeato.schedule;

import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Produktive {@link ScheduleClock} — echte Systemzeit in der lokalen Zeitzone. */
public class SystemScheduleClock implements ScheduleClock {

    @Override
    public ZonedDateTime now() {
        return ZonedDateTime.now(ZoneId.systemDefault());
    }
}
