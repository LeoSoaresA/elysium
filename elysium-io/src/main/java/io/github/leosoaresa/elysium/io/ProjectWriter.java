package io.github.leosoaresa.elysium.io;

import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.layout.ProjectDocument;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Saves a project document as a folder of JSON files. It never deletes a file. */
public final class ProjectWriter {

    /** Saves into a folder that does not hold a project yet. */
    public ProjectLocation saveNew(ProjectDocument document, Path folder) throws IOException {
        Path manifest = folder.resolve(ProjectPaths.MANIFEST);
        if (Files.exists(manifest, LinkOption.NOFOLLOW_LINKS)) {
            throw new FileAlreadyExistsException(manifest.toString(), null, "The folder holds another project");
        }
        return save(document, new ProjectLocation(folder, Map.of()));
    }

    /**
     * Saves a project back where it came from. Circuits keep their files and new ones get a file
     * that does not exist yet.
     */
    public ProjectLocation save(ProjectDocument document, ProjectLocation location) throws IOException {
        Path folder = location.folder();
        Files.createDirectories(folder);
        var files = assignFiles(document, location);

        var manifestEntries = new LinkedHashMap<CircuitId, String>();
        for (Circuit circuit : document.project().circuits().values()) {
            String file = files.get(circuit.id());
            var content = DtoMapping.toFile(circuit, document.layoutOf(circuit.id()));
            AtomicFiles.write(ProjectPaths.resolveInside(folder, file), JsonFormat.toBytes(content));
            manifestEntries.put(circuit.id(), file);
        }
        // Last, so that it never lists a file that was not written.
        var manifest = new Dto.Manifest(Dto.FORMAT_VERSION, document.project().top().value(),
                manifestEntries.values().stream().toList());
        AtomicFiles.write(ProjectPaths.resolveInside(folder, ProjectPaths.MANIFEST), JsonFormat.toBytes(manifest));
        return new ProjectLocation(folder, files);
    }

    /** Keeps the known files, also of removed circuits, so that undoing a removal reuses them. */
    private static Map<CircuitId, String> assignFiles(ProjectDocument document, ProjectLocation location)
            throws IOException {
        var files = new LinkedHashMap<>(location.files());
        Set<String> taken = existingCircuitFiles(location.folder());
        files.values().forEach(file -> taken.add(file.toLowerCase(Locale.ROOT)));
        for (CircuitId id : document.project().circuits().keySet()) {
            if (!files.containsKey(id)) {
                String file = ProjectPaths.newFile(id.value(), taken);
                taken.add(file);
                files.put(id, file);
            }
        }
        return files;
    }

    private static Set<String> existingCircuitFiles(Path folder) throws IOException {
        var existing = new HashSet<String>();
        Path circuits = folder.resolve("circuits");
        if (Files.isDirectory(circuits)) {
            try (Stream<Path> entries = Files.list(circuits)) {
                entries.forEach(entry -> existing.add(
                        ("circuits/" + entry.getFileName()).toLowerCase(Locale.ROOT)));
            }
        }
        return existing;
    }
}
