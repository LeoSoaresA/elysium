package io.github.leosoaresa.elysium.model.catalog;

import io.github.leosoaresa.elysium.model.circuit.Ids;
import io.github.leosoaresa.elysium.model.circuit.ParamValue;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * A built-in component: its parameters, in the order an inspector shows them, and how they shape
 * its ports.
 */
public record ComponentType(String id, Map<String, ParameterSpec> parameters,
        Function<Parameters, List<PortSpec>> portFactory) {

    public ComponentType {
        Ids.requireValid(id);
        Objects.requireNonNull(portFactory);
        parameters = Collections.unmodifiableMap(new LinkedHashMap<>(parameters));
        parameters.forEach((name, spec) -> {
            if (name == null || name.isBlank() || spec == null) {
                throw new IllegalArgumentException("Invalid parameter of " + id + ": " + name);
            }
        });
    }

    /** The given values completed with defaults. Rejects unknown names and unaccepted values. */
    public Parameters effectiveParameters(Map<String, ParamValue> given) {
        var effective = new LinkedHashMap<String, ParamValue>();
        parameters.forEach((name, spec) -> effective.put(name, spec.defaultValue()));
        given.forEach((name, value) -> {
            ParameterSpec spec = parameters.get(name);
            if (spec == null) {
                throw new IllegalArgumentException(id + " has no parameter " + name);
            }
            if (!spec.accepts(value)) {
                throw new IllegalArgumentException(id + ": invalid " + name + ": " + value);
            }
            effective.put(name, value);
        });
        return new Parameters(effective);
    }

    public List<PortSpec> ports(Map<String, ParamValue> given) {
        List<PortSpec> ports = List.copyOf(portFactory.apply(effectiveParameters(given)));
        var ids = new HashSet<String>();
        for (PortSpec port : ports) {
            if (!ids.add(port.id())) {
                throw new IllegalStateException(id + " declares a port twice: " + port.id());
            }
        }
        return ports;
    }
}
