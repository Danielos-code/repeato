package org.repeato.schedule;

import java.time.DayOfWeek;
import java.util.Set;

/** Wöchentlicher Start an bestimmten Wochentagen zur selben Uhrzeit (`docs/plan.md` §13). */
public final class WeeklySchedule extends ScheduleEntry {

    public Set<DayOfWeek> daysOfWeek;
}
