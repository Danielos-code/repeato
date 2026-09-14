package org.repeato.store;

import org.repeato.io.MacroCodec;
import org.repeato.model.Macro;
import org.repeato.model.action.Action;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Verwaltet Makrodateien unter einem Wurzelverzeichnis (`docs/plan.md` §12). Das
 * Dateisystem ist die einzige Wahrheit — kein Index, keine Datenbank. Unterordner sind
 * Kategorien, der Dateiname (ohne Endung) ist die Identität eines Makros.
 */
public class Store {

    public static final String MACRO_EXTENSION = ".macro.json";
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
     * Legt Wurzel- und Makroverzeichnis an, falls noch nicht vorhanden, und schränkt jedes
     * davon dabei auf den Besitzer ein ({@link DirectoryPermissions}) — bei getrenntem
     * Makroverzeichnis (S9) beide unabhängig voneinander. Rührt die Rechte eines bereits
     * vorhandenen Verzeichnisses nicht an.
     */
    public void ensureInitialized() throws IOException {
        boolean rootExistedBefore = Files.exists(root);
        boolean macrosRootExistedBefore = Files.exists(macrosRoot);
        Files.createDirectories(root);
        Files.createDirectories(macrosRoot);
        if (!rootExistedBefore) {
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
        String fileName = path.getFileName().toString();
        return fileName.endsWith(MACRO_EXTENSION)
                ? fileName.substring(0, fileName.length() - MACRO_EXTENSION.length())
                : fileName;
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
}
