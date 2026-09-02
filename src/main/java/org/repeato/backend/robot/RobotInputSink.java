package org.repeato.backend.robot;

import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;
import org.repeato.player.InputSink;

import java.awt.AWTException;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.event.InputEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * {@link InputSink}-Implementierung auf {@code java.awt.Robot} (`docs/plan.md` §4,
 * Architekturregel 2). Reiner Adapter — jede Entscheidung (Koordinaten, Tastencodes,
 * Zwischenablage-Rückfall) trifft der {@code Player} im Kern, nicht diese Klasse
 * (Architekturregel 4).
 *
 * <p><b>Nur manuell verifizierbar</b> (`docs/plan.md` §18, `CLAUDE.md`): Auf der
 * Wayland-Entwicklungsmaschine kompiliert und instanziiert diese Klasse, aber ob Klicks
 * und Tastendrücke tatsächlich ankommen, lässt sich hier nicht prüfen — das ist erst auf
 * Windows oder in einer Linux-Xorg-Sitzung feststellbar.
 */
public final class RobotInputSink implements InputSink {

    private final Robot robot;

    public RobotInputSink() throws AWTException {
        this.robot = new Robot();
        this.robot.setAutoWaitForIdle(true);
    }

    @Override
    public void moveMouse(int x, int y) {
        robot.mouseMove(x, y);
    }

    @Override
    public void mouseDown(MouseButton button) {
        robot.mousePress(mask(button));
    }

    @Override
    public void mouseUp(MouseButton button) {
        robot.mouseRelease(mask(button));
    }

    @Override
    public void scroll(int amount, boolean horizontal) {
        if (horizontal) {
            throw new UnsupportedOperationException(
                    "java.awt.Robot kennt kein horizontales Mausrad — bekannte Einschränkung, docs/plan.md §6");
        }
        robot.mouseWheel(amount);
    }

    @Override
    public void keyDown(int keyCode) {
        robot.keyPress(keyCode);
    }

    @Override
    public void keyUp(int keyCode) {
        robot.keyRelease(keyCode);
    }

    @Override
    public List<ScreenInfo> currentScreens() {
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsDevice[] devices = ge.getScreenDevices();
        GraphicsDevice defaultDevice = ge.getDefaultScreenDevice();
        List<ScreenInfo> screens = new ArrayList<>(devices.length);
        for (int i = 0; i < devices.length; i++) {
            Rectangle bounds = devices[i].getDefaultConfiguration().getBounds();
            screens.add(new ScreenInfo(i, devices[i].equals(defaultDevice),
                    bounds.x, bounds.y, bounds.width, bounds.height));
        }
        return screens;
    }

    @Override
    public void setClipboardText(String text) {
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboard.setContents(new StringSelection(text), null);
    }

    @Override
    public String getClipboardText() {
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        try {
            Object content = clipboard.getData(DataFlavor.stringFlavor);
            return content instanceof String s ? s : "";
        } catch (UnsupportedFlavorException | IOException e) {
            return "";
        }
    }

    private static int mask(MouseButton button) {
        return switch (button) {
            case LEFT -> InputEvent.BUTTON1_DOWN_MASK;
            case MIDDLE -> InputEvent.BUTTON2_DOWN_MASK;
            case RIGHT -> InputEvent.BUTTON3_DOWN_MASK;
        };
    }
}
