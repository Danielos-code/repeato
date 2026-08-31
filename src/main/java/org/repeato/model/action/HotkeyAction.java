package org.repeato.model.action;

import java.util.List;

/** Tastenkombination, z. B. {@code ["CTRL","C"]}. Aus KEY_DOWN/KEY_UP-Folgen gefaltet. */
public class HotkeyAction extends Action {
    public List<String> keys;
}
