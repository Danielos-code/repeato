package org.repeato.ui;

import org.repeato.model.Macro;
import org.repeato.model.MacroReference;
import org.repeato.model.action.Action;
import org.repeato.model.action.ClickAction;
import org.repeato.model.action.ClickElementAction;
import org.repeato.model.action.DragAction;
import org.repeato.model.action.HotkeyAction;
import org.repeato.model.action.KeyAction;
import org.repeato.model.action.MouseDownAction;
import org.repeato.model.action.MouseUpAction;
import org.repeato.model.action.MoveAction;
import org.repeato.model.action.RunMacroAction;
import org.repeato.model.action.ScrollAction;
import org.repeato.model.action.TypeTextAction;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.table.AbstractTableModel;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Schrittliste rechts (`docs/plan.md` §14). Hält die Aktionsliste veränderlich, damit der
 * Schritt-Editor (S6) löschen, verschieben und (über {@link #getAction(int)} in-place)
 * bearbeiten kann — Speichern bleibt trotzdem explizit über {@link #snapshot()}, kein
 * Autosave.
 */
public class ActionTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"#", "Typ", "Delay (ms)", "Details", "Vorschau"};
    private static final int DETAILS_MAX_LENGTH = 40;
    private static final int PREVIEW_WIDTH = 60;
    private static final int PREVIEW_HEIGHT = 40;
    /** Nur für {@link #duplicate(int)} — reine In-Memory-Kopie über die polymorphe Registry (Invariante 3). */
    private static final ObjectMapper COPY_MAPPER = new ObjectMapper();

    private List<Action> actions = new ArrayList<>();
    private Path thumbsDir;
    private final Map<String, Icon> thumbnailCache = new HashMap<>();

    public void setActions(List<Action> actions) {
        this.actions = new ArrayList<>(actions);
        thumbnailCache.clear();
        fireTableDataChanged();
    }

    /** Absoluter `.thumbs`-Ordner des aktuellen Makros (`docs/plan.md` §11), für die Vorschauspalte. */
    public void setThumbsDir(Path thumbsDir) {
        this.thumbsDir = thumbsDir;
        thumbnailCache.clear();
    }

    public Action getAction(int row) {
        return actions.get(row);
    }

    public void delete(int row) {
        actions.remove(row);
        fireTableRowsDeleted(row, row);
    }

    /** Ersetzt den Schritt in {@code row}, z. B. {@code CLICK_ELEMENT} → {@code CLICK} (`docs/plan.md` §36). */
    public void replace(int row, Action action) {
        actions.set(row, action);
        fireTableRowsUpdated(row, row);
    }

    public void moveUp(int row) {
        if (row <= 0) {
            return;
        }
        swap(row, row - 1);
    }

    public void moveDown(int row) {
        if (row >= actions.size() - 1) {
            return;
        }
        swap(row, row + 1);
    }

    private void swap(int rowA, int rowB) {
        Action a = actions.get(rowA);
        actions.set(rowA, actions.get(rowB));
        actions.set(rowB, a);
        fireTableRowsUpdated(Math.min(rowA, rowB), Math.max(rowA, rowB));
    }

    /** Nach dem Bearbeiten-Dialog aufrufen — der Dialog mutiert die {@link Action} in-place. */
    public void fireRowChanged(int row) {
        fireTableRowsUpdated(row, row);
    }

    /**
     * Fügt direkt hinter {@code row} eine Kopie der dortigen Aktion ein (Schritt-Editor,
     * `docs/plan.md` §26 S-UI4) und liefert deren Zeilenindex. Die Kopie läuft über
     * Jackson statt über eine Kopiermethode je Aktionsklasse, damit neue Aktionstypen
     * (offene Registry, Architekturregel 3) ohne Anpassung hier duplizierbar bleiben; das
     * transiente {@link Action#capturedThumbnail} ist ohnehin `@JsonIgnore` und bleibt leer,
     * die duplizierte Zeile referenziert also, falls vorhanden, dasselbe {@code thumb}-Bild.
     * {@code convertValue} statt eines Umwegs über einen JSON-String, damit hier keine
     * geprüfte {@code JsonProcessingException} abzufangen ist, die bei den ausschließlich aus
     * einfachen Feldern bestehenden Aktionsklassen ohnehin nie eintritt.
     */
    public int duplicate(int row) {
        Action original = actions.get(row);
        Action copy = COPY_MAPPER.convertValue(original, Action.class);
        int newRow = row + 1;
        actions.add(newRow, copy);
        fireTableRowsInserted(newRow, newRow);
        return newRow;
    }

    /**
     * Fügt {@code action} hinter {@code row} ein — bei {@code row < 0} (keine Auswahl) ans Ende —
     * und liefert den neuen Zeilenindex. Erster Weg, einen Schritt ohne Aufnahme anzulegen
     * („Makro-Aufruf einfügen…“, `docs/plan.md` §27).
     */
    public int insertAfter(int row, Action action) {
        int newRow = row < 0 ? actions.size() : row + 1;
        actions.add(newRow, action);
        fireTableRowsInserted(newRow, newRow);
        return newRow;
    }

    /**
     * Der Bearbeitungsstand als Makro: Kopfdaten von {@code saved}, Schritte aus der aktuellen
     * Liste — gemeinsame Grundlage für „Speichern“ und „Play“ (`docs/plan.md` §27, Korrektur
     * 2026-12-15). {@code saved} bleibt unverändert.
     */
    public Macro editedCopyOf(Macro saved) {
        Macro edited = saved.copy();
        edited.actions = snapshot();
        return edited;
    }

    /** Unabhängige Kopie der aktuellen Liste, zum Bau des zu speichernden {@code Macro}. */
    public List<Action> snapshot() {
        return new ArrayList<>(actions);
    }

    @Override
    public int getRowCount() {
        return actions.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 4 ? Icon.class : super.getColumnClass(columnIndex);
    }

    @Override
    public Object getValueAt(int row, int column) {
        Action action = actions.get(row);
        return switch (column) {
            case 0 -> row + 1;
            case 1 -> typeLabel(action);
            case 2 -> action.delay;
            case 3 -> describe(action);
            case 4 -> thumbnailIcon(row);
            default -> "";
        };
    }

    /**
     * Kleine Vorschau für die Vorschauspalte (`docs/plan.md` §11), pro Dateiname gecached.
     * Liefert {@code null} — keine Ausnahme —, wenn die Aktion keinen Screenshot hat, kein
     * `.thumbs`-Ordner bekannt ist, oder die Datei fehlt: Screenshots sind entbehrlich, ein
     * gelöschter `.thumbs`-Ordner darf die Schrittliste nicht zum Absturz bringen.
     */
    public Icon thumbnailIcon(int row) {
        Action action = actions.get(row);
        if (action.thumb == null || thumbsDir == null) {
            return null;
        }
        return thumbnailCache.computeIfAbsent(action.thumb, this::loadScaledIcon);
    }

    private Icon loadScaledIcon(String filename) {
        try {
            BufferedImage image = ImageIO.read(thumbsDir.resolve(filename).toFile());
            if (image == null) {
                return null;
            }
            Image scaled = image.getScaledInstance(PREVIEW_WIDTH, PREVIEW_HEIGHT, Image.SCALE_SMOOTH);
            return new ImageIcon(scaled);
        } catch (IOException e) {
            // Vorschaubild ist entbehrlich (`docs/plan.md` §11) — die Zeile bleibt dann ohne Bild
            return null;
        }
    }

    /** Auch vom Schritt-Editor genutzt ({@link ActionEditDialog}), daher paketsichtbar statt privat. */
    static String typeLabel(Action action) {
        String simpleName = action.getClass().getSimpleName();
        String withoutSuffix = simpleName.endsWith("Action")
                ? simpleName.substring(0, simpleName.length() - "Action".length())
                : simpleName;
        // CamelCase -> SCREAMING_SNAKE_CASE, passend zum "type"-Feld im JSON (`docs/plan.md` §5)
        return withoutSuffix.replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase();
    }

    private String describe(Action action) {
        return switch (action) {
            case ClickElementAction a -> a.targetLabel() + " · " + clickDetails(a);
            case ClickAction a -> clickDetails(a);
            case MouseDownAction a -> point(a.x, a.y) + " " + a.button;
            case MouseUpAction a -> point(a.x, a.y) + " " + a.button;
            case DragAction a -> a.from != null && a.to != null
                    ? "von " + point(a.from[0], a.from[1]) + " nach " + point(a.to[0], a.to[1])
                    : pointCount(a.path);
            case MoveAction a -> pointCount(a.path);
            case ScrollAction a -> a.amount + (Boolean.TRUE.equals(a.horizontal) ? " horizontal" : "");
            case HotkeyAction a -> String.join("+", a.keys);
            case KeyAction a -> a.location != null ? a.key + " (" + a.location + ")" : a.key;
            case TypeTextAction a -> truncate(a.text);
            case RunMacroAction a -> a.macro == null ? "" : "→ " + MacroReference.displayName(a.macro);
            // Action ist eine offene Registry (Invariante 3) — WaitAction hat keine Details,
            // und künftige Typen landen hier ohne Fehler, nur ohne Detailtext.
            default -> "";
        };
    }

    private String clickDetails(ClickAction a) {
        return point(a.x, a.y) + " " + a.button + (a.count > 1 ? " x" + a.count : "");
    }

    private String point(double x, double y) {
        return "(" + Math.round(x) + ", " + Math.round(y) + ")";
    }

    private String pointCount(List<double[]> path) {
        return path == null ? "" : path.size() + " Punkte";
    }

    private String truncate(String text) {
        if (text == null) {
            return "";
        }
        String oneLine = text.replace("\n", "⏎");
        return oneLine.length() > DETAILS_MAX_LENGTH
                ? "\"" + oneLine.substring(0, DETAILS_MAX_LENGTH) + "…\""
                : "\"" + oneLine + "\"";
    }
}
