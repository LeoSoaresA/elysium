package io.github.leosoaresa.elysium.model.layout;

import java.util.Objects;

/**
 * Where a component symbol is drawn. {@code x} and {@code y} are grid units, with y growing
 * downwards, and give the top-left corner of the symbol after it has been mirrored and rotated.
 * Mirroring (left to right) is applied before the rotation.
 */
public record ComponentPlacement(int x, int y, Rotation rotation, boolean mirrored) {

    public ComponentPlacement {
        Objects.requireNonNull(rotation);
    }

    /** Not rotated and not mirrored. */
    public static ComponentPlacement at(int x, int y) {
        return new ComponentPlacement(x, y, Rotation.R0, false);
    }
}
