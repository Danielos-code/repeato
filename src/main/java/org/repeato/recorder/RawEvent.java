package org.repeato.recorder;

import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;

/**
 * Rohes, unverdichtetes Eingabeereignis (`docs/plan.md` §8). Lebt nur zwischen {@link
 * Recorder} und {@link Compactor} im Speicher — anders als {@link org.repeato.model.action.Action}
 * nie serialisiert, deshalb bewusst als Records statt mutabler Felder (Architekturregel 3
 * gilt nur für die offene Aktions-Registry, nicht hierfür).
 */
public sealed interface RawEvent {

    long timestamp();

    record MouseMoveEvent(long timestamp, int x, int y) implements RawEvent {
    }

    record MouseDownEvent(long timestamp, int x, int y, MouseButton button) implements RawEvent {
    }

    record MouseUpEvent(long timestamp, int x, int y, MouseButton button) implements RawEvent {
    }

    record ScrollEvent(long timestamp, int amount, boolean horizontal) implements RawEvent {
    }

    record KeyDownEvent(long timestamp, String key, KeyLocation location) implements RawEvent {
    }

    record KeyUpEvent(long timestamp, String key, KeyLocation location) implements RawEvent {
    }

    /** Vom Betriebssystem/Layout aufgelöstes Zeichen — Grundlage für `TYPE_TEXT` (`docs/plan.md` §5). */
    record KeyTypedEvent(long timestamp, char character) implements RawEvent {
    }
}
