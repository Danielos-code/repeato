package org.repeato.player;

import org.junit.jupiter.api.Test;
import org.repeato.model.CoordinateMode;
import org.repeato.model.Macro;
import org.repeato.model.action.Action;
import org.repeato.model.action.RunMacroAction;
import org.repeato.model.action.WaitAction;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vorprüfung der Aufrufkette vor der ersten Eingabe (`docs/plan.md` §27). */
class MacroLinkerTest {

    /** Map-basierter Resolver, der mitschreibt, welche Pfade wie oft geladen wurden. */
    private static final class FakeResolver implements MacroResolver {
        final Map<String, Macro> macros = new HashMap<>();
        final List<String> loads = new ArrayList<>();

        @Override
        public Macro resolve(String macroPath) throws IOException {
            loads.add(macroPath);
            if (macroPath.startsWith("ungültig")) {
                throw new IllegalArgumentException("kaputter Pfad");
            }
            if (macroPath.startsWith("defekt")) {
                throw new IOException("JSON kaputt");
            }
            Macro m = macros.get(macroPath);
            if (m == null) {
                throw new NoSuchFileException(macroPath);
            }
            return m;
        }
    }

    private final FakeResolver resolver = new FakeResolver();

    private static Macro macro(Action... actions) {
        Macro m = new Macro();
        m.formatVersion = 1;
        m.coordinateMode = CoordinateMode.ABSOLUTE;
        m.recordedScreens = List.of();
        m.actions = List.of(actions);
        return m;
    }

    private static RunMacroAction run(String target) {
        RunMacroAction a = new RunMacroAction();
        a.macro = target;
        return a;
    }

    @Test
    void makroOhneAufrufeBrauchtKeinenResolver() throws MacroLinkException {
        Map<String, Macro> linked = MacroLinker.link(macro(new WaitAction()), "haupt.macro.json", resolver);

        assertTrue(linked.isEmpty());
        assertTrue(resolver.loads.isEmpty());
    }

    @Test
    void loestDirektenAufrufAuf() throws MacroLinkException {
        Macro login = macro(new WaitAction());
        resolver.macros.put("Büro/Login.macro.json", login);

        Map<String, Macro> linked = MacroLinker.link(macro(run("Büro/Login.macro.json")), "haupt.macro.json", resolver);

        assertSame(login, linked.get("Büro/Login.macro.json"));
    }

    @Test
    void loestVerschachtelteAufrufeAuf() throws MacroLinkException {
        resolver.macros.put("a.macro.json", macro(run("b.macro.json")));
        resolver.macros.put("b.macro.json", macro(new WaitAction()));

        Map<String, Macro> linked = MacroLinker.link(macro(run("a.macro.json")), "haupt.macro.json", resolver);

        assertEquals(2, linked.size());
        assertTrue(linked.containsKey("b.macro.json"));
    }

    @Test
    void laedtMehrfachAufgerufenesZielNurEinmal() throws MacroLinkException {
        resolver.macros.put("a.macro.json", macro(new WaitAction()));

        MacroLinker.link(macro(run("a.macro.json"), run("a.macro.json")), "haupt.macro.json", resolver);

        assertEquals(List.of("a.macro.json"), resolver.loads);
    }

    @Test
    void backslashVerweisZeigtAufDasselbeZielWieSchraegstrich() throws MacroLinkException {
        resolver.macros.put("Büro/Login.macro.json", macro(new WaitAction()));

        Map<String, Macro> linked = MacroLinker.link(
                macro(run("Büro\\Login.macro.json"), run("Büro/Login.macro.json")), "haupt.macro.json", resolver);

        assertEquals(1, linked.size());
        assertEquals(1, resolver.loads.size());
    }

    @Test
    void fehlendesZielNenntPfadUndSchritt() {
        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(new WaitAction(), run("weg.macro.json")), "haupt.macro.json", resolver));

        assertTrue(ex.getMessage().contains("weg.macro.json"), ex.getMessage());
        assertTrue(ex.getMessage().contains("Schritt 2"), ex.getMessage());
        assertTrue(ex.getMessage().contains("nicht gefunden"), ex.getMessage());
    }

    @Test
    void unlesbaresZielWirdGemeldet() {
        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(run("defekt.macro.json")), "haupt.macro.json", resolver));

        assertTrue(ex.getMessage().contains("JSON kaputt"), ex.getMessage());
    }

    @Test
    void ungueltigerVerweisWirdGemeldet() {
        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(run("ungültig/../x.macro.json")), "haupt.macro.json", resolver));

        assertTrue(ex.getMessage().contains("kaputter Pfad"), ex.getMessage());
    }

    // --- Ursache bleibt erhalten (`docs/plan.md` §43, KI-7) ---------------------------------

    @Test
    void fehlendesZielBehaeltNoSuchFileExceptionAlsUrsache() {
        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(run("weg.macro.json")), "haupt.macro.json", resolver));

        assertInstanceOf(NoSuchFileException.class, ex.getCause());
    }

    @Test
    void unlesbaresZielBehaeltIOExceptionAlsUrsache() {
        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(run("defekt.macro.json")), "haupt.macro.json", resolver));

        assertInstanceOf(IOException.class, ex.getCause());
        assertEquals("JSON kaputt", ex.getCause().getMessage());
    }

    @Test
    void ungueltigerVerweisBehaeltIllegalArgumentExceptionAlsUrsache() {
        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(run("ungültig/../x.macro.json")), "haupt.macro.json", resolver));

        assertInstanceOf(IllegalArgumentException.class, ex.getCause());
    }

    @Test
    void aufrufOhneZielWirdGemeldet() {
        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(run(null)), "haupt.macro.json", resolver));

        assertTrue(ex.getMessage().contains("ohne Ziel"), ex.getMessage());
    }

    @Test
    void aufrufMitLeeremZielWirdGemeldet() {
        assertThrows(MacroLinkException.class, () -> MacroLinker.link(macro(run("  ")), "haupt.macro.json", resolver));
    }

    @Test
    void untermakroOhneAktionslisteIstUnproblematisch() throws MacroLinkException {
        Macro empty = macro();
        empty.actions = null;
        resolver.macros.put("leer.macro.json", empty);

        assertEquals(1, MacroLinker.link(macro(run("leer.macro.json")), "haupt.macro.json", resolver).size());
    }

    @Test
    void selbstaufrufIstEinZyklus() {
        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(run("haupt.macro.json")), "haupt.macro.json", resolver));

        assertTrue(ex.getMessage().contains("haupt → haupt"), ex.getMessage());
    }

    @Test
    void zyklusUeberZweiMakrosZeigtDieKette() {
        resolver.macros.put("a.macro.json", macro(run("b.macro.json")));
        resolver.macros.put("b.macro.json", macro(run("a.macro.json")));

        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(run("a.macro.json")), "haupt.macro.json", resolver));

        assertTrue(ex.getMessage().contains("a → b → a"), ex.getMessage());
    }

    @Test
    void zyklusWirdAuchOhneEigenenPfadErkannt() {
        resolver.macros.put("a.macro.json", macro(run("a.macro.json")));

        assertThrows(MacroLinkException.class, () -> MacroLinker.link(macro(run("a.macro.json")), null, resolver));
    }

    @Test
    void zehnEbenenSindErlaubtElfNicht() throws MacroLinkException {
        for (int i = 1; i <= 11; i++) {
            Action last = i < 11 ? run("m" + (i + 1) + ".macro.json") : new WaitAction();
            resolver.macros.put("m" + i + ".macro.json", macro(last));
        }
        resolver.macros.put("m10.macro.json", macro(new WaitAction()));

        assertEquals(10, MacroLinker.link(macro(run("m1.macro.json")), "haupt.macro.json", resolver).size());

        resolver.macros.put("m10.macro.json", macro(run("m11.macro.json")));
        MacroLinkException ex = assertThrows(MacroLinkException.class, () -> MacroLinker.link(
                macro(run("m1.macro.json")), "haupt.macro.json", resolver));
        assertTrue(ex.getMessage().contains("Verschachtelung"), ex.getMessage());
    }
}
