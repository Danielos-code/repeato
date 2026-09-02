package org.repeato.player;

import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;

import java.util.List;

/**
 * Ausgabe-Schnittstelle der Wiedergabe (Architekturregel 2, `docs/plan.md` §4). Reine
 * Übersetzung ins Betriebssystem, keine Entscheidungslogik (Architekturregel 4) — die
 * einzige Implementierung im Produktivbetrieb ist {@code RobotInputSink}, Tests laufen
 * gegen eine protokollierende Attrappe.
 */
public interface InputSink {

    void moveMouse(int x, int y);

    void mouseDown(MouseButton button);

    void mouseUp(MouseButton button);

    void scroll(int amount, boolean horizontal);

    void keyDown(int keyCode);

    void keyUp(int keyCode);

    /** Aktuelles Monitor-Setup, für die Bildschirmzuordnung bei `SCREEN_RELATIVE` (`docs/plan.md` §6). */
    List<ScreenInfo> currentScreens();

    void setClipboardText(String text);

    String getClipboardText();
}
