package org.repeato.deletion;

import org.junit.jupiter.api.Test;
import org.repeato.model.Macro;
import org.repeato.model.action.Action;
import org.repeato.model.action.RunMacroAction;
import org.repeato.model.action.WaitAction;
import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.store.TreeEntry;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeletionImpactTest {

    private final Map<Path, Macro> macros = new HashMap<>();
    private final List<Path> unreadable = new ArrayList<>();

    private Macro load(Path path) throws IOException {
        if (unreadable.contains(path)) {
            throw new IOException("kaputt: " + path);
        }
        return macros.get(path);
    }

    private static Macro macroCalling(String... references) {
        Macro macro = new Macro();
        List<Action> actions = new ArrayList<>();
        actions.add(new WaitAction());
        for (String reference : references) {
            RunMacroAction call = new RunMacroAction();
            call.macro = reference;
            actions.add(call);
        }
        macro.actions = actions;
        return macro;
    }

    private TreeEntry.MacroEntry macro(String name, Path relativePath, String... calls) {
        macros.put(relativePath, macroCalling(calls));
        return new TreeEntry.MacroEntry(name, relativePath);
    }

    private static ScheduleEntry schedule(String id, String macroPath) {
        DailySchedule entry = new DailySchedule();
        entry.id = id;
        entry.macroPath = macroPath;
        return entry;
    }

    private static List<String> ids(List<ScheduleEntry> entries) {
        return entries.stream().map(e -> e.id).toList();
    }

    // Baum: Büro/{Login, Monatlich/{Abschluss}}, Privat/{Mail}, Start
    private final TreeEntry.MacroEntry login = macro("Login", Path.of("Büro", "Login.macro.json"));
    private final TreeEntry.MacroEntry abschluss = macro("Abschluss", Path.of("Büro", "Monatlich", "Abschluss.macro.json"),
            "Büro/Login.macro.json");
    private final TreeEntry.Category monatlich = new TreeEntry.Category("Monatlich", Path.of("Büro", "Monatlich"),
            List.of(abschluss));
    private final TreeEntry.Category buero = new TreeEntry.Category("Büro", Path.of("Büro"), List.of(monatlich, login));
    private final TreeEntry.MacroEntry mail = macro("Mail", Path.of("Privat", "Mail.macro.json"));
    private final TreeEntry.Category privat = new TreeEntry.Category("Privat", Path.of("Privat"), List.of(mail));
    private final TreeEntry.MacroEntry start = macro("Start", Path.of("Start.macro.json"),
            "Büro/Login.macro.json", "Büro/Monatlich/Abschluss.macro.json");
    private final List<TreeEntry> tree = List.of(buero, privat, start);

    private DeletionImpact impactOf(TreeEntry target, List<ScheduleEntry> schedules) {
        return DeletionImpact.of(target, tree, this::load, schedules);
    }

    @Test
    void einzelnesMakroIstSelbstDasEinzigeBetroffene() {
        DeletionImpact impact = impactOf(mail, List.of());

        assertEquals(List.of(mail.relativePath()), impact.affectedMacros());
        assertFalse(impact.isCategory());
    }

    @Test
    void kategorieUmfasstAlleMakrosAuchInUnterkategorien() {
        DeletionImpact impact = impactOf(buero, List.of());

        assertTrue(impact.isCategory());
        assertEquals(List.of(abschluss.relativePath(), login.relativePath()), impact.affectedMacros());
        assertTrue(impact.affects(abschluss.relativePath()));
        assertFalse(impact.affects(mail.relativePath()));
    }

    @Test
    void zeitplaeneDesMakrosWerdenEntferntAndereBleiben() {
        List<ScheduleEntry> all = List.of(
                schedule("a", "Privat/Mail.macro.json"),
                schedule("b", "Start.macro.json"),
                schedule("c", "Privat\\Mail.macro.json"));

        DeletionImpact impact = impactOf(mail, all);

        assertEquals(List.of("a", "c"), ids(impact.schedulesToRemove()));
        assertEquals(List.of("b"), ids(impact.remainingSchedules(all)));
    }

    @Test
    void zeitplaeneUnterhalbEinerKategorieWerdenEntferntAuchVerwaiste() {
        List<ScheduleEntry> all = List.of(
                schedule("a", "Büro/Monatlich/Abschluss.macro.json"),
                schedule("b", "Büro/Gibtsnichtmehr.macro.json"),
                schedule("c", "Bürokram/Login.macro.json"),
                schedule("d", "Start.macro.json"));

        DeletionImpact impact = impactOf(buero, all);

        assertEquals(List.of("a", "b"), ids(impact.schedulesToRemove()));
        assertEquals(List.of("c", "d"), ids(impact.remainingSchedules(all)));
    }

    @Test
    void zeitplanMitUnbrauchbaremPfadBleibtUnberuehrt() {
        List<ScheduleEntry> all = List.of(schedule("a", null), schedule("b", "\u0000kaputt"));

        DeletionImpact impact = impactOf(buero, all);

        assertTrue(impact.schedulesToRemove().isEmpty());
    }

    @Test
    void aufruferVonAussenWerdenGefunden() {
        DeletionImpact impact = impactOf(login, List.of());

        assertEquals(List.of(abschluss.relativePath(), start.relativePath()), impact.externalCallers());
    }

    @Test
    void aufruferInnerhalbDerGeloeschtenKategorieZaehlenNicht() {
        DeletionImpact impact = impactOf(buero, List.of());

        assertEquals(List.of(start.relativePath()), impact.externalCallers());
    }

    @Test
    void selbstaufrufZaehltNichtAlsAufrufer() {
        TreeEntry.MacroEntry rekursiv = macro("Rekursiv", Path.of("Rekursiv.macro.json"), "Rekursiv.macro.json");

        DeletionImpact impact = DeletionImpact.of(rekursiv, List.of(rekursiv), this::load, List.of());

        assertTrue(impact.externalCallers().isEmpty());
    }

    @Test
    void verweisMitBackslashUndUmwegWirdErkannt() {
        TreeEntry.MacroEntry umweg = macro("Umweg", Path.of("Umweg.macro.json"), "Privat\\..\\Privat\\Mail.macro.json");

        DeletionImpact impact = DeletionImpact.of(mail, List.of(privat, umweg), this::load, List.of());

        assertEquals(List.of(umweg.relativePath()), impact.externalCallers());
    }

    @Test
    void unlesbaresMakroWirdBeiDerAufrufersucheUebersprungen() {
        unreadable.add(start.relativePath());

        DeletionImpact impact = impactOf(login, List.of());

        assertEquals(List.of(abschluss.relativePath()), impact.externalCallers());
    }

    @Test
    void makroOhneSchritteOderMitLeeremVerweisStoertNicht() {
        Macro leer = new Macro();
        leer.actions = null;
        macros.put(Path.of("Leer.macro.json"), leer);
        TreeEntry.MacroEntry leerEntry = new TreeEntry.MacroEntry("Leer", Path.of("Leer.macro.json"));
        TreeEntry.MacroEntry ohneZiel = macro("OhneZiel", Path.of("OhneZiel.macro.json"), (String) null);

        DeletionImpact impact = DeletionImpact.of(login, List.of(buero, leerEntry, ohneZiel), this::load, List.of());

        assertEquals(List.of(abschluss.relativePath()), impact.externalCallers());
    }

    @Test
    void kategorieSelbstOderLeererPfadIstKeinBetroffenerZeitplan() {
        List<ScheduleEntry> all = List.of(schedule("a", "Büro"), schedule("b", "  "));

        DeletionImpact impact = impactOf(buero, all);

        assertTrue(impact.schedulesToRemove().isEmpty());
        assertFalse(impact.affects(buero.relativePath()));
    }

    @Test
    void makroDasDerLoaderNichtLiefertWirdUebersprungen() {
        TreeEntry.MacroEntry geist = new TreeEntry.MacroEntry("Geist", Path.of("Geist.macro.json"));

        DeletionImpact impact = DeletionImpact.of(login, List.of(buero, geist), this::load, List.of());

        assertEquals(List.of(abschluss.relativePath()), impact.externalCallers());
    }
}
