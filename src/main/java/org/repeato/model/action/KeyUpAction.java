package org.repeato.model.action;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.repeato.model.KeyLocation;

/** Gegenstück zu {@link KeyDownAction}: zuvor gehaltene Taste loslassen. */
public class KeyUpAction extends Action {
    public String key;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public KeyLocation location;
}
