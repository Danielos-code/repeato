package org.repeato.store;

import org.repeato.io.MacroCodec;
import org.repeato.model.Macro;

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
        this.root = root;
        this.macrosRoot = root.resolve("macros");
    }

    public static Path defaultRoot() {
        return Path.of(System.getProperty("user.home"), ".repeato");
    }

    public Path macrosRoot() {
        return macrosRoot;
    }

    /**
     * Legt das Wurzelverzeichnis samt Makroordner an, falls noch nicht vorhanden, und
     * schränkt es dabei auf den Besitzer ein ({@link DirectoryPermissions}). Rührt die
     * Rechte eines bereits vorhandenen Verzeichnisses nicht an.
     */
    public void ensureInitialized() throws IOException {
        boolean existedBefore = Files.exists(root);
        Files.createDirectories(macrosRoot);
        if (!existedBefore) {
            DirectoryPermissions.restrictToOwner(root);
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
                    String name = fileName.substring(0, fileName.length() - MACRO_EXTENSION.length());
                    entries.add(new TreeEntry.MacroEntry(name, relativeDir.resolve(fileName)));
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
        codec.write(absolute, macro);
        return new LoadedMacro(relativePath, macro, Files.getLastModifiedTime(absolute));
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
     * Benennt ein Makro innerhalb seiner Kategorie um. Verschiebt (noch) keinen
     * `.thumbs`-Nebenordner mit — der kommt erst mit S7 dazu.
     */
    public Path rename(Path relativePath, String newBaseName) throws IOException {
        Path newRelativePath = relativePath.resolveSibling(newBaseName + MACRO_EXTENSION);
        moveFile(relativePath, newRelativePath);
        return newRelativePath;
    }

    /** Verschiebt ein Makro in eine andere (ggf. neue) Kategorie. */
    public Path move(Path relativePath, Path newCategoryRelativeDir) throws IOException {
        Path newRelativePath = newCategoryRelativeDir.resolve(relativePath.getFileName());
        moveFile(relativePath, newRelativePath);
        return newRelativePath;
    }

    private void moveFile(Path fromRelative, Path toRelative) throws IOException {
        Path from = macrosRoot.resolve(fromRelative);
        Path to = macrosRoot.resolve(toRelative);
        Files.createDirectories(to.getParent());
        Files.move(from, to);
    }
}
