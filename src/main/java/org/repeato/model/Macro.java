package org.repeato.model;

import org.repeato.model.action.Action;

import java.time.OffsetDateTime;
import java.util.List;

/** Kopfdaten plus Aktionsliste einer Makrodatei (`docs/plan.md` §5). */
public class Macro {

    public int formatVersion;
    public String description;

    public OffsetDateTime createdAt;

    public CoordinateMode coordinateMode;

    public boolean typeTextCompaction = true;

    public List<ScreenInfo> recordedScreens;

    public List<Action> actions;
}
