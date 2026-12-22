package org.repeato.player;

import org.repeato.model.MacroReference;
import org.repeato.model.Macro;
import org.repeato.model.action.Action;
import org.repeato.model.action.RunMacroAction;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Vorprüfung der Aufrufkette vor der ersten Eingabe (`docs/plan.md` §27): lädt jedes per
 * {@code RUN_MACRO} erreichbare Makro genau einmal und weist fehlende oder ungültige Ziele,
 * Zyklen und zu tiefe Verschachtelung ab — damit eine Wiedergabe entweder vollständig
 * abspielbar ist oder gar nicht erst startet, statt mittendrin zu scheitern.
 */
public final class MacroLinker {

    /** Höchste erlaubte Aufruftiefe; die direkten Aufrufe des Hauptmakros sind Ebene 1. */
    public static final int MAX_DEPTH = 10;

    private static final String SELF_LABEL = "(dieses Makro)";

    private MacroLinker() {
    }

    /**
     * @param rootPath Verweis-Schreibweise des Hauptmakros, für die Selbstaufruf-Erkennung;
     *                 {@code null}, wenn es (noch) keine Datei hat
     * @return alle erreichbaren Untermakros, Schlüssel ist der normierte Verweis ({@link MacroReference#normalize})
     */
    public static Map<String, Macro> link(Macro root, String rootPath, MacroResolver resolver)
            throws MacroLinkException {
        Map<String, Macro> linked = new HashMap<>();
        List<String> stack = new ArrayList<>();
        stack.add(rootPath != null ? MacroReference.normalize(rootPath) : null);
        visit(root, stack, resolver, linked);
        return linked;
    }

    private static void visit(Macro macro, List<String> stack, MacroResolver resolver, Map<String, Macro> linked)
            throws MacroLinkException {
        List<Action> actions = macro.actions != null ? macro.actions : List.of();
        for (int i = 0; i < actions.size(); i++) {
            if (!(actions.get(i) instanceof RunMacroAction run)) {
                continue;
            }
            String where = "Makro-Aufruf in Schritt " + (i + 1) + " von " + label(stack.get(stack.size() - 1));
            if (run.macro == null || run.macro.isBlank()) {
                throw new MacroLinkException(where + ": Aufruf ohne Ziel");
            }
            String target = MacroReference.normalize(run.macro);
            int cycleStart = stack.indexOf(target);
            if (cycleStart >= 0) {
                throw new MacroLinkException("Zyklischer Makro-Aufruf: " + chain(stack.subList(cycleStart, stack.size()), target));
            }
            if (stack.size() > MAX_DEPTH) {
                throw new MacroLinkException(where + ": Verschachtelung tiefer als " + MAX_DEPTH + " Ebenen ("
                        + chain(stack, target) + ")");
            }
            Macro sub = linked.get(target);
            if (sub == null) {
                sub = load(resolver, target, where);
                linked.put(target, sub);
            }
            stack.add(target);
            visit(sub, stack, resolver, linked);
            stack.remove(stack.size() - 1);
        }
    }

    private static Macro load(MacroResolver resolver, String target, String where) throws MacroLinkException {
        try {
            return resolver.resolve(target);
        } catch (NoSuchFileException e) {
            throw new MacroLinkException(where + ": " + target + " nicht gefunden", e);
        } catch (IOException e) {
            throw new MacroLinkException(where + ": " + target + " nicht lesbar — " + e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            throw new MacroLinkException(where + ": ungültiger Verweis — " + e.getMessage(), e);
        }
    }

    private static String chain(List<String> path, String next) {
        List<String> labels = new ArrayList<>();
        for (String p : path) {
            labels.add(label(p));
        }
        labels.add(label(next));
        return String.join(" → ", labels);
    }

    /** Anzeigename eines Verweises — ohne Endung, wie überall in der UI (`docs/plan.md` §12). */
    private static String label(String macroPath) {
        if (macroPath == null) {
            return SELF_LABEL;
        }
        return MacroReference.displayName(macroPath);
    }
}
