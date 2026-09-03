package org.repeato.recorder;

import org.repeato.model.KeyLocation;
import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;

import java.util.List;

/**
 * Eingabe-Schnittstelle der Aufnahme (Architekturregel 2, `docs/plan.md` §4). Reine
 * Übersetzung von Systemereignissen in {@link Listener}-Aufrufe, keine Entscheidungslogik
 * (Architekturregel 4) — die einzige Implementierung im Produktivbetrieb ist
 * {@code JNativeHookInputSource}, Tests laufen gegen eine Attrappe.
 */
public interface InputSource {

    void start(Listener listener);

    void stop();

    /** Aktuelles Monitor-Setup, für `recordedScreens` und die Koordinatenumrechnung (`docs/plan.md` §6). */
    List<ScreenInfo> currentScreens();

    interface Listener {

        void onMouseMove(int x, int y);

        void onMouseDown(int x, int y, MouseButton button);

        void onMouseUp(int x, int y, MouseButton button);

        void onScroll(int amount, boolean horizontal);

        void onKeyDown(String key, KeyLocation location);

        void onKeyUp(String key, KeyLocation location);

        /** Vom Betriebssystem/Layout aufgelöstes Zeichen (`docs/plan.md` §5) — Grundlage für `TYPE_TEXT`. */
        void onKeyTyped(char character);
    }
}
