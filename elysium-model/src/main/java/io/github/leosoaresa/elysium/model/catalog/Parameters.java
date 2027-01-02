package io.github.leosoaresa.elysium.model.catalog;

import io.github.leosoaresa.elysium.model.circuit.ParamValue;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** The validated parameters of one instance, defaults included. */
public record Parameters(Map<String, ParamValue> values) {

    public Parameters {
        values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
        values.forEach((name, value) -> {
            Objects.requireNonNull(name);
            Objects.requireNonNull(value);
        });
    }

    public int intValue(String name) {
        return Math.toIntExact(((ParamValue.IntValue) require(name)).value());
    }

    public boolean boolValue(String name) {
        return ((ParamValue.BoolValue) require(name)).value();
    }

    public String choice(String name) {
        return ((ParamValue.ChoiceValue) require(name)).value();
    }

    private ParamValue require(String name) {
        ParamValue value = values.get(name);
        if (value == null) {
            throw new IllegalArgumentException("No parameter " + name);
        }
        return value;
    }
}
