package org.repeato.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.repeato.model.action.Action;

import java.time.OffsetDateTime;
import java.util.List;

/** Kopfdaten plus Aktionsliste einer Makrodatei (`docs/plan.md` §5). */
public class Macro {

    public int formatVersion;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public String description;

    public OffsetDateTime createdAt;

    public CoordinateMode coordinateMode;

    public boolean typeTextCompaction = true;

    public List<ScreenInfo> recordedScreens;

    public List<Action> actions;
}
