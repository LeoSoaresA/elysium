package io.github.leosoaresa.elysium.model.circuit;

public final class Ids {

    private Ids() {
    }

    /** Ids cannot contain '/', which separates the steps of an instance path. */
    public static void requireValid(String value) {
        if (value == null || value.isBlank() || value.contains("/")) {
            throw new IllegalArgumentException("Invalid id: " + value);
        }
    }
}
