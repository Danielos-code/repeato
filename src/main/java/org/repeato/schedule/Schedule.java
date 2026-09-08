package org.repeato.schedule;

import java.util.ArrayList;
import java.util.List;

/** Wurzelobjekt von {@code schedule.json} (`docs/plan.md` §13) — getrennt von der Makrodatei. */
public class Schedule {

    public int formatVersion;
    public List<ScheduleEntry> entries = new ArrayList<>();
}
