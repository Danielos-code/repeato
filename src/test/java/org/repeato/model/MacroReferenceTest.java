package org.repeato.model;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Schreibweise von Makro-Verweisen (`docs/plan.md` §27). */
class MacroReferenceTest {

    @Test
    void verweisSchreibweiseNutztImmerSchraegstrich() {
        assertEquals("Büro/Login.macro.json", MacroReference.of(Path.of("Büro", "Login.macro.json")));
        assertEquals("Login.macro.json", MacroReference.of(Path.of("Login.macro.json")));
    }

    @Test
    void normalisiertVonHandGeschriebenenBackslash() {
        assertEquals("Büro/Login.macro.json", MacroReference.normalize("Büro\\Login.macro.json"));
        assertEquals("Büro/Login.macro.json", MacroReference.normalize("Büro/Login.macro.json"));
    }

    @Test
    void anzeigenameEinesVerweisesIstPfadOhneEndung() {
        assertEquals("Büro/Login", MacroReference.displayName("Büro\\Login.macro.json"));
        assertEquals("ohneEndung", MacroReference.displayName("ohneEndung"));
    }
}
