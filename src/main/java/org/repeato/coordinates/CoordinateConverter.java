package org.repeato.coordinates;

import org.repeato.model.CoordinateMode;
import org.repeato.model.ScreenInfo;

import java.util.List;

/**
 * Umrechnung zwischen den Koordinatenmodi (`docs/plan.md` §6). Reine Funktionen, keine
 * Abhängigkeit auf {@code Robot} oder ein laufendes Display — deshalb ohne Bildschirm
 * testbar.
 */
public final class CoordinateConverter {

    private CoordinateConverter() {
    }

    /**
     * Löst den bei der Aufnahme referenzierten Bildschirm gegen das aktuelle Monitor-Setup
     * auf. Bei abweichender Monitoranzahl (oder falls der Index dort nicht existiert) wird
     * auf den Primärmonitor zurückgefallen.
     */
    public static ScreenResolution resolveScreen(int recordedIndex, List<ScreenInfo> recordedScreens,
                                                  List<ScreenInfo> currentScreens) {
        if (currentScreens.size() == recordedScreens.size()) {
            ScreenInfo match = findByIndex(currentScreens, recordedIndex);
            if (match != null) {
                return new ScreenResolution(match, false);
            }
        }
        return new ScreenResolution(primaryOf(currentScreens), true);
    }

    /** Rechnet eine Aktions-Koordinate in eine absolute Pixelposition für die Wiedergabe um. */
    public static AbsolutePoint toAbsolute(CoordinateMode mode, int screenIndex, double x, double y,
                                            List<ScreenInfo> recordedScreens, List<ScreenInfo> currentScreens) {
        if (mode == CoordinateMode.ABSOLUTE) {
            return new AbsolutePoint((int) Math.round(x), (int) Math.round(y));
        }
        ScreenInfo screen = resolveScreen(screenIndex, recordedScreens, currentScreens).screen();
        int absX = screen.x() + (int) Math.round(x * screen.width());
        int absY = screen.y() + (int) Math.round(y * screen.height());
        return new AbsolutePoint(absX, absY);
    }

    /**
     * Kehrt {@link #toAbsolute} um — wird vom Recorder gebraucht, um eine aufgezeichnete
     * Pixelposition in die abzulegende Aktions-Koordinate zu übersetzen.
     */
    public static RelativePoint toRelative(CoordinateMode mode, int absX, int absY, List<ScreenInfo> screens) {
        if (mode == CoordinateMode.ABSOLUTE) {
            return new RelativePoint(0, absX, absY);
        }
        ScreenInfo containing = findContaining(absX, absY, screens);
        double relX = (absX - containing.x()) / (double) containing.width();
        double relY = (absY - containing.y()) / (double) containing.height();
        return new RelativePoint(containing.index(), relX, relY);
    }

    private static ScreenInfo findByIndex(List<ScreenInfo> screens, int index) {
        for (ScreenInfo screen : screens) {
            if (screen.index() == index) {
                return screen;
            }
        }
        return null;
    }

    private static ScreenInfo primaryOf(List<ScreenInfo> screens) {
        for (ScreenInfo screen : screens) {
            if (screen.primary()) {
                return screen;
            }
        }
        throw new IllegalStateException("Kein Primärmonitor in der aktuellen Bildschirmkonfiguration gefunden");
    }

    private static ScreenInfo findContaining(int x, int y, List<ScreenInfo> screens) {
        for (ScreenInfo screen : screens) {
            if (x >= screen.x() && x < screen.x() + screen.width()
                    && y >= screen.y() && y < screen.y() + screen.height()) {
                return screen;
            }
        }
        return primaryOf(screens);
    }
}
