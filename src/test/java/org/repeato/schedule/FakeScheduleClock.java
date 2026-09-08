package org.repeato.schedule;

import java.time.ZonedDateTime;

/** Einspeisbare {@link ScheduleClock}-Attrappe für {@link SchedulerTest} (`docs/plan.md` §18). */
final class FakeScheduleClock implements ScheduleClock {

    private ZonedDateTime now;

    void set(ZonedDateTime now) {
        this.now = now;
    }

    @Override
    public ZonedDateTime now() {
        return now;
    }
}
