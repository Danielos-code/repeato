package org.repeato.model.action;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.repeato.model.KeyLocation;

/** Einzelne physische Taste (inkl. Steuertasten), gedrückt und sofort wieder losgelassen. */
public class KeyPressAction extends Action {
    public String key;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public KeyLocation location;
}
