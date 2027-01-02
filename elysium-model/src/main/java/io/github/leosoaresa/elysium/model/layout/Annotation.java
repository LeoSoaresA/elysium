package io.github.leosoaresa.elysium.model.layout;

/** A note written on the schematic, at a position in grid units. */
public record Annotation(String text, int x, int y) {

    public Annotation {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Annotation without text");
        }
    }
}
