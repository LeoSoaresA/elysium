package io.github.leosoaresa.elysium.model.layout;

/** Clockwise rotation of a component symbol. */
public enum Rotation {
    R0(0), R90(90), R180(180), R270(270);

    private final int degrees;

    Rotation(int degrees) {
        this.degrees = degrees;
    }

    public int degrees() {
        return degrees;
    }

    public static Rotation fromDegrees(int degrees) {
        for (Rotation rotation : values()) {
            if (rotation.degrees == degrees) {
                return rotation;
            }
        }
        throw new IllegalArgumentException("Rotation must be 0, 90, 180 or 270: " + degrees);
    }
}
