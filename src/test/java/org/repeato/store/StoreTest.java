package org.repeato.store;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.repeato.model.MacroReference;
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
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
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

    /** Logback legt {@code logs/} an, bevor der Store läuft (`docs/plan.md` §37, KI-1). */
    @Test
    void schraenktRechteAuchEinWennDasLogVerzeichnisSchonExistiert(@TempDir Path tmp) throws IOException {
        assumeSupportsPosixPermissions();
        Path root = tmp.resolve(".repeato");
        Files.createDirectories(root.resolve("logs"));
        setPermissions(root, "rwxrwxr-x");

        new Store(root).ensureInitialized();

        assertEquals("rwx------", permissions(root));
    }

    @Test
    void korrigiertZuOffeneRechteEinerBestehendenInstallation(@TempDir Path tmp) throws IOException {
        assumeSupportsPosixPermissions();
        Path root = tmp.resolve(".repeato");
        Store store = new Store(root);
        store.ensureInitialized();
        setPermissions(root, "rwx--x--x");

        store.ensureInitialized();

        assertEquals("rwx------", permissions(root));
    }

    /** Strengere eigene Rechte bleiben — korrigiert wird nur der Zugriff von Gruppe und anderen. */
    @Test
    void laesstRechteOhneFremdzugriffUnveraendert(@TempDir Path tmp) throws IOException {
        assumeSupportsPosixPermissions();
        Path root = tmp.resolve(".repeato");
        Files.createDirectories(root.resolve("macros"));
        setPermissions(root, "r-x------");

        new Store(root).ensureInitialized();

        assertEquals("r-x------", permissions(root));
    }

    /** Ein eigenes Makroverzeichnis kann absichtlich geteilt sein. */
    @Test
    void ruehrtRechteEinesVorhandenenEigenenMakroverzeichnissesNichtAn(@TempDir Path tmp) throws IOException {
        assumeSupportsPosixPermissions();
        Path root = tmp.resolve(".repeato");
        Path customMacrosRoot = tmp.resolve("geteilt");
        Files.createDirectories(customMacrosRoot);
        setPermissions(customMacrosRoot, "rwxr-xr-x");

        new Store(root, customMacrosRoot).ensureInitialized();

        assertEquals("rwxr-xr-x", permissions(customMacrosRoot));
        assertEquals("rwx------", permissions(root));
    }

    private static void setPermissions(Path dir, String permissions) throws IOException {
        Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString(permissions));
    }

    private static String permissions(Path dir) throws IOException {
        return PosixFilePermissions.toString(Files.getPosixFilePermissions(dir));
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
    void erkenntExternGeloeschteDateiBeimSpeichern(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        LoadedMacro loaded = store.createNew(Path.of("login-flow.macro.json"), macro("Original"));
        Files.delete(store.macrosRoot().resolve(loaded.relativePath()));

        assertThrows(ExternalChangeException.class, () -> store.save(loaded));
    }

    @Test
    void schreibtMehrereScreenshotsInDenselbenOrdner(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        ClickAction first = new ClickAction();
        first.capturedThumbnail = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        ClickAction second = new ClickAction();
        second.capturedThumbnail = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        Macro macro = macro("Zwei Klicks");
        macro.actions = List.of(first, second);

        store.createNew(Path.of("klicks.macro.json"), macro);

        Path thumbs = store.macrosRoot().resolve("klicks.thumbs");
        assertTrue(Files.exists(thumbs.resolve("0001.png")));
        assertTrue(Files.exists(thumbs.resolve("0002.png")));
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

    /** Nachträgliches Setzen der Beschreibung (`docs/plan.md` §33). */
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

    /**
     * Offener Fund aus §33: Ein im Editor offenes Makro wird umbenannt — der Editor hängt seinen
     * Stand per {@link LoadedMacro#relocatedTo} auf den neuen Pfad um und speichert danach ohne
     * Konflikt-Rückfrage (das Umbenennen erhält den Änderungszeitpunkt der Datei).
     */
    @Test
    void umbenanntesOffenesMakroLaesstSichUnterNeuemPfadSpeichern(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        LoadedMacro offen = store.createNew(Path.of("Buchhaltung", "alt.macro.json"), macro("Original"));
        offen.macro().description = "ungespeichert geändert";

        Path neuerPfad = store.rename(offen.relativePath(), "neu");
        LoadedMacro gespeichert = store.save(offen.relocatedTo(neuerPfad));

        assertEquals(neuerPfad, gespeichert.relativePath());
        assertEquals("ungespeichert geändert", store.load(neuerPfad).macro().description);
    }

    @Test
    void verschobenesOffenesMakroLaesstSichUnterNeuemPfadSpeichern(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        LoadedMacro offen = store.createNew(Path.of("Buchhaltung", "rechnung.macro.json"), macro("Original"));
        offen.macro().description = "ungespeichert geändert";

        Path neuerPfad = store.move(offen.relativePath(), Path.of("Archiv"));
        store.save(offen.relocatedTo(neuerPfad));

        assertEquals("ungespeichert geändert", store.load(neuerPfad).macro().description);
    }

    @Test
    void relocatedToBehaeltMakroUndZeitstempel() {
        Macro macro = macro("x");
        FileTime zeit = FileTime.from(Instant.parse("2026-12-18T10:00:00Z"));
        LoadedMacro alt = new LoadedMacro(Path.of("a.macro.json"), macro, zeit);

        LoadedMacro neu = alt.relocatedTo(Path.of("Archiv", "a.macro.json"));

        assertEquals(Path.of("Archiv", "a.macro.json"), neu.relativePath());
        assertTrue(neu.macro() == macro, "dasselbe Makro-Objekt, damit Editor-Änderungen erhalten bleiben");
        assertEquals(zeit, neu.lastModified());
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

    // --- Makro-Verweise für RUN_MACRO (`docs/plan.md` §27) ---------------------------------

    @Test
    void loestGueltigenVerweisZumRelativenPfadAuf(@TempDir Path tmp) {
        Store store = new Store(tmp);

        assertEquals(Path.of("Büro", "Login.macro.json"), store.resolveReference("Büro/Login.macro.json"));
    }

    @Test
    void akzeptiertVonHandGeschriebenenBackslashAlsTrenner(@TempDir Path tmp) {
        Store store = new Store(tmp);

        assertEquals(Path.of("Büro", "Login.macro.json"), store.resolveReference("Büro\\Login.macro.json"));
    }

    @Test
    void verweisUndAufloesungSindZueinanderUmkehrbar(@TempDir Path tmp) {
        Store store = new Store(tmp);
        Path relative = Path.of("a", "b", "c.macro.json");

        assertEquals(relative, store.resolveReference(MacroReference.of(relative)));
    }

    @Test
    void verweigertVerweiseAusDemMakroverzeichnisHeraus(@TempDir Path tmp) {
        Store store = new Store(tmp);

        for (String bad : List.of("../x.macro.json", "a/../../x.macro.json", "/etc/x.macro.json",
                "C:/x.macro.json", "\\\\server\\x.macro.json")) {
            assertThrows(IllegalArgumentException.class, () -> store.resolveReference(bad), bad);
        }
    }

    @Test
    void verweigertLeereVerweiseUndFalscheEndung(@TempDir Path tmp) {
        Store store = new Store(tmp);

        for (String bad : java.util.Arrays.asList(null, "", "  ", "Login", "Login.json", "Büro/")) {
            assertThrows(IllegalArgumentException.class, () -> store.resolveReference(bad), String.valueOf(bad));
        }
    }

    @Test
    void laedtMakroUeberSeinenVerweis(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp);
        store.ensureInitialized();
        store.createNew(Path.of("Büro", "Login.macro.json"), macro("Login"));

        assertEquals("Login", store.loadReference("Büro/Login.macro.json").description);
    }

    // --- Löschen (S14, `docs/plan.md` §29) ------------------------------------------------

    /** Protokolliert, was in den Papierkorb soll, und verschiebt es in einen Nachbarordner. */
    private static final class RecordingTrash implements Trash {
        final List<Path> trashed = new ArrayList<>();
        final Path bin;
        Path failOn;

        RecordingTrash(Path bin) {
            this.bin = bin;
        }

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public void moveToTrash(Path absolute) throws IOException {
            if (absolute.equals(failOn)) {
                throw new IOException("Papierkorb verweigert: " + absolute);
            }
            trashed.add(absolute);
            Files.createDirectories(bin);
            Files.move(absolute, bin.resolve(trashed.size() + "-" + absolute.getFileName()));
        }
    }

    @Test
    void makroOhneThumbsOrdnerWandertAlsEinEintragInDenPapierkorb(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Büro", "Login.macro.json");
        store.createNew(relativePath, macro("Login"));
        RecordingTrash trash = new RecordingTrash(tmp.resolve("bin"));

        store.moveToTrash(relativePath, trash);

        assertEquals(List.of(store.macrosRoot().resolve(relativePath)), trash.trashed);
        assertFalse(Files.exists(store.macrosRoot().resolve(relativePath)));
        assertTrue(Files.isDirectory(store.macrosRoot().resolve("Büro")), "Kategorie bleibt stehen");
    }

    @Test
    void makroMitThumbsOrdnerWandertErstAlsDateiDannAlsOrdnerInDenPapierkorb(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Büro", "Login.macro.json");
        store.createNew(relativePath, macroWithThumbnail("Login"));
        RecordingTrash trash = new RecordingTrash(tmp.resolve("bin"));

        store.moveToTrash(relativePath, trash);

        assertEquals(List.of(store.macrosRoot().resolve(relativePath), store.thumbsDir(relativePath)), trash.trashed);
        assertFalse(Files.exists(store.thumbsDir(relativePath)));
    }

    @Test
    void scheitertDieMakrodateiBleibtDerThumbsOrdnerUnberuehrt(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Login.macro.json");
        store.createNew(relativePath, macroWithThumbnail("Login"));
        RecordingTrash trash = new RecordingTrash(tmp.resolve("bin"));
        trash.failOn = store.macrosRoot().resolve(relativePath);

        assertThrows(IOException.class, () -> store.moveToTrash(relativePath, trash));

        assertTrue(trash.trashed.isEmpty());
        assertTrue(Files.exists(store.macrosRoot().resolve(relativePath)));
        assertTrue(Files.isDirectory(store.thumbsDir(relativePath)));
    }

    @Test
    void scheitertNurDerThumbsOrdnerIstDasMakroTrotzdemWegUndDerFehlerNenntDenOrdner(@TempDir Path tmp)
            throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Login.macro.json");
        store.createNew(relativePath, macroWithThumbnail("Login"));
        RecordingTrash trash = new RecordingTrash(tmp.resolve("bin"));
        trash.failOn = store.thumbsDir(relativePath);

        Store.ThumbsLeftBehindException e = assertThrows(Store.ThumbsLeftBehindException.class,
                () -> store.moveToTrash(relativePath, trash));

        assertEquals(store.thumbsDir(relativePath), e.thumbsDir());
        assertFalse(Files.exists(store.macrosRoot().resolve(relativePath)));
    }

    @Test
    void kategorieWandertAlsGanzerOrdnerInDenPapierkorb(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        store.createNew(Path.of("Büro", "Login.macro.json"), macroWithThumbnail("Login"));
        store.createNew(Path.of("Büro", "Monatlich", "Abschluss.macro.json"), macro("Abschluss"));
        RecordingTrash trash = new RecordingTrash(tmp.resolve("bin"));

        store.moveToTrash(Path.of("Büro"), trash);

        assertEquals(List.of(store.macrosRoot().resolve("Büro")), trash.trashed);
        assertFalse(Files.exists(store.macrosRoot().resolve("Büro")));
    }

    @Test
    void loeschtMakroSamtThumbsOrdnerEndgueltig(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Büro", "Login.macro.json");
        store.createNew(relativePath, macroWithThumbnail("Login"));
        store.createNew(Path.of("Büro", "Andere.macro.json"), macro("Andere"));

        store.deletePermanently(relativePath);

        assertFalse(Files.exists(store.macrosRoot().resolve(relativePath)));
        assertFalse(Files.exists(store.thumbsDir(relativePath)));
        assertTrue(Files.exists(store.macrosRoot().resolve("Büro").resolve("Andere.macro.json")));
    }

    @Test
    void loeschtKategorieMitUnterkategorienUndFremddateienEndgueltig(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        store.createNew(Path.of("Büro", "Login.macro.json"), macroWithThumbnail("Login"));
        store.createNew(Path.of("Büro", "Monatlich", "Abschluss.macro.json"), macro("Abschluss"));
        Files.writeString(store.macrosRoot().resolve("Büro").resolve("notizen.txt"), "von Hand");
        store.createNew(Path.of("Privat.macro.json"), macro("bleibt"));

        store.deletePermanently(Path.of("Büro"));

        assertFalse(Files.exists(store.macrosRoot().resolve("Büro")));
        assertTrue(Files.exists(store.macrosRoot().resolve("Privat.macro.json")));
    }

    @Test
    void verweigertLoeschenDesMakroverzeichnissesUndAusbrueche(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Files.writeString(tmp.resolve("fremd.macro.json"), "{}");
        RecordingTrash trash = new RecordingTrash(tmp.resolve("bin"));

        for (Path bad : List.of(Path.of(""), Path.of("."), Path.of("..", "fremd.macro.json"),
                Path.of("Büro", "..", ".."), tmp.resolve("fremd.macro.json"))) {
            assertThrows(IllegalArgumentException.class, () -> store.deletePermanently(bad), bad.toString());
            assertThrows(IllegalArgumentException.class, () -> store.moveToTrash(bad, trash), bad.toString());
        }
        assertTrue(Files.exists(tmp.resolve("fremd.macro.json")));
        assertTrue(Files.isDirectory(store.macrosRoot()));
        assertTrue(trash.trashed.isEmpty());
    }

    @Test
    void loeschenEinesNichtVorhandenenEintragsMeldetFehler(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        RecordingTrash trash = new RecordingTrash(tmp.resolve("bin"));

        assertThrows(NoSuchFileException.class,
                () -> store.moveToTrash(Path.of("weg.macro.json"), trash));
        assertThrows(NoSuchFileException.class,
                () -> store.deletePermanently(Path.of("weg.macro.json")));
    }

    @Test
    void loeschtMakroOhneThumbsOrdnerEndgueltig(@TempDir Path tmp) throws IOException {
        Store store = new Store(tmp.resolve(".repeato"));
        store.ensureInitialized();
        Path relativePath = Path.of("Login.macro.json");
        store.createNew(relativePath, macro("Login"));

        store.deletePermanently(relativePath);

        assertFalse(Files.exists(store.macrosRoot().resolve(relativePath)));
    }
}
