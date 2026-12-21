package org.repeato.store;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.UserPrincipal;
import java.util.List;
import java.util.Set;

/**
 * Schränkt ein Verzeichnis auf den Besitzer ein (`docs/plan.md` §12,
 * "Dateirechte"). Grund: Makros können im Klartext Passwörter enthalten (§17); das größte
 * reale Risiko sind andere Nutzer auf demselben Rechner, nicht der Recorder selbst.
 *
 * <p>Unter Windows nur manuell verifizierbar — hier ohne Windows-Maschine nicht testbar
 * (`CLAUDE.md`, Entwicklungsumgebung).
 */
final class DirectoryPermissions {

    private static final Logger log = LoggerFactory.getLogger(DirectoryPermissions.class);

    private static final Set<PosixFilePermission> OWNER_ONLY = PosixFilePermissions.fromString("rwx------");

    private DirectoryPermissions() {
    }

    /**
     * Haben Gruppe oder andere irgendein Recht an {@code dir}? Ohne POSIX-Rechte (Windows) immer
     * {@code false}: Dort schützt üblicherweise schon das Benutzerprofil (`docs/plan.md` §37).
     */
    static boolean isOpenToOthers(Path dir) throws IOException {
        return Files.getFileStore(dir).supportsFileAttributeView("posix")
                && !OWNER_ONLY.containsAll(Files.getPosixFilePermissions(dir));
    }

    static void restrictToOwner(Path dir) throws IOException {
        if (Files.getFileStore(dir).supportsFileAttributeView("posix")) {
            Files.setPosixFilePermissions(dir, OWNER_ONLY);
            return;
        }
        AclFileAttributeView aclView = Files.getFileAttributeView(dir, AclFileAttributeView.class);
        if (aclView == null) {
            log.warn("Weder POSIX-Rechte noch ACL verfügbar, kann {} nicht auf den Besitzer einschränken", dir);
            return;
        }
        UserPrincipal owner = aclView.getOwner();
        AclEntry ownerOnly = AclEntry.newBuilder()
                .setType(AclEntryType.ALLOW)
                .setPrincipal(owner)
                .setPermissions(AclEntryPermission.values())
                .build();
        aclView.setAcl(List.of(ownerOnly));
    }
}
