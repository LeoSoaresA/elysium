package io.github.leosoaresa.elysium.model.catalog;

import io.github.leosoaresa.elysium.model.circuit.Ids;
import io.github.leosoaresa.elysium.model.value.Signal;
import java.util.Objects;

/** A port offered by a component, as seen from outside it. */
public record PortSpec(String id, PortDirection direction, int width) {

    public PortSpec {
        Ids.requireValid(id);
        Objects.requireNonNull(direction);
        if (width < 1 || width > Signal.MAX_WIDTH) {
            throw new IllegalArgumentException("Invalid width of port " + id + ": " + width);
        }
    }

    static PortSpec in(String id, int width) {
        return new PortSpec(id, PortDirection.IN, width);
    }

    static PortSpec out(String id, int width) {
        return new PortSpec(id, PortDirection.OUT, width);
    }
}
