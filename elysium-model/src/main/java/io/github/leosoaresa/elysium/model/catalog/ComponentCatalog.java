package io.github.leosoaresa.elysium.model.catalog;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The built-in component types, looked up by type id. */
public final class ComponentCatalog {

    public static final String INPUT_PIN = "pin.input";
    public static final String OUTPUT_PIN = "pin.output";

    private static final ParameterSpec WIDTH = new ParameterSpec.IntSpec(1, 1, 64);
    private static final ParameterSpec BUS_WIDTH = new ParameterSpec.IntSpec(8, 2, 64);
    private static final ParameterSpec INPUTS = new ParameterSpec.IntSpec(2, 2, 64);
    private static final ParameterSpec DELAY = new ParameterSpec.IntSpec(1, 0, 1_000_000);

    private final Map<String, ComponentType> types = new LinkedHashMap<>();

    public ComponentCatalog(Collection<ComponentType> types) {
        for (ComponentType type : types) {
            if (this.types.put(type.id(), type) != null) {
                throw new IllegalArgumentException("Duplicate component type: " + type.id());
            }
        }
    }

    public static ComponentCatalog standard() {
        var types = new ArrayList<ComponentType>();
        var operations = List.of("and", "or", "nand", "nor", "xor", "xnor");
        operations.forEach(operation -> types.add(gate("gate." + operation)));
        types.add(new ComponentType("gate.not", ordered("width", WIDTH, "delay", DELAY),
                p -> List.of(PortSpec.in("in", p.intValue("width")),
                        PortSpec.out("out", p.intValue("width")))));
        operations.forEach(operation -> types.add(reduction("reduce." + operation)));
        // Seen from inside its circuit, an input pin drives a net and an output pin reads one.
        types.add(new ComponentType(INPUT_PIN, Map.of("width", WIDTH),
                p -> List.of(PortSpec.out("out", p.intValue("width")))));
        types.add(new ComponentType(OUTPUT_PIN, Map.of("width", WIDTH),
                p -> List.of(PortSpec.in("in", p.intValue("width")))));
        return new ComponentCatalog(types);
    }

    /** N inputs, combined bit by bit. */
    private static ComponentType gate(String id) {
        var parameters = ordered("inputs", INPUTS, "width", WIDTH);
        parameters.put("delay", DELAY);
        return new ComponentType(id, parameters, p -> {
            var ports = new ArrayList<PortSpec>();
            for (int i = 0; i < p.intValue("inputs"); i++) {
                ports.add(PortSpec.in("in" + i, p.intValue("width")));
            }
            ports.add(PortSpec.out("out", p.intValue("width")));
            return ports;
        });
    }

    /** One bus in, all its bits combined into one bit. */
    private static ComponentType reduction(String id) {
        return new ComponentType(id, ordered("width", BUS_WIDTH, "delay", DELAY),
                p -> List.of(PortSpec.in("in", p.intValue("width")), PortSpec.out("out", 1)));
    }

    private static Map<String, ParameterSpec> ordered(String first, ParameterSpec firstSpec,
            String second, ParameterSpec secondSpec) {
        var parameters = new LinkedHashMap<String, ParameterSpec>();
        parameters.put(first, firstSpec);
        parameters.put(second, secondSpec);
        return parameters;
    }

    /** Every type id, in registration order. */
    public Set<String> typeIds() {
        return Collections.unmodifiableSet(types.keySet());
    }

    public ComponentType require(String typeId) {
        ComponentType type = types.get(typeId);
        if (type == null) {
            throw new IllegalArgumentException("Unknown component type: " + typeId);
        }
        return type;
    }
}
