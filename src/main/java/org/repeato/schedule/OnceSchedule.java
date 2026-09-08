package org.repeato.schedule;

import java.time.LocalDate;

/** Einmaliger Start an einem bestimmten Datum (`docs/plan.md` §13). */
public final class OnceSchedule extends ScheduleEntry {

    public LocalDate date;
}
