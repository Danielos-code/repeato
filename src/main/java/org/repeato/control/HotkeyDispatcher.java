package org.repeato.control;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Erkennt die drei globalen Hotkey-Chords (`docs/plan.md` §10) anhand des aktuell physisch
 * gehaltenen Tastensatzes — feuert exakt einmal pro Set-Treffer, kein Buffering und kein
 * Timeout.
 *
 * <p>Bewusst gegen ein proaktives „erst zurückhalten, dann entscheiden" entschieden: das
 * würde bei gewöhnlichen Aufnahmen wie „Strg gedrückt halten und klicken" (Abnahmepunkt 7,
 * S3) die Reihenfolge verfälschen, weil einzelne Chord-Tasten (z. B. `CTRL`) auf unbestimmte
 * Zeit zurückgehalten würden. Diese Klasse verzögert nie — sie feuert nur bei exaktem Treffer
 * und meldet die beteiligten Tasten zur **nachträglichen** Bereinigung zurück (siehe
 * {@code Recorder#removeKeyDownEvents} und {@link ControlCenter}).
 */
public final class HotkeyDispatcher {

    private Map<ControlAction, Set<String>> bindings;
    private final Map<ControlAction, Runnable> handlers = new EnumMap<>(ControlAction.class);
    private final Set<String> held = new LinkedHashSet<>();

    public HotkeyDispatcher(Map<ControlAction, Set<String>> bindings) {
        this.bindings = Map.copyOf(bindings);
    }

    public void on(ControlAction action, Runnable handler) {
        handlers.put(action, handler);
    }

    /**
     * Ersetzt die Bindungen zur Laufzeit (Einstellungen-Dialog, `docs/plan.md` §15) — bereits
     * gehaltene Tasten bleiben unangetastet, ein noch offener Chord auf den alten Bindungen
     * feuert danach also nicht mehr nach.
     */
    public void rebind(Map<ControlAction, Set<String>> bindings) {
        this.bindings = Map.copyOf(bindings);
    }

    /**
     * @return die exakten Tasten des gefeuerten Chords, sonst leer. Der Aufrufer nutzt das
     * Ergebnis, um bereits durchgereichte Ereignisse rückwirkend aus der Aufnahme zu
     * entfernen und die folgenden Loslass-Ereignisse zu unterdrücken.
     */
    public Optional<Set<String>> onKeyDown(String key) {
        boolean wasNew = held.add(key);
        if (!wasNew) {
            return Optional.empty(); // OS-Auto-Repeat der gehaltenen Taste ignorieren
        }
        for (Map.Entry<ControlAction, Set<String>> entry : bindings.entrySet()) {
            if (held.equals(entry.getValue())) {
                Runnable handler = handlers.get(entry.getKey());
                if (handler != null) {
                    handler.run();
                }
                return Optional.of(Set.copyOf(held));
            }
        }
        return Optional.empty();
    }

    public void onKeyUp(String key) {
        held.remove(key);
    }
}
