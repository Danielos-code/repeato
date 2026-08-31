package org.repeato.coordinates;

import org.junit.jupiter.api.Test;
import org.repeato.model.CoordinateMode;
import org.repeato.model.ScreenInfo;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoordinateConverterTest {

    private final ScreenInfo primary = new ScreenInfo(0, true, 0, 0, 2560, 1440);
    private final ScreenInfo secondary = new ScreenInfo(1, false, 2560, 0, 1920, 1080);
    private final List<ScreenInfo> twoScreens = List.of(primary, secondary);

    @Test
    void absoluteModusRechnetUnveraendertDurch() {
        AbsolutePoint p = CoordinateConverter.toAbsolute(
                CoordinateMode.ABSOLUTE, 0, 1234, 567, twoScreens, twoScreens);
        assertEquals(1234, p.x());
        assertEquals(567, p.y());
    }

    @Test
    void screenRelativeRechnetAufDenRichtigenBildschirmUm() {
        AbsolutePoint onPrimary = CoordinateConverter.toAbsolute(
                CoordinateMode.SCREEN_RELATIVE, 0, 0.5, 0.5, twoScreens, twoScreens);
        assertEquals(1280, onPrimary.x());
        assertEquals(720, onPrimary.y());

        AbsolutePoint onSecondary = CoordinateConverter.toAbsolute(
                CoordinateMode.SCREEN_RELATIVE, 1, 0.5, 0.5, twoScreens, twoScreens);
        assertEquals(2560 + 960, onSecondary.x());
        assertEquals(540, onSecondary.y());
    }

    @Test
    void hinUndRueckrechnungErgibtDenselbenPunkt() {
        AbsolutePoint abs = CoordinateConverter.toAbsolute(
                CoordinateMode.SCREEN_RELATIVE, 1, 0.25, 0.75, twoScreens, twoScreens);
        RelativePoint back = CoordinateConverter.toRelative(
                CoordinateMode.SCREEN_RELATIVE, abs.x(), abs.y(), twoScreens);

        assertEquals(1, back.screenIndex());
        assertEquals(0.25, back.x(), 0.001);
        assertEquals(0.75, back.y(), 0.001);
    }

    @Test
    void faelltBeiAbweichenderMonitoranzahlAufPrimaermonitorZurueckMitSichtbaremSignal() {
        List<ScreenInfo> nurEinBildschirm = List.of(primary);

        ScreenResolution resolution = CoordinateConverter.resolveScreen(1, twoScreens, nurEinBildschirm);

        assertTrue(resolution.fallbackToPrimary());
        assertEquals(primary, resolution.screen());
    }

    @Test
    void loestGleicheMonitoranzahlOhneFallbackAuf() {
        ScreenResolution resolution = CoordinateConverter.resolveScreen(1, twoScreens, twoScreens);

        assertFalse(resolution.fallbackToPrimary());
        assertEquals(secondary, resolution.screen());
    }
}
