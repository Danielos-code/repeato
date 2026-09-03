package org.repeato.backend;

import org.repeato.model.ScreenInfo;

import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Aktuelles Monitor-Setup über AWT — von {@code RobotInputSink} und {@code
 * JNativeHookInputSource} gleichermaßen gebraucht (`docs/plan.md` §6), deshalb hier einmal
 * statt zweimal.
 */
public final class AwtScreens {

    private AwtScreens() {
    }

    public static List<ScreenInfo> current() {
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
}
