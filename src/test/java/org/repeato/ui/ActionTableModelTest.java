package org.repeato.ui;

import org.junit.jupiter.api.Test;
import org.repeato.model.MouseButton;
import org.repeato.model.action.ClickAction;
import org.repeato.model.action.HotkeyAction;
import org.repeato.model.action.TypeTextAction;
import org.repeato.model.action.WaitAction;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionTableModelTest {

    private final ActionTableModel model = new ActionTableModel();

    @Test
    void leeresModellHatKeineZeilen() {
        assertEquals(0, model.getRowCount());
        assertEquals(4, model.getColumnCount());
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
}
