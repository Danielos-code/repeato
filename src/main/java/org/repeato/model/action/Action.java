package org.repeato.model.action;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import org.repeato.model.CoordinateMode;

import java.awt.image.BufferedImage;

/**
 * Basistyp der offenen Aktions-Registry (`docs/plan.md` §5, Architekturregel 3). Neue
 * Typen kommen additiv über einen weiteren {@link JsonSubTypes.Type}-Eintrag dazu, ohne
 * bestehende Dateien ungültig zu machen.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = MoveAction.class, name = "MOVE"),
        @JsonSubTypes.Type(value = ClickAction.class, name = "CLICK"),
        @JsonSubTypes.Type(value = DragAction.class, name = "DRAG"),
        @JsonSubTypes.Type(value = ScrollAction.class, name = "SCROLL"),
        @JsonSubTypes.Type(value = MouseDownAction.class, name = "MOUSE_DOWN"),
        @JsonSubTypes.Type(value = MouseUpAction.class, name = "MOUSE_UP"),
        @JsonSubTypes.Type(value = KeyPressAction.class, name = "KEY_PRESS"),
        @JsonSubTypes.Type(value = KeyDownAction.class, name = "KEY_DOWN"),
        @JsonSubTypes.Type(value = KeyUpAction.class, name = "KEY_UP"),
        @JsonSubTypes.Type(value = HotkeyAction.class, name = "HOTKEY"),
        @JsonSubTypes.Type(value = TypeTextAction.class, name = "TYPE_TEXT"),
        @JsonSubTypes.Type(value = WaitAction.class, name = "WAIT"),
        @JsonSubTypes.Type(value = RunMacroAction.class, name = "RUN_MACRO"),
        @JsonSubTypes.Type(value = ClickElementAction.class, name = "CLICK_ELEMENT"),
})
public abstract class Action {

    /** Wartezeit vor dieser Aktion in ms, gemessen ab dem Ende der vorherigen (`docs/plan.md` §7). */
    public int delay;

    /** Überschreibt den makroweiten Koordinatenmodus für diese eine Aktion. */
    public CoordinateMode coordinateMode;

    /** Dateiname des Klick-Screenshots im `.thumbs`-Nebenordner, falls vorhanden. */
    public String thumb;

    /**
     * Vom {@code Compactor} aus der Aufnahme übernommenes Bild, bevor es einen Dateinamen
     * hat (`docs/plan.md` §11) — reiner Transportkanal bis zum {@code Store}, der es als PNG
     * ablegt und dabei {@link #thumb} setzt. Nie serialisiert.
     */
    @JsonIgnore
    public BufferedImage capturedThumbnail;
}
