package org.repeato.store;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.repeato.model.CoordinateMode;
import org.repeato.model.Macro;
import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;
import org.repeato.model.action.Action;
import org.repeato.model.action.ClickAction;
import org.repeato.model.action.WaitAction;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoreTest {

    private Macro macro(String description) {
        Macro macro = new Macro();
        macro.formatVersion = 1;
        macro.description = description;
        macro.createdAt = OffsetDateTime.parse("2026-08-28T10:15:00+02:00");
        macro.coordinateMode = CoordinateMode.ABSOLUTE;
        macro.recordedScreens = List.of(new ScreenInfo(0, true, 0, 0, 1920, 1080));
        WaitAction wait = new WaitAction();
        wait.delay = 100;
        macro.actions = List.of(wait);
        return macro;
    }

    @Test
    void legtMacrosOrdnerBeimErstenMalAn(@TempDir Path tmp) throws IOException {
        Path root = tmp.resolve(".repeato");
        Store store = new Store(root);

        store.ensureInitialized();

        assertTrue(Files.isDirectory(root.resolve("macros")));
    }

    @Test
    void schraenktRechteDesWurzelverzeichnissesBeimErstenAnlegenEin(@TempDir Path tmp) throws IOException {
        assumeSupportsPosixPermissions();
        Path root = tmp.resolve(".repeato");
        Store store = new Store(root);

        store.ensureInitialized();

        assertEquals("rwx------", java.nio.file.attribute.PosixFilePermissions.toString(
                Files.getPosixFilePermissions(root)));
    }

    /** Konfigurierbares Arbeitsverzeichnis für Makros (S9, `docs/plan.md` §15). */
    @Test
    void getrenntesMakroverzeichnisWirdEigenstaendigAngelegtUndEingeschraenkt(@TempDir Path tmp) throws IOException {
        assumeSupportsPosixPermissions();
        Path root = tmp.resolve(".repeato");
        Path customMacrosRoot = tmp.resolve("woanders/meine-makros");
        Store store = new Store(root, customMacrosRoot);

        store.ensureInitialized();

        assertTrue(Files.isDirectory(customMacrosRoot));
        assertEquals(customMacrosRoot, store.macrosRoot());
        assertEquals("rwx------", java.nio.file.attribute.PosixFilePermissions.toString(
                Files.getPosixFilePermissions(root)));
        assertEquals("rwx------", java.nio.file.attribute.PosixFilePermissions.toString(
                Files.getPosixFilePermissions(customMacrosRoot)));
    }

    @Test
    void ruehrtRechteEinesSchonVorhandenenWurzelverzeichnissesNichtAn(@TempDir Path tmp) throws IOException {
        assumeSupportsPosixPermissions();
        Path root = tmp.resolve(".repeato");
        Files.createDirectories(root);
        Files.setPosixFilePermissions(root, java.nio.file.attribute.PosixFilePermissions.fromString("rwxr-xr-x"));
        Store store = new Store(root);

        store.ensureInitialized();

        assertEquals("rwxr-xr-x", java.nio.file.attribute.PosixFilePermissions.toString(
                Files.getPosixFilePermissions(root)));
    }

    @Test
    void speichertUndLaedtNeuesMakro(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();

        Path relativePath = Path.of("Buchhaltung", "rechnung-anlegen.macro.json");
        LoadedMacro saved = store.createNew(relativePath, macro("Rechnung anlegen"));

        assertTrue(Files.exists(store.macrosRoot().resolve(relativePath)));
        LoadedMacro loaded = store.load(relativePath);
        assertEquals("Rechnung anlegen", loaded.macro().description);
        assertEquals(saved.lastModified(), loaded.lastModified());
    }

    @Test
    void baumSpiegeltOrdnerAlsKategorienUndFiltertThumbsUndFremdeDateien(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        store.createNew(Path.of("Buchhaltung", "rechnung-anlegen.macro.json"), macro("a"));
        store.createNew(Path.of("Buchhaltung", "monatsabschluss.macro.json"), macro("b"));
        store.createNew(Path.of("Tests", "login-flow.macro.json"), macro("c"));
        Files.createDirectories(store.macrosRoot().resolve("Buchhaltung").resolve("rechnung-anlegen.thumbs"));
        Files.writeString(store.macrosRoot().resolve("Buchhaltung").resolve("notizen.txt"), "kein Makro");

        List<TreeEntry> tree = store.listTree();

        assertEquals(2, tree.size());
        TreeEntry.Category buchhaltung = (TreeEntry.Category) tree.get(0);
        assertEquals("Buchhaltung", buchhaltung.name());
        assertEquals(2, buchhaltung.children().size());
        assertTrue(buchhaltung.children().stream().allMatch(e -> e instanceof TreeEntry.MacroEntry));
        assertEquals(
                List.of("monatsabschluss", "rechnung-anlegen"),
                buchhaltung.children().stream().map(TreeEntry::name).sorted().toList());

        TreeEntry.Category tests = (TreeEntry.Category) tree.get(1);
        assertEquals("Tests", tests.name());
        assertEquals(1, tests.children().size());
    }

    @Test
    void erkenntExterneAenderungBeimSpeichern(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("login-flow.macro.json");
        LoadedMacro loaded = store.createNew(relativePath, macro("Original"));

        // externe Änderung simulieren: Datei ändert sich, ohne dass der Store davon weiß
        Path absolute = store.macrosRoot().resolve(relativePath);
        Files.writeString(absolute, "extern veraendert");
        Files.setLastModifiedTime(absolute, FileTime.from(Instant.now().plusSeconds(30)));

        Macro geaendert = loaded.macro();
        geaendert.description = "Meine Änderung";
        assertThrows(ExternalChangeException.class, () -> store.save(new LoadedMacro(
                relativePath, geaendert, loaded.lastModified())));
    }

    @Test
    void speichertOhneKonfliktBeiUnveraenderterDatei(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("login-flow.macro.json");
        LoadedMacro loaded = store.createNew(relativePath, macro("Original"));

        loaded.macro().description = "Geändert";
        LoadedMacro resaved = store.save(loaded);

        assertEquals("Geändert", store.load(relativePath).macro().description);
        assertEquals(resaved.lastModified(), store.load(relativePath).lastModified());
    }

    /** Nachträgliches Setzen der Beschreibung (`docs/plan.md` §29). */
    @Test
    void setztBeschreibungNachtraeglich(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Buchhaltung", "rechnung.macro.json");
        store.createNew(relativePath, macro(null));

        LoadedMacro updated = store.updateDescription(relativePath, "  Rechnung anlegen ");

        LoadedMacro reloaded = store.load(relativePath);
        assertEquals("Rechnung anlegen", reloaded.macro().description);
        assertEquals(1, reloaded.macro().actions.size());
        assertEquals(reloaded.lastModified(), updated.lastModified());
    }

    @Test
    void leereBeschreibungEntferntDasFeldAusDerDatei(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("rechnung.macro.json");
        store.createNew(relativePath, macro("Alt"));

        store.updateDescription(relativePath, " ");

        assertEquals(null, store.load(relativePath).macro().description);
        assertFalse(Files.readString(store.macrosRoot().resolve(relativePath)).contains("description"));
    }

    @Test
    void beschreibungFuerFehlendesMakroWirftNoSuchFile(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();

        assertThrows(java.nio.file.NoSuchFileException.class,
                () -> store.updateDescription(Path.of("gibtsnicht.macro.json"), "x"));
    }

    /** Offenes Makro im Editor: ungespeicherte In-place-Änderungen an Aktionen dürfen nicht mitgeschrieben werden. */
    @Test
    void beschreibungFuerOffenesMakroSchreibtNurDieBeschreibung(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("rechnung.macro.json");
        LoadedMacro offen = store.createNew(relativePath, macro(null));
        ((WaitAction) offen.macro().actions.get(0)).delay = 9999;

        LoadedMacro updated = store.updateDescription(offen, "Neu");

        Macro aufPlatte = store.load(relativePath).macro();
        assertEquals("Neu", aufPlatte.description);
        assertEquals(100, ((WaitAction) aufPlatte.actions.get(0)).delay);
        assertEquals(store.load(relativePath).lastModified(), updated.lastModified());
    }

    @Test
    void beschreibungFuerOffenesMakroErkenntExterneAenderung(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("rechnung.macro.json");
        LoadedMacro offen = store.createNew(relativePath, macro("Alt"));
        Path absolute = store.macrosRoot().resolve(relativePath);
        Files.setLastModifiedTime(absolute, FileTime.from(Instant.now().plusSeconds(30)));

        assertThrows(ExternalChangeException.class, () -> store.updateDescription(offen, "Neu"));
        assertEquals("Alt", store.load(relativePath).macro().description);
    }

    @Test
    void benenntMakroUm(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Buchhaltung", "alt.macro.json");
        store.createNew(relativePath, macro("Original"));

        Path neuerPfad = store.rename(relativePath, "neu");

        assertEquals(Path.of("Buchhaltung", "neu.macro.json"), neuerPfad);
        assertFalse(Files.exists(store.macrosRoot().resolve(relativePath)));
        assertTrue(Files.exists(store.macrosRoot().resolve(neuerPfad)));
    }

    @Test
    void verschiebtMakroInAndereKategorie(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Buchhaltung", "rechnung.macro.json");
        store.createNew(relativePath, macro("Original"));

        Path neuerPfad = store.move(relativePath, Path.of("Archiv", "2026"));

        assertEquals(Path.of("Archiv", "2026", "rechnung.macro.json"), neuerPfad);
        assertFalse(Files.exists(store.macrosRoot().resolve(relativePath)));
        assertTrue(Files.exists(store.macrosRoot().resolve(neuerPfad)));
    }

    // ------------------------------------------------------------------ Screenshots (S7)

    private Macro macroWithThumbnail(String description) {
        Macro macro = macro(description);
        ClickAction click = new ClickAction();
        click.button = MouseButton.LEFT;
        click.x = 0.5;
        click.y = 0.5;
        click.capturedThumbnail = new BufferedImage(4, 3, BufferedImage.TYPE_INT_ARGB);
        macro.actions = List.of(click);
        return macro;
    }

    @Test
    void schreibtScreenshotAlsPngInThumbsOrdnerUndSetztThumbFeld(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Buchhaltung", "rechnung-anlegen.macro.json");

        store.createNew(relativePath, macroWithThumbnail("mit Screenshot"));

        Path thumbFile = store.macrosRoot().resolve("Buchhaltung").resolve("rechnung-anlegen.thumbs").resolve("0001.png");
        assertTrue(Files.exists(thumbFile));
        assertEquals(4, ImageIO.read(thumbFile.toFile()).getWidth());

        Action loadedAction = store.load(relativePath).macro().actions.get(0);
        assertEquals("0001.png", loadedAction.thumb);
    }

    @Test
    void legtKeinenThumbsOrdnerAnWennKeineAktionEinenScreenshotHat(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("login-flow.macro.json");

        store.createNew(relativePath, macro("ohne Screenshot"));

        assertFalse(Files.isDirectory(store.macrosRoot().resolve("login-flow.thumbs")));
    }

    @Test
    void benennenVerschiebtVorhandenenThumbsOrdnerMit(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Buchhaltung", "alt.macro.json");
        store.createNew(relativePath, macroWithThumbnail("Original"));

        Path neuerPfad = store.rename(relativePath, "neu");

        assertFalse(Files.isDirectory(store.macrosRoot().resolve("Buchhaltung").resolve("alt.thumbs")));
        assertTrue(Files.exists(
                store.macrosRoot().resolve("Buchhaltung").resolve("neu.thumbs").resolve("0001.png")));
        assertEquals(Path.of("Buchhaltung", "neu.macro.json"), neuerPfad);
    }

    @Test
    void verschiebenInAndereKategorieVerschiebtVorhandenenThumbsOrdnerMit(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Buchhaltung", "rechnung.macro.json");
        store.createNew(relativePath, macroWithThumbnail("Original"));

        Path neuerPfad = store.move(relativePath, Path.of("Archiv", "2026"));

        assertTrue(Files.exists(
                store.macrosRoot().resolve("Archiv").resolve("2026").resolve("rechnung.thumbs").resolve("0001.png")));
        assertEquals(Path.of("Archiv", "2026", "rechnung.macro.json"), neuerPfad);
    }

    @Test
    void benennenOhneVorhandenenThumbsOrdnerWirftKeinenFehler(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("alt.macro.json");
        store.createNew(relativePath, macro("Original"));

        Path neuerPfad = store.rename(relativePath, "neu");

        assertEquals(Path.of("neu.macro.json"), neuerPfad);
    }

    // --- Löschen (`docs/plan.md` §28) ----------------------------------------------------

    /** Protokolliert statt wirklich in den Papierkorb zu verschieben — entfernt aber wie der echte. */
    private static final class FakeTrash implements Trash {
        private final boolean available;
        private final boolean accepts;
        final List<Path> trashed = new java.util.ArrayList<>();

        FakeTrash(boolean available, boolean accepts) {
            this.available = available;
            this.accepts = accepts;
        }

        @Override
        public boolean isAvailable() {
            return available;
        }

        @Override
        public boolean moveToTrash(Path path) throws IOException {
            if (!accepts) {
                return false;
            }
            trashed.add(path);
            if (Files.isDirectory(path)) {
                try (var walk = Files.walk(path)) {
                    for (Path p : walk.sorted(java.util.Comparator.reverseOrder()).toList()) {
                        Files.delete(p);
                    }
                }
            } else {
                Files.delete(path);
            }
            return true;
        }
    }

    @Test
    void loeschenVerschiebtMakroUndThumbsOrdnerInDenPapierkorb(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Buchhaltung", "rechnung.macro.json");
        store.createNew(relativePath, macroWithThumbnail("Original"));
        FakeTrash trash = new FakeTrash(true, true);

        Store.DeleteOutcome outcome = store.delete(relativePath, trash);

        assertEquals(Store.DeleteOutcome.TRASHED, outcome);
        Path category = store.macrosRoot().resolve("Buchhaltung");
        assertEquals(List.of(category.resolve("rechnung.macro.json"), category.resolve("rechnung.thumbs")),
                trash.trashed);
        assertFalse(Files.exists(category.resolve("rechnung.macro.json")));
        assertFalse(Files.exists(category.resolve("rechnung.thumbs")));
        assertTrue(Files.isDirectory(category), "Kategorie-Ordner bleibt stehen");
    }

    @Test
    void loeschenOhneThumbsOrdnerVerschiebtNurDieMakrodatei(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("login.macro.json");
        store.createNew(relativePath, macro("ohne Screenshot"));
        FakeTrash trash = new FakeTrash(true, true);

        store.delete(relativePath, trash);

        assertEquals(List.of(store.macrosRoot().resolve("login.macro.json")), trash.trashed);
    }

    @Test
    void loeschenOhnePapierkorbEntferntMakroUndThumbsOrdnerEndgueltig(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Buchhaltung", "rechnung.macro.json");
        store.createNew(relativePath, macroWithThumbnail("Original"));
        FakeTrash trash = new FakeTrash(false, true);

        Store.DeleteOutcome outcome = store.delete(relativePath, trash);

        assertEquals(Store.DeleteOutcome.DELETED, outcome);
        assertTrue(trash.trashed.isEmpty());
        Path category = store.macrosRoot().resolve("Buchhaltung");
        assertFalse(Files.exists(category.resolve("rechnung.macro.json")));
        assertFalse(Files.exists(category.resolve("rechnung.thumbs")));
        assertTrue(store.listTree().stream()
                .allMatch(e -> e instanceof TreeEntry.Category c && c.children().isEmpty()));
    }

    @Test
    void loeschenEinerFehlendenDateiWirftNoSuchFile(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();

        assertThrows(java.nio.file.NoSuchFileException.class,
                () -> store.delete(Path.of("gibt-es-nicht.macro.json"), new FakeTrash(true, true)));
    }

    @Test
    void abgelehnterPapierkorbIstEinFehlerUndLaesstDieDateiStehen(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("login.macro.json");
        store.createNew(relativePath, macro("Original"));

        assertThrows(IOException.class, () -> store.delete(relativePath, new FakeTrash(true, false)));
        assertTrue(Files.exists(store.macrosRoot().resolve(relativePath)));
    }

    // --- Dateiname als Identität (`docs/plan.md` §12) ------------------------------------

    @Test
    void baseNameSchneidetDieMakroEndungAb() {
        assertEquals("rechnung", Store.baseName(Path.of("Archiv", "rechnung.macro.json")));
    }

    @Test
    void baseNameLaesstFremdeEndungenStehen() {
        assertEquals("notiz.txt", Store.baseName(Path.of("notiz.txt")));
    }

    /** Nur die echte Endung fällt weg — eine Datei mit angehängtem Suffix bleibt vollständig. */
    @Test
    void baseNameSchneidetNurAmEndeAb() {
        assertEquals("rechnung.macro.json.bak", Store.baseName(Path.of("rechnung.macro.json.bak")));
    }

    private static void assumeSupportsPosixPermissions() {
        org.junit.jupiter.api.Assumptions.assumeTrue(
                java.nio.file.FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
    }
}
