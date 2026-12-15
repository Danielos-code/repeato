package org.repeato.deletion;

import org.repeato.model.Macro;
import org.repeato.model.MacroReference;
import org.repeato.model.action.RunMacroAction;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.store.TreeEntry;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Was das Löschen eines Baumknotens mit sich zieht (`docs/plan.md` §29): betroffene Makros,
 * mitzulöschende Zeitpläne, Aufrufer von außen. Reiner Kern — die UI fragt damit nach und
 * bereinigt danach die Zeitpläne, entscheidet aber selbst nichts.
 *
 * <p>Liegt in einem eigenen Paket, weil es Store-Baum und Zeitpläne verbindet und
 * {@code schedule} schon von {@code store} abhängt.
 */
public final class DeletionImpact {

    /** Lädt ein Makro über seinen relativen Pfad — in der App {@code store.load(p).macro()}. */
    @FunctionalInterface
    public interface MacroLoader {
        Macro load(Path relativePath) throws IOException;
    }

    /** Löschumfang: ein Makro genau sich selbst, eine Kategorie alles echt darunter. */
    private record Scope(Path targetPath, boolean category) {

        static Scope of(TreeEntry target) {
            return new Scope(target.relativePath().normalize(), target instanceof TreeEntry.Category);
        }

        boolean covers(Path macroPath) {
            Path normalized = macroPath.normalize();
            return category
                    ? normalized.startsWith(targetPath) && !normalized.equals(targetPath)
                    : normalized.equals(targetPath);
        }

        /** Wie {@link #covers}, aber für einen Verweis in §27-Schreibweise; unbrauchbare Verweise nie. */
        boolean coversReference(String reference) {
            return referencePath(reference).filter(this::covers).isPresent();
        }
    }

    private final TreeEntry target;
    private final Scope scope;
    private final List<Path> affectedMacros;
    private final List<ScheduleEntry> schedulesToRemove;
    private final List<Path> externalCallers;

    private DeletionImpact(TreeEntry target, Scope scope, List<Path> affectedMacros,
                           List<ScheduleEntry> schedulesToRemove, List<Path> externalCallers) {
        this.target = target;
        this.scope = scope;
        this.affectedMacros = affectedMacros;
        this.schedulesToRemove = schedulesToRemove;
        this.externalCallers = externalCallers;
    }

    /**
     * @param tree      der ganze Makrobaum, wie ihn {@code Store.listTree()} liefert — Grundlage der Aufrufersuche
     * @param schedules alle Zeitplan-Einträge
     */
    public static DeletionImpact of(TreeEntry target, List<TreeEntry> tree, MacroLoader loader,
                                    List<ScheduleEntry> schedules) {
        Scope scope = Scope.of(target);
        List<Path> affected = target instanceof TreeEntry.Category category
                ? TreeEntry.flattenMacros(category.children()).stream().map(TreeEntry::relativePath).toList()
                : List.of(target.relativePath());
        List<ScheduleEntry> toRemove = schedules.stream()
                .filter(entry -> scope.coversReference(entry.macroPath))
                .toList();
        List<Path> callers = TreeEntry.flattenMacros(tree).stream()
                .map(TreeEntry::relativePath)
                .filter(candidate -> !scope.covers(candidate))
                .filter(candidate -> calls(candidate, loader, scope))
                .sorted(Comparator.comparing(MacroReference::of))
                .toList();
        return new DeletionImpact(target, scope, affected, toRemove, callers);
    }

    private static boolean calls(Path candidate, MacroLoader loader, Scope scope) {
        Macro macro;
        try {
            macro = loader.load(candidate);
        } catch (IOException e) {
            return false; // unlesbares Makro: kann nichts aufrufen, was wir wüssten — Löschen scheitert nicht daran
        }
        return macro != null && macro.actions != null && macro.actions.stream()
                .anyMatch(action -> action instanceof RunMacroAction call && scope.coversReference(call.macro));
    }

    /** Verweis-Schreibweise (§27) → normalisierter relativer Pfad; leer, wenn der Verweis unbrauchbar ist. */
    private static Optional<Path> referencePath(String reference) {
        if (reference == null || reference.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Path.of("", MacroReference.normalize(reference).split("/")).normalize());
        } catch (InvalidPathException e) {
            return Optional.empty();
        }
    }

    /** Der Baumknoten, der gelöscht werden soll. */
    public TreeEntry target() {
        return target;
    }

    public boolean isCategory() {
        return scope.category();
    }

    /** Alle Makros, die mit gelöscht werden — bei einer Kategorie rekursiv. */
    public List<Path> affectedMacros() {
        return affectedMacros;
    }

    public boolean affects(Path relativeMacroPath) {
        return scope.covers(relativeMacroPath);
    }

    public List<ScheduleEntry> schedulesToRemove() {
        return schedulesToRemove;
    }

    /** {@code all} ohne die mitzulöschenden Einträge, Reihenfolge erhalten — zum Zurückschreiben. */
    public List<ScheduleEntry> remainingSchedules(List<ScheduleEntry> all) {
        return all.stream().filter(entry -> schedulesToRemove.stream().noneMatch(r -> r == entry)).toList();
    }

    /** Makros außerhalb des Löschumfangs, die ein betroffenes Makro per {@code RUN_MACRO} aufrufen, sortiert. */
    public List<Path> externalCallers() {
        return externalCallers;
    }
}
