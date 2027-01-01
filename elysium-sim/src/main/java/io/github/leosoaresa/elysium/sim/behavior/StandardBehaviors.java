package io.github.leosoaresa.elysium.sim.behavior;

import io.github.leosoaresa.elysium.model.value.Signal;
import io.github.leosoaresa.elysium.sim.engine.CombinationalBehavior;
import io.github.leosoaresa.elysium.sim.engine.ComponentBehavior;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The behaviors of the built-in components, by type id. Pins are handled by the simulator. */
public final class StandardBehaviors {

    private StandardBehaviors() {
    }

    public static Map<String, ComponentBehavior<?>> all() {
        var behaviors = new LinkedHashMap<String, ComponentBehavior<?>>();
        register(behaviors, "and", Operation.AND, false);
        register(behaviors, "nand", Operation.AND, true);
        register(behaviors, "or", Operation.OR, false);
        register(behaviors, "nor", Operation.OR, true);
        register(behaviors, "xor", Operation.XOR, false);
        register(behaviors, "xnor", Operation.XOR, true);
        CombinationalBehavior not = (parameters, inputs) -> List.of(Operation.not(inputs.getFirst()));
        behaviors.put("gate.not", not);
        return Collections.unmodifiableMap(behaviors);
    }

    private static void register(Map<String, ComponentBehavior<?>> behaviors, String name,
            Operation operation, boolean inverted) {
        CombinationalBehavior gate = (parameters, inputs) -> {
            Signal result = operation.identity(inputs.getFirst().width());
            for (Signal input : inputs) {
                result = operation.combine(result, input);
            }
            return List.of(inverted ? Operation.not(result) : result);
        };
        CombinationalBehavior reduction = (parameters, inputs) -> {
            Signal result = operation.reduce(inputs.getFirst());
            return List.of(inverted ? Operation.not(result) : result);
        };
        behaviors.put("gate." + name, gate);
        behaviors.put("reduce." + name, reduction);
    }
}
