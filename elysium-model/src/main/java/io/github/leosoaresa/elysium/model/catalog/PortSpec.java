package io.github.leosoaresa.elysium.model.catalog;

import java.util.Objects;

/** A port offered by a component, as seen from outside it. */
public record PortSpec(String id, PortDirection direction, int width) {

    public PortSpec {
        Objects.requireNonNull(id);
        Objects.requireNonNull(direction);
    }

    static PortSpec in(String id, int width) {
        return new PortSpec(id, PortDirection.IN, width);
    }

    static PortSpec out(String id, int width) {
        return new PortSpec(id, PortDirection.OUT, width);
    }
}
