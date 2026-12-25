package org.repeato.ui;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Fehlertext für Dialog und Statuszeile (`docs/plan.md` §44). */
class ErrorTextTest {

    @Test
    void haengtNachrichtAnPraefix() {
        assertEquals("Speichern fehlgeschlagen: Zugriff verweigert",
                ErrorText.describe("Speichern fehlgeschlagen: ", new IOException("Zugriff verweigert")));
    }

    @Test
    void nimmtKlassennamenBeiFehlenderNachricht() {
        assertEquals("Laden fehlgeschlagen: NullPointerException",
                ErrorText.describe("Laden fehlgeschlagen: ", new NullPointerException()));
    }

    @Test
    void nimmtKlassennamenBeiLeererNachricht() {
        assertEquals("Laden fehlgeschlagen: IOException",
                ErrorText.describe("Laden fehlgeschlagen: ", new IOException("  ")));
    }

    @Test
    void beschreibtUrsacheEinerExecutionException() {
        ExecutionException wrapped = new ExecutionException(new IllegalStateException("kein Robot"));
        assertEquals("Wiedergabe fehlgeschlagen: kein Robot",
                ErrorText.describe("Wiedergabe fehlgeschlagen: ", wrapped));
    }

    @Test
    void beschreibtExecutionExceptionOhneUrsacheSelbst() {
        assertEquals("Wiedergabe fehlgeschlagen: abgebrochen",
                ErrorText.describe("Wiedergabe fehlgeschlagen: ", new ExecutionException("abgebrochen", null)));
    }
}
