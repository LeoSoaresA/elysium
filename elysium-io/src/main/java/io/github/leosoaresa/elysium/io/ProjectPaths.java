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
    private static final Pattern RESERVED = Pattern.compile("con|prn|aux|nul|com[0-9\u00B9\u00B2\u00B3]|lpt[0-9\u00B9\u00B2\u00B3]");
    private static final String FORBIDDEN = "\\:*?\"<>|";

    private ProjectPaths() {
    }

    /** Accepts only paths that every supported system can create, so that a project stays portable. */
    static void requireValid(String file) {
        if (file == null || !isValid(file)) {
            throw new IllegalArgumentException("Invalid circuit file: " + file);
        }
    }

    private static boolean isValid(String file) {
        if (!file.endsWith(".json") || file.equalsIgnoreCase(MANIFEST)
                || file.chars().anyMatch(c -> Character.isISOControl(c) || FORBIDDEN.indexOf(c) >= 0)) {
            return false;
        }
        for (String segment : file.split("/", -1)) {
            // A trailing dot or space also rules out "." and "..", and Windows would drop it.
            if (segment.isEmpty() || segment.endsWith(".") || segment.endsWith(" ") || isDeviceName(segment)) {
                return false;
            }
        }
        String name = file.substring(file.lastIndexOf('/') + 1);
        return !name.substring(0, name.length() - ".json".length()).isBlank();
    }

    /** Windows reserves these names with any extension. */
    private static boolean isDeviceName(String segment) {
        int dot = segment.indexOf('.');
        String base = dot < 0 ? segment : segment.substring(0, dot);
        return RESERVED.matcher(base.stripTrailing().toLowerCase(Locale.ROOT)).matches();
    }

    /**
     * Resolves a valid relative path, refusing one that leaves the folder through a link or that a
     * file or folder of the wrong kind blocks.
     */
    static Path resolveInside(Path folder, String file) throws IOException {
        Path target = folder.resolve(file);
        Path existing = target;
        while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
            existing = existing.getParent();
        }
        if (!existing.toRealPath().startsWith(folder.toRealPath())) {
            throw new IOException("Path leaves the project folder: " + file);
        }
        // The target must not be a folder, and whatever exists above it must be one.
        if (existing.equals(target) == Files.isDirectory(existing)) {
            throw new IOException("Path is blocked: " + file);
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
