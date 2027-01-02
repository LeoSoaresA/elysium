package io.github.leosoaresa.elysium.io;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AtomicFilesTest {

    @TempDir
    Path folder;

    @Test
    void replacesAnExistingFile() throws IOException {
        Path target = folder.resolve("a.json");
        AtomicFiles.write(target, new byte[] {1});

        AtomicFiles.write(target, new byte[] {2});

        assertThat(Files.readAllBytes(target)).containsExactly(2);
    }

    @Test
    void leavesNoTemporaryFileWhenTheMoveFails() throws IOException {
        Path target = Files.createDirectory(folder.resolve("a.json"));
        Files.createFile(target.resolve("inside"));

        assertThatThrownBy(() -> AtomicFiles.write(target, new byte[] {1})).isInstanceOf(IOException.class);

        try (Stream<Path> entries = Files.list(folder)) {
            assertThat(entries).containsExactly(target);
        }
    }
}
