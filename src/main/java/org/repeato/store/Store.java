package org.repeato.store;

import org.repeato.io.MacroCodec;
import org.repeato.model.Macro;
import org.repeato.model.MacroDescription;
import org.repeato.model.MacroReference;
import org.repeato.model.action.Action;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Verwaltet Makrodateien unter einem Wurzelverzeichnis (`docs/plan.md` §12). Das
 * Dateisystem ist die einzige Wahrheit — kein Index, keine Datenbank. Unterordner sind
 * Kategorien, der Dateiname (ohne Endung) ist die Identität eines Makros.
 */
public class Store {

    public static final String MACRO_EXTENSION = MacroReference.EXTENSION;
    private static final Pattern WINDOWS_DRIVE = Pattern.compile("[A-Za-z]:.*");
    private static final String THUMBS_SUFFIX = ".thumbs";

    private final Path root;
    private final Path macrosRoot;
    private final MacroCodec codec = new MacroCodec();

    public Store(Path root) {
        this(root, root.resolve("macros"));
    }

    /**
     * Konfigurierbares Arbeitsverzeichnis für Makros (`docs/plan.md` §15, S9) — unabhängig
     * vom festen {@code root} für {@code settings.json}/{@code schedule.json}/{@code logs/}.
     * {@code macrosRoot} muss nicht unter {@code root} liegen.
     */
    public Store(Path root, Path macrosRoot) {
        this.root = root;
        this.macrosRoot = macrosRoot;
    }

    public static Path defaultRoot() {
        return Path.of(System.getProperty("user.home"), ".repeato");
    }

    public Path macrosRoot() {
        return macrosRoot;
    }

    /**
     * Legt Wurzel- und Makroverzeichnis an, falls noch nicht vorhanden, und schränkt sie auf
     * den Besitzer ein ({@link DirectoryPermissions}).
     *
     * <p>Das Wurzelverzeichnis wird bei jedem Start geprüft, nicht nur beim Anlegen: Logback legt
     * {@code logs/} darin an, bevor der Store läuft (`docs/plan.md` §37). Ein bereits
     * vorhandenes getrenntes Makroverzeichnis (S9) bleibt unberührt, es kann absichtlich
     * geteilt sein.
     */
    public void ensureInitialized() throws IOException {
        boolean rootExistedBefore = Files.exists(root);
        boolean macrosRootExistedBefore = Files.exists(macrosRoot);
        Files.createDirectories(root);
        Files.createDirectories(macrosRoot);
        if (!rootExistedBefore || DirectoryPermissions.isOpenToOthers(root)) {
            DirectoryPermissions.restrictToOwner(root);
        }
        if (!macrosRootExistedBefore && !macrosRoot.equals(root.resolve("macros"))) {
            DirectoryPermissions.restrictToOwner(macrosRoot);
        }
    }

    public List<TreeEntry> listTree() throws IOException {
        return listChildren(macrosRoot, Path.of(""));
    }

    private List<TreeEntry> listChildren(Path dir, Path relativeDir) throws IOException {
        List<TreeEntry> entries = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path entry : stream) {
                String fileName = entry.getFileName().toString();
                if (Files.isDirectory(entry)) {
                    if (fileName.endsWith(THUMBS_SUFFIX)) {
                        continue;
                    }
                    Path childRelativeDir = relativeDir.resolve(fileName);
                    entries.add(new TreeEntry.Category(
                            fileName, childRelativeDir, listChildren(entry, childRelativeDir)));
                } else if (fileName.endsWith(MACRO_EXTENSION)) {
                    entries.add(new TreeEntry.MacroEntry(
                            baseName(entry), relativeDir.resolve(fileName)));
                }
            }
        }
        entries.sort(Comparator.comparing((TreeEntry e) -> e instanceof TreeEntry.MacroEntry)
                .thenComparing(e -> e.name().toLowerCase()));
        return entries;
    }

    public LoadedMacro load(Path relativePath) throws IOException {
        Path absolute = macrosRoot.resolve(relativePath);
        Macro macro = codec.read(absolute);
        return new LoadedMacro(relativePath, macro, Files.getLastModifiedTime(absolute));
    }

    /**
     * Lädt das Ziel eines Makro-Verweises (`docs/plan.md` §27) — Gegenstück zum
     * {@code MacroResolver} des Players. Ein ungültiger Verweis wirft
     * {@link IllegalArgumentException}, ein fehlendes Ziel {@link IOException}.
     */
    public Macro loadReference(String reference) throws IOException {
        return load(resolveReference(reference)).macro();
    }

    /**
     * Wandelt einen Makro-Verweis in einen relativen Pfad um und weist alles ab, was aus dem
     * Makroverzeichnis herausführt oder kein Makro bezeichnet — ein von Hand editierter
     * Verweis darf keine beliebige Datei laden. Von Hand geschriebene {@code \}-Trenner
     * werden toleriert.
     */
    public Path resolveReference(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("Leerer Makro-Verweis");
        }
        String normalized = MacroReference.normalize(reference);
        if (normalized.startsWith("/") || WINDOWS_DRIVE.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Makro-Verweis muss relativ sein: " + reference);
        }
        if (!normalized.endsWith(MACRO_EXTENSION)) {
            throw new IllegalArgumentException("Makro-Verweis ohne Endung " + MACRO_EXTENSION + ": " + reference);
        }
        // nach den Prüfungen oben ist der Pfad relativ — normalisiert führt er nur über ein
        // führendes ".." aus dem Makroverzeichnis heraus
        Path relative = Path.of("", normalized.split("/")).normalize();
        if (relative.startsWith("..")) {
            throw new IllegalArgumentException("Makro-Verweis zeigt aus dem Makroverzeichnis heraus: " + reference);
        }
        return relative;
    }

    public LoadedMacro createNew(Path relativePath, Macro macro) throws IOException {
        Path absolute = macrosRoot.resolve(relativePath);
        Files.createDirectories(absolute.getParent());
        writeThumbnails(relativePath, macro.actions);
        codec.write(absolute, macro);
        return new LoadedMacro(relativePath, macro, Files.getLastModifiedTime(absolute));
    }

    /**
     * Schreibt die während der Aufnahme erfassten Klick-Screenshots (`docs/plan.md` §11) als
     * PNG in den `.thumbs`-Nebenordner und setzt dabei {@link Action#thumb}. Der Ordner wird
     * nur angelegt, wenn tatsächlich mindestens ein Screenshot vorhanden ist — Screenshots
     * sind entbehrlich, ein Makro ohne sie bekommt keinen leeren `.thumbs`-Ordner.
     */
    private void writeThumbnails(Path relativePath, List<Action> actions) throws IOException {
        Path thumbsDir = null;
        int index = 0;
        for (Action action : actions) {
            index++;
            if (action.capturedThumbnail == null) {
                continue;
            }
            if (thumbsDir == null) {
                thumbsDir = thumbsDir(relativePath);
                Files.createDirectories(thumbsDir);
            }
            String filename = String.format("%04d.png", index);
            ImageIO.write(action.capturedThumbnail, "png", thumbsDir.resolve(filename).toFile());
            action.thumb = filename;
        }
    }

    /**
     * Dateiname ohne {@link #MACRO_EXTENSION} — die Identität eines Makros ist sein Dateiname
     * (`docs/plan.md` §12), angezeigt wird er überall ohne Endung. Ein Name, der nicht auf die
     * Makro-Endung endet, bleibt unverändert.
     */
    public static String baseName(Path path) {
        return MacroReference.displayName(path.getFileName().toString());
    }

    /**
     * Leitet aus dem Makro-Pfad den absoluten Pfad seines `.thumbs`-Nebenordners ab
     * (`docs/plan.md` §11) — auch für die UI (Vorschauspalte), deshalb öffentlich.
     */
    public Path thumbsDir(Path relativePath) {
        String baseName = baseName(relativePath);
        Path parent = relativePath.getParent();
        Path relativeThumbsDir = parent != null
                ? parent.resolve(baseName + THUMBS_SUFFIX)
                : Path.of(baseName + THUMBS_SUFFIX);
        return macrosRoot.resolve(relativeThumbsDir);
    }

    /**
     * Speichert ein zuvor geladenes Makro und prüft dabei den Änderungszeitpunkt gegen den
     * beim Laden gemerkten Stand (`docs/plan.md` §14, "Externe Änderungen"). Weicht er ab
     * — Datei extern geändert oder inzwischen gelöscht — wird nicht überschrieben, sondern
     * {@link ExternalChangeException} geworfen; die Entscheidung (überschreiben/neu laden)
     * trifft die aufrufende Schicht.
     */
    public LoadedMacro save(LoadedMacro loaded) throws IOException {
        Path absolute = macrosRoot.resolve(loaded.relativePath());
        if (!Files.exists(absolute) || !Files.getLastModifiedTime(absolute).equals(loaded.lastModified())) {
            throw new ExternalChangeException(loaded.relativePath());
        }
        codec.write(absolute, loaded.macro());
        return new LoadedMacro(loaded.relativePath(), loaded.macro(), Files.getLastModifiedTime(absolute));
    }

    /**
     * Setzt die Beschreibung eines Makros nachträglich (`docs/plan.md` §33); Aktionen und übrige
     * Kopfdaten bleiben unverändert. Leere Eingabe entfernt das Feld ({@link MacroDescription#normalize}).
     */
    public LoadedMacro updateDescription(Path relativePath, String description) throws IOException {
        return updateDescription(load(relativePath), description);
    }

    /**
     * Wie {@link #updateDescription(Path, String)}, aber für ein im Editor offenes Makro: Geschrieben
     * wird der Stand von der Platte, nicht {@code basis.macro()} — dessen Aktionen kann der Editor
     * bereits ungespeichert in-place geändert haben. Die Konflikterkennung läuft trotzdem gegen den
     * Zeitstempel von {@code basis} ({@link ExternalChangeException}).
     */
    public LoadedMacro updateDescription(LoadedMacro basis, String description) throws IOException {
        Macro onDisk = load(basis.relativePath()).macro();
        onDisk.description = MacroDescription.normalize(description);
        return save(new LoadedMacro(basis.relativePath(), onDisk, basis.lastModified()));
    }

    /** Benennt ein Makro innerhalb seiner Kategorie um — verschiebt einen vorhandenen `.thumbs`-Nebenordner mit. */
    public Path rename(Path relativePath, String newBaseName) throws IOException {
        Path newRelativePath = relativePath.resolveSibling(newBaseName + MACRO_EXTENSION);
        moveFile(relativePath, newRelativePath);
        moveThumbsDirIfPresent(relativePath, newRelativePath);
        return newRelativePath;
    }

    /** Verschiebt ein Makro in eine andere (ggf. neue) Kategorie — inklusive `.thumbs`-Nebenordner, falls vorhanden. */
    public Path move(Path relativePath, Path newCategoryRelativeDir) throws IOException {
        Path newRelativePath = newCategoryRelativeDir.resolve(relativePath.getFileName());
        moveFile(relativePath, newRelativePath);
        moveThumbsDirIfPresent(relativePath, newRelativePath);
        return newRelativePath;
    }

    private void moveFile(Path fromRelative, Path toRelative) throws IOException {
        Path from = macrosRoot.resolve(fromRelative);
        Path to = macrosRoot.resolve(toRelative);
        Files.createDirectories(to.getParent());
        Files.move(from, to);
    }

    /** Kein Fehler, wenn kein `.thumbs`-Ordner existiert — Makros ohne Screenshots bleiben unberührt. */
    private void moveThumbsDirIfPresent(Path oldRelativePath, Path newRelativePath) throws IOException {
        Path oldThumbsDir = thumbsDir(oldRelativePath);
        if (!Files.isDirectory(oldThumbsDir)) {
            return;
        }
        Path newThumbsDir = thumbsDir(newRelativePath);
        Files.createDirectories(newThumbsDir.getParent());
        Files.move(oldThumbsDir, newThumbsDir);
    }

    // --- Löschen (S14, `docs/plan.md` §29) ------------------------------------------------

    /**
     * Das Makro ist schon im Papierkorb, nur sein {@code .thumbs}-Nebenordner nicht — kein
     * Grund, das Löschen als gescheitert zu melden, aber die UI soll den Ordner nennen.
     */
    public static final class ThumbsLeftBehindException extends IOException {
        private final Path thumbsDir;

        ThumbsLeftBehindException(Path thumbsDir, IOException cause) {
            super("Screenshot-Ordner blieb liegen: " + thumbsDir, cause);
            this.thumbsDir = thumbsDir;
        }

        public Path thumbsDir() {
            return thumbsDir;
        }
    }

    /**
     * Verschiebt ein Makro (Datei, danach ggf. {@code .thumbs}-Ordner) oder eine Kategorie
     * (als ganzer Ordner, ein einziger Papierkorb-Eintrag) in den Papierkorb. Scheitert die
     * Makrodatei, bleibt alles unverändert; scheitert nur der Thumbs-Ordner, ist das Makro
     * trotzdem weg und es kommt {@link ThumbsLeftBehindException}.
     */
    public void moveToTrash(Path relativePath, Trash trash) throws IOException {
        Path absolute = existingDeletionTarget(relativePath);
        boolean isCategory = Files.isDirectory(absolute);
        trash.moveToTrash(absolute);
        if (isCategory) {
            return;
        }
        Path thumbsDir = thumbsDir(relativePath);
        if (Files.isDirectory(thumbsDir)) {
            try {
                trash.moveToTrash(thumbsDir);
            } catch (IOException e) {
                throw new ThumbsLeftBehindException(thumbsDir, e);
            }
        }
    }

    /** Wie {@link #moveToTrash}, aber endgültig — für Plattformen ohne Papierkorb, nach ausdrücklicher Rückfrage. */
    public void deletePermanently(Path relativePath) throws IOException {
        Path absolute = existingDeletionTarget(relativePath);
        boolean isCategory = Files.isDirectory(absolute);
        deleteRecursively(absolute);
        if (isCategory) {
            return;
        }
        Path thumbsDir = thumbsDir(relativePath);
        if (Files.isDirectory(thumbsDir)) {
            deleteRecursively(thumbsDir);
        }
    }

    /**
     * Weist alles ab, was nicht echt unterhalb des Makroverzeichnisses liegt — auch das
     * Verzeichnis selbst. Ein Löschfehler hier wäre nicht mehr rückgängig zu machen.
     */
    private Path existingDeletionTarget(Path relativePath) throws IOException {
        if (relativePath.isAbsolute()) {
            throw new IllegalArgumentException("Löschziel muss relativ sein: " + relativePath);
        }
        Path normalized = relativePath.normalize();
        if (normalized.toString().isEmpty() || normalized.startsWith("..")) {
            throw new IllegalArgumentException("Löschziel liegt nicht im Makroverzeichnis: " + relativePath);
        }
        Path absolute = macrosRoot.resolve(normalized);
        if (!Files.exists(absolute)) {
            throw new NoSuchFileException(absolute.toString());
        }
        return absolute;
    }

    private static void deleteRecursively(Path absolute) throws IOException {
        Files.walkFileTree(absolute, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (exc != null) {
                    throw exc;
                }
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
