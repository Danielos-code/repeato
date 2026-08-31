package org.repeato.model.action;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.repeato.model.KeyLocation;

/** Taste gedrückt halten (Spiele, Sonderfälle), ohne sie sofort loszulassen. */
public class KeyDownAction extends Action {
    public String key;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public KeyLocation location;
}
