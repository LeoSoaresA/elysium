package io.github.leosoaresa.elysium.model.circuit;

import java.util.Objects;

/** A port of a component instance. Whether the port exists is checked against the catalog. */
public record PinRef(ComponentId component, String port) {

    public PinRef {
        Objects.requireNonNull(component);
        Ids.requireValid(port);
    }
}
