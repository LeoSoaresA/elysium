package io.github.leosoaresa.elysium.io;

import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Where a project lives: its folder and the file of each circuit, relative to it. Saving
 * returns the location to use the next time.
 */
public record ProjectLocation(Path folder, Map<CircuitId, String> files) {

    public ProjectLocation {
        folder = Objects.requireNonNull(folder).toAbsolutePath().normalize();
        files = Collections.unmodifiableMap(new LinkedHashMap<>(files));
        var seen = new HashSet<String>();
        for (var entry : files.entrySet()) {
            Objects.requireNonNull(entry.getKey());
            String file = entry.getValue();
            ProjectPaths.requireValid(file);
            if (!seen.add(file.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Two circuits in one file: " + file);
            }
        }
    }
}
