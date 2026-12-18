package org.repeato.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.repeato.model.CoordinateMode;
import org.repeato.model.Macro;
import org.repeato.model.MouseButton;
import org.repeato.model.action.Action;
import org.repeato.model.action.ClickAction;
import org.repeato.model.action.ClickElementAction;
import org.repeato.element.ElementLevel;
import org.repeato.model.action.HotkeyAction;
import org.repeato.model.action.RunMacroAction;
import org.repeato.model.action.TypeTextAction;
import org.repeato.model.action.WaitAction;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionTableModelTest {

    private final ActionTableModel model = new ActionTableModel();

    @Test
    void leeresModellHatKeineZeilen() {
        assertEquals(0, model.getRowCount());
        assertEquals(5, model.getColumnCount());
    }

    @Test
    void zeigtLaufendeNummerTypDelayUndDetails() {
        ClickAction click = new ClickAction();
        click.delay = 250;
        click.x = 10;
        click.y = 20;
        click.button = MouseButton.LEFT;
        click.count = 2;

        WaitAction wait = new WaitAction();
        wait.delay = 500;

        model.setActions(List.of(click, wait));

        assertEquals(2, model.getRowCount());
        assertEquals(1, model.getValueAt(0, 0));
        assertEquals("CLICK", model.getValueAt(0, 1));
        assertEquals(250, model.getValueAt(0, 2));
        assertTrue(model.getValueAt(0, 3).toString().contains("10"));
        assertTrue(model.getValueAt(0, 3).toString().contains("x2"));

        assertEquals(2, model.getValueAt(1, 0));
        assertEquals("WAIT", model.getValueAt(1, 1));
        assertEquals(500, model.getValueAt(1, 2));
    }

    @Test
    void zeigtHotkeyAlsPlusVerbundeneTasten() {
        HotkeyAction hotkey = new HotkeyAction();
        hotkey.keys = List.of("CTRL", "C");
        model.setActions(List.of(hotkey));

        assertEquals("CTRL+C", model.getValueAt(0, 3));
    }

    @Test
    void kuerztLangenTextInDenDetails() {
        TypeTextAction text = new TypeTextAction();
        text.text = "x".repeat(100);
        model.setActions(List.of(text));

        String details = model.getValueAt(0, 3).toString();
        assertTrue(details.length() < 100);
    }

    @Test
    void fireAktualisiertZeilenzahl() {
        WaitAction wait = new WaitAction();
        model.setActions(List.of(wait));
        assertEquals(1, model.getRowCount());
        model.setActions(List.of());
        assertEquals(0, model.getRowCount());
    }

    @Test
    void deleteEntferntDieRichtigeZeile() {
        WaitAction erste = new WaitAction();
        WaitAction zweite = new WaitAction();
        zweite.delay = 999;
        model.setActions(List.of(erste, zweite));

        model.delete(0);

        assertEquals(1, model.getRowCount());
        assertSame(zweite, model.getAction(0));
    }

    @Test
    void moveUpTauschtMitVorheriger() {
        WaitAction erste = new WaitAction();
        WaitAction zweite = new WaitAction();
        model.setActions(List.of(erste, zweite));

        model.moveUp(1);

        assertSame(zweite, model.getAction(0));
        assertSame(erste, model.getAction(1));
    }

    @Test
    void moveUpAnErsterZeileIstNoOp() {
        WaitAction erste = new WaitAction();
        WaitAction zweite = new WaitAction();
        model.setActions(List.of(erste, zweite));

        model.moveUp(0);

        assertSame(erste, model.getAction(0));
        assertSame(zweite, model.getAction(1));
    }

    @Test
    void moveDownTauschtMitNaechster() {
        WaitAction erste = new WaitAction();
        WaitAction zweite = new WaitAction();
        model.setActions(List.of(erste, zweite));

        model.moveDown(0);

        assertSame(zweite, model.getAction(0));
        assertSame(erste, model.getAction(1));
    }

    @Test
    void moveDownAnLetzterZeileIstNoOp() {
        WaitAction erste = new WaitAction();
        WaitAction zweite = new WaitAction();
        model.setActions(List.of(erste, zweite));

        model.moveDown(1);

        assertSame(erste, model.getAction(0));
        assertSame(zweite, model.getAction(1));
    }

    @Test
    void dupliziertFuegtKopieDirektDahinterEin() {
        ClickAction erste = new ClickAction();
        erste.x = 10;
        erste.y = 20;
        erste.button = MouseButton.LEFT;
        erste.delay = 250;
        WaitAction zweite = new WaitAction();
        model.setActions(List.of(erste, zweite));

        int newRow = model.duplicate(0);

        assertEquals(1, newRow);
        assertEquals(3, model.getRowCount());
        assertSame(erste, model.getAction(0));
        assertNotSame(erste, model.getAction(1));
        assertSame(zweite, model.getAction(2));
    }

    @Test
    void duplikatHatDieselbenFeldwerteWieDasOriginal() {
        ClickAction original = new ClickAction();
        original.x = 10;
        original.y = 20;
        original.button = MouseButton.LEFT;
        original.count = 2;
        original.delay = 250;
        model.setActions(List.of(original));

        model.duplicate(0);
        Action copy = model.getAction(1);

        assertEquals(ClickAction.class, copy.getClass());
        ClickAction click = (ClickAction) copy;
        assertEquals(10, click.x);
        assertEquals(20, click.y);
        assertEquals(MouseButton.LEFT, click.button);
        assertEquals(2, click.count);
        assertEquals(250, click.delay);
    }

    @Test
    void dupliziertDieLetzteZeileHaengtHinten() {
        WaitAction erste = new WaitAction();
        WaitAction zweite = new WaitAction();
        model.setActions(List.of(erste, zweite));

        int newRow = model.duplicate(1);

        assertEquals(2, newRow);
        assertEquals(3, model.getRowCount());
        assertSame(zweite, model.getAction(1));
        assertNotSame(zweite, model.getAction(2));
    }

    @Test
    void snapshotLiefertUnabhaengigeKopie() {
        WaitAction wait = new WaitAction();
        model.setActions(List.of(wait));

        List<Action> snapshot = model.snapshot();
        snapshot.clear();

        assertNotSame(snapshot, model.snapshot());
        assertEquals(1, model.getRowCount());
    }

    // ------------------------------------------------------------------ Vorschau (S7)

    @Test
    void spaltenklasseDerVorschauspalteIstIcon() {
        assertEquals(Icon.class, model.getColumnClass(4));
    }

    @Test
    void ohneThumbFeldGibtEsKeineVorschau() {
        WaitAction wait = new WaitAction();
        model.setActions(List.of(wait));

        assertNull(model.thumbnailIcon(0));
    }

    @Test
    void mitThumbFeldAberOhneGesetztenThumbsOrdnerGibtEsKeineVorschau() {
        ClickAction click = new ClickAction();
        click.thumb = "0001.png";
        model.setActions(List.of(click));

        assertNull(model.thumbnailIcon(0));
    }

    @Test
    void fehlendeThumbDateiFuehrtNichtZumAbsturz(@TempDir Path tmp) {
        ClickAction click = new ClickAction();
        click.thumb = "0001.png";
        model.setActions(List.of(click));
        model.setThumbsDir(tmp);

        assertNull(model.thumbnailIcon(0));
    }

    @Test
    void ladeVorhandeneThumbDateiAlsIcon(@TempDir Path tmp) throws IOException {
        Files.createDirectories(tmp);
        ImageIO.write(new BufferedImage(4, 3, BufferedImage.TYPE_INT_ARGB), "png", tmp.resolve("0001.png").toFile());
        ClickAction click = new ClickAction();
        click.thumb = "0001.png";
        model.setActions(List.of(click));
        model.setThumbsDir(tmp);

        assertNotNull(model.thumbnailIcon(0));
    }

    // --- RUN_MACRO (`docs/plan.md` §27) ---------------------------------------------------

    private static RunMacroAction runMacro(String target) {
        RunMacroAction run = new RunMacroAction();
        run.macro = target;
        return run;
    }

    @Test
    void zeigtMakroAufrufMitZielOhneEndung() {
        model.setActions(List.of(runMacro("Büro/Login.macro.json")));

        assertEquals("RUN_MACRO", model.getValueAt(0, 1));
        assertEquals("→ Büro/Login", model.getValueAt(0, 3));
    }

    @Test
    void makroAufrufOhneZielZeigtLeereDetails() {
        model.setActions(List.of(runMacro(null)));

        assertEquals("", model.getValueAt(0, 3));
    }

    @Test
    void insertAfterFuegtHinterDerZeileEin() {
        WaitAction a = new WaitAction();
        WaitAction b = new WaitAction();
        model.setActions(List.of(a, b));
        RunMacroAction run = runMacro("x.macro.json");

        int newRow = model.insertAfter(0, run);

        assertEquals(1, newRow);
        assertEquals(List.of(a, run, b), model.snapshot());
    }

    @Test
    void insertAfterOhneAuswahlHaengtAns() {
        WaitAction a = new WaitAction();
        model.setActions(List.of(a));
        RunMacroAction run = runMacro("x.macro.json");

        int newRow = model.insertAfter(-1, run);

        assertEquals(1, newRow);
        assertEquals(List.of(a, run), model.snapshot());
    }

    // --- Bearbeitungsstand als Makro (`docs/plan.md` §27, Korrektur 2026-12-15) ------------

    @Test
    void editedCopyOfUebernimmtKopfdatenUndSetztDieAktuellenSchritte() {
        Macro gespeichert = new Macro();
        gespeichert.description = "Login";
        gespeichert.coordinateMode = CoordinateMode.SCREEN_RELATIVE;
        gespeichert.actions = List.of(new WaitAction());
        model.setActions(gespeichert.actions);
        RunMacroAction aufruf = new RunMacroAction();
        aufruf.macro = "b.macro.json";
        model.insertAfter(0, aufruf);

        Macro bearbeitet = model.editedCopyOf(gespeichert);

        assertEquals("Login", bearbeitet.description);
        assertEquals(CoordinateMode.SCREEN_RELATIVE, bearbeitet.coordinateMode);
        assertEquals(2, bearbeitet.actions.size());
        assertSame(aufruf, bearbeitet.actions.get(1));
    }

    @Test
    void editedCopyOfLaesstDasGespeicherteMakroUnveraendert() {
        Macro gespeichert = new Macro();
        gespeichert.actions = List.of(new WaitAction());
        model.setActions(gespeichert.actions);
        model.insertAfter(0, new WaitAction());

        Macro bearbeitet = model.editedCopyOf(gespeichert);

        assertNotSame(gespeichert, bearbeitet);
        assertEquals(1, gespeichert.actions.size());
    }

    @Test
    void spaetereAenderungenAmModellWirkenNichtAufsGebauteMakro() {
        Macro gespeichert = new Macro();
        gespeichert.actions = List.of(new WaitAction());
        model.setActions(gespeichert.actions);

        Macro bearbeitet = model.editedCopyOf(gespeichert);
        model.insertAfter(0, new WaitAction());

        assertEquals(1, bearbeitet.actions.size());
    }

    private static ClickElementAction clickElement() {
        ClickElementAction a = new ClickElementAction();
        a.delay = 120;
        a.x = 10;
        a.y = 20;
        a.button = MouseButton.LEFT;
        a.element = List.of(new ElementLevel("application", "Firefox", null),
                new ElementLevel("push button", "Klick mich", "b"));
        return a;
    }

    @Test
    void clickElementZeigtZielUndRueckfallKoordinaten() {
        model.setActions(List.of(clickElement()));

        assertEquals("CLICK_ELEMENT", model.getValueAt(0, 1));
        String details = model.getValueAt(0, 3).toString();
        assertTrue(details.startsWith("push button „Klick mich“ (Firefox)"), details);
        assertTrue(details.contains("(10, 20)"), details);
    }

    @Test
    void duplikatEinesClickElementBehaeltDenSelektor() {
        ClickElementAction original = clickElement();
        original.timeout = 1500;
        model.setActions(List.of(original));

        model.duplicate(0);
        ClickElementAction copy = (ClickElementAction) model.getAction(1);

        assertEquals(original.element, copy.element);
        assertEquals(1500, copy.timeout);
        assertEquals(10, copy.x);
    }

    @Test
    void replaceTauschtDenSchrittAus() {
        ClickElementAction original = clickElement();
        WaitAction other = new WaitAction();
        model.setActions(List.of(other, original));

        model.replace(1, original.toPlainClick());

        assertEquals(2, model.getRowCount());
        assertSame(other, model.getAction(0));
        assertEquals(ClickAction.class, model.getAction(1).getClass());
        assertEquals("CLICK", model.getValueAt(1, 1));
    }
}
