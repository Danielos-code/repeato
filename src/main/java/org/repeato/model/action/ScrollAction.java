package org.repeato.model.action;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Mausrad. Negatives {@code amount} = nach unten. */
public class ScrollAction extends Action {
    public int amount;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public Boolean horizontal;
}
