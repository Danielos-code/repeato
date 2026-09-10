package org.repeato.backend;

import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.LPARAM;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.platform.win32.WinUser.MONITORINFOEX;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Physische Monitor-Rechtecke direkt von Windows (`EnumDisplayMonitors`/`GetMonitorInfo`
 * über JNA), nicht über Javas AWT-Rechtecke hochgerechnet (`docs/plan.md` §6, Nachtrag
 * 2026-09-10). Das ist dieselbe Koordinatenquelle, aus der auch {@code SetCursorPos}
 * liest — also exakt der Koordinatenraum, den `JNativeHook` meldet und `Robot` letztlich
 * trifft, ohne die bei mehreren Monitoren nicht eindeutig spezifizierte
 * Ursprungsberechnung von {@code GraphicsConfiguration.getBounds()}.
 *
 * <p>Windows-only. {@code AwtScreens} entscheidet, ob und wie die hier gelieferte Liste
 * mit den AWT-Monitoren verrechnet wird; auf anderen Plattformen bleibt {@link #query()}
 * leer und {@code AwtScreens} fällt auf die alte Hochrechnung zurück.
 */
final class WindowsMonitors {

    private WindowsMonitors() {
    }

    /** Ein Monitor-Rechteck, wie Windows es selbst für Mauskoordinaten benutzt. */
    record NativeMonitor(Rectangle bounds, boolean primary) {
    }

    static boolean isSupported() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    /**
     * Reihenfolge entspricht der nativen Enumerationsreihenfolge von Windows — {@code
     * AwtScreens} nimmt an, dass diese mit der Reihenfolge von {@code
     * GraphicsEnvironment.getScreenDevices()} übereinstimmt, und prüft das über einen
     * Breiten-/Höhenvergleich ab (`docs/plan.md` §6, Nachtrag 2026-09-10).
     */
    static List<NativeMonitor> query() {
        if (!isSupported()) {
            return List.of();
        }
        List<NativeMonitor> monitors = new ArrayList<>();
        User32.INSTANCE.EnumDisplayMonitors(null, null, (hMonitor, hdc, rect, lparam) -> {
            MONITORINFOEX info = new MONITORINFOEX();
            info.cbSize = info.size();
            User32.INSTANCE.GetMonitorInfo(hMonitor, info);
            boolean primary = (info.dwFlags & WinUser.MONITORINFOF_PRIMARY) != 0;
            monitors.add(new NativeMonitor(info.rcMonitor.toRectangle(), primary));
            return 1;
        }, new LPARAM(0));
        return monitors;
    }
}
