package org.repeato.ui;

import org.junit.jupiter.api.Test;
import org.repeato.deletion.DeletionImpact;
import org.repeato.model.Macro;
import org.repeato.model.action.Action;
import org.repeato.model.action.RunMacroAction;
import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.store.TreeEntry;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeletionPromptTextTest {

    private final Map<Path, Macro> macros = new HashMap<>();

    private TreeEntry.MacroEntry macro(String relative, String... calls) {
        Path path = Path.of("", relative.split("/"));
        Macro macro = new Macro();
        List<Action> actions = new ArrayList<>();
        for (String call : calls) {
            RunMacroAction action = new RunMacroAction();
            action.macro = call;
            actions.add(action);
        }
        macro.actions = actions;
        macros.put(path, macro);
        String file = path.getFileName().toString();
        return new TreeEntry.MacroEntry(file.substring(0, file.length() - ".macro.json".length()), path);
    }

    private static ScheduleEntry schedule(String macroPath) {
        DailySchedule entry = new DailySchedule();
        entry.macroPath = macroPath;
        return entry;
    }

    private DeletionImpact impact(TreeEntry target, List<TreeEntry> tree, List<ScheduleEntry> schedules) {
        return DeletionImpact.of(target, tree, macros::get, schedules);
    }

    @Test
    void schlichtesMakroOhneZeitplanUndAufrufer() {
        TreeEntry.MacroEntry login = macro("Büro/Login.macro.json");

        String text = DeletionPromptText.message(impact(login, List.of(login), List.of()), false);

        assertEquals("Makro „Login“ in den Papierkorb verschieben?", text);
    }

    @Test
    void kategorieNenntAnzahlDerMakrosUndDassAllesMitgeht() {
        TreeEntry.MacroEntry a = macro("Büro/A.macro.json");
        TreeEntry.MacroEntry b = macro("Büro/Monatlich/B.macro.json");
        TreeEntry.Category monatlich = new TreeEntry.Category("Monatlich", Path.of("Büro", "Monatlich"), List.of(b));
        TreeEntry.Category buero = new TreeEntry.Category("Büro", Path.of("Büro"), List.of(monatlich, a));

        String text = DeletionPromptText.message(impact(buero, List.of(buero), List.of()), false);

        assertTrue(text.startsWith("Kategorie „Büro“ mit 2 Makros in den Papierkorb verschieben?"), text);
        assertTrue(text.contains("Der ganze Ordner geht mit, auch Unterkategorien und von Hand abgelegte Dateien."), text);
    }

    @Test
    void kategorieMitEinemMakroUndLeereKategorie() {
        TreeEntry.MacroEntry a = macro("Büro/A.macro.json");
        TreeEntry.Category buero = new TreeEntry.Category("Büro", Path.of("Büro"), List.of(a));
        TreeEntry.Category leer = new TreeEntry.Category("Leer", Path.of("Leer"), List.of());

        assertTrue(DeletionPromptText.message(impact(buero, List.of(buero), List.of()), false)
                .startsWith("Kategorie „Büro“ mit 1 Makro in den Papierkorb verschieben?"));
        assertTrue(DeletionPromptText.message(impact(leer, List.of(leer), List.of()), false)
                .startsWith("Leere Kategorie „Leer“ in den Papierkorb verschieben?"));
    }

    @Test
    void zeitplaeneInEinzahlUndMehrzahl() {
        TreeEntry.MacroEntry login = macro("Login.macro.json");

        String eins = DeletionPromptText.message(
                impact(login, List.of(login), List.of(schedule("Login.macro.json"))), false);
        String zwei = DeletionPromptText.message(impact(login, List.of(login),
                List.of(schedule("Login.macro.json"), schedule("Login.macro.json"))), false);

        assertTrue(eins.contains("1 Zeitplan wird ebenfalls entfernt."), eins);
        assertTrue(zwei.contains("2 Zeitpläne werden ebenfalls entfernt."), zwei);
    }

    @Test
    void aufruferWerdenMitKategoriepfadAufgelistet() {
        TreeEntry.MacroEntry login = macro("Büro/Login.macro.json");
        TreeEntry.MacroEntry start = macro("Start.macro.json", "Büro/Login.macro.json");
        TreeEntry.MacroEntry abschluss = macro("Monat/Abschluss.macro.json", "Büro/Login.macro.json");

        String text = DeletionPromptText.message(
                impact(login, List.of(login, start, abschluss), List.of()), false);

        assertTrue(text.contains("Diese Makros rufen es auf und starten danach nicht mehr:\n"
                + "  • Monat/Abschluss\n  • Start"), text);
    }

    @Test
    void aufruferlisteWirdNachZehnGekuerzt() {
        TreeEntry.MacroEntry login = macro("Login.macro.json");
        List<TreeEntry> tree = new ArrayList<>(List.of(login));
        for (int i = 10; i < 23; i++) {
            tree.add(macro("Aufrufer" + i + ".macro.json", "Login.macro.json"));
        }

        String text = DeletionPromptText.message(impact(login, tree, List.of()), false);

        assertTrue(text.contains("  • Aufrufer19\n  … und 3 weitere"), text);
        assertFalse(text.contains("Aufrufer20"), text);
    }

    @Test
    void ungespeicherteAenderungenWerdenErwaehnt() {
        TreeEntry.MacroEntry login = macro("Login.macro.json");

        String text = DeletionPromptText.message(impact(login, List.of(login), List.of()), true);

        assertTrue(text.endsWith("Ungespeicherte Änderungen am geöffneten Makro gehen verloren."), text);
    }

    @Test
    void absaetzeWerdenDurchLeerzeilenGetrennt() {
        TreeEntry.MacroEntry login = macro("Login.macro.json");

        String text = DeletionPromptText.message(
                impact(login, List.of(login), List.of(schedule("Login.macro.json"))), true);

        assertEquals("Makro „Login“ in den Papierkorb verschieben?\n\n1 Zeitplan wird ebenfalls entfernt.\n\n"
                + "Ungespeicherte Änderungen am geöffneten Makro gehen verloren.", text);
    }

    @Test
    void aufruferEinerKategorieRufenEinesDavonAuf() {
        TreeEntry.MacroEntry login = macro("Büro/Login.macro.json");
        TreeEntry.Category buero = new TreeEntry.Category("Büro", Path.of("Büro"), List.of(login));
        TreeEntry.MacroEntry start = macro("Start.macro.json", "Büro/Login.macro.json");

        String text = DeletionPromptText.message(impact(buero, List.of(buero, start), List.of()), false);

        assertTrue(text.contains("Diese Makros rufen eines davon auf und starten danach nicht mehr:\n  • Start"), text);
    }
}
