package io.github.leosoaresa.elysium.model.circuit;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Pins that are electrically connected. An empty name means the net is unnamed. */
public record Net(NetId id, String name, Set<PinRef> pins) {

    public Net {
        Objects.requireNonNull(id);
        Objects.requireNonNull(name);
        pins = Collections.unmodifiableSet(new LinkedHashSet<>(pins));
        if (pins.isEmpty()) {
            throw new IllegalArgumentException("Net without pins: " + id.value());
        }
    }
}
