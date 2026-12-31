package io.github.leosoaresa.elysium.model.circuit;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** One use of a component in a circuit. Parameters are kept sorted by name. */
public record ComponentInstance(ComponentId id, String label, ComponentRef ref, Map<String, ParamValue> params) {

    public ComponentInstance {
        Objects.requireNonNull(id);
        Objects.requireNonNull(label);
        Objects.requireNonNull(ref);
        params = Collections.unmodifiableMap(new TreeMap<>(params));
        params.values().forEach(Objects::requireNonNull);
    }
}
