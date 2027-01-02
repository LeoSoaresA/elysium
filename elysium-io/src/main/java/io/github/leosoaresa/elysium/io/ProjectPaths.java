package io.github.leosoaresa.elysium.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** The rules for file names inside a project folder (ADR 0006). */
final class ProjectPaths {

    static final String MANIFEST = "elysium.json";

    private static final int MAX_SLUG = 64;
    private static final Pattern RESERVED = Pattern.compile("con|prn|aux|nul|com[0-9]|lpt[0-9]");

    private ProjectPaths() {
    }

    static void requireValid(String file) {
        boolean valid = file != null
                && file.endsWith(".json")
                && !file.equalsIgnoreCase(MANIFEST)
                && !file.contains("\\")
                && !file.contains(":");
        if (valid) {
            for (String segment : file.split("/", -1)) {
                // A trailing dot or space also rules out "." and "..", and Windows would drop it.
                valid &= !segment.isEmpty() && !segment.endsWith(".") && !segment.endsWith(" ");
            }
        }
        if (!valid) {
            throw new IllegalArgumentException("Invalid circuit file: " + file);
        }
    }

    /** Resolves a valid relative path, refusing one that leaves the folder through a link. */
    static Path resolveInside(Path folder, String file) throws IOException {
        Path target = folder.resolve(file);
        Path existing = target;
        while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
            existing = existing.getParent();
        }
        if (!existing.toRealPath().startsWith(folder.toRealPath())) {
            throw new IOException("Path leaves the project folder: " + file);
        }
        return target;
    }

    /** A path for a new circuit that clashes with none of the taken ones, ignoring case. */
    static String newFile(String circuitId, Set<String> takenInLowerCase) {
        String slug = slug(circuitId);
        String file = "circuits/" + slug + ".json";
        for (int n = 2; takenInLowerCase.contains(file); n++) {
            file = "circuits/" + slug + "-" + n + ".json";
        }
        return file;
    }

    static String slug(String circuitId) {
        String slug = Normalizer.normalize(circuitId, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_-]", "-");
        if (slug.length() > MAX_SLUG) {
            slug = slug.substring(0, MAX_SLUG);
        }
        return slug.isEmpty() || RESERVED.matcher(slug).matches() ? "circuit-" + slug : slug;
    }
}
