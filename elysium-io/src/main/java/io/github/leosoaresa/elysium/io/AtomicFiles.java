package io.github.leosoaresa.elysium.io;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

final class AtomicFiles {

    private AtomicFiles() {
    }

    /**
     * Writes to a temporary file next to the target and moves it into place. Not
     * {@code Files.createTempFile}, which would leave the file readable by its owner only.
     *
     * <p>With {@code ATOMIC_MOVE}, {@code Files.move} ignores other options, and whether it replaces
     * an existing target depends on the file system provider. We rely on providers that replace it,
     * as on POSIX systems and NTFS. One that supports atomic moves but does not replace makes the
     * save fail: atomicity is never given up silently. Only a provider without atomic moves gets the
     * plain replacing move.
     */
    static void write(Path target, byte[] content) throws IOException {
        Files.createDirectories(target.getParent());
        Path temporary = target.resolveSibling("." + UUID.randomUUID() + ".tmp");
        try {
            Files.write(temporary, content, StandardOpenOption.CREATE_NEW);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
