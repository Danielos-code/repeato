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

    /** Flache Kopie mit denselben Kopfdaten — für den Schritt-Editor, der nur {@code actions} ersetzt. */
    public Macro copy() {
        Macro copy = new Macro();
        copy.formatVersion = formatVersion;
        copy.description = description;
        copy.createdAt = createdAt;
        copy.coordinateMode = coordinateMode;
        copy.typeTextCompaction = typeTextCompaction;
        copy.recordedScreens = recordedScreens;
        copy.actions = actions;
        return copy;
    }
}
