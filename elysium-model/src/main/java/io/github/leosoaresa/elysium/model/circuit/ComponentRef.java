package io.github.leosoaresa.elysium.model.circuit;

import java.util.Objects;

/** What a component instance is: a built-in primitive or another circuit. */
public sealed interface ComponentRef {

    record Builtin(String typeId) implements ComponentRef {
        public Builtin {
            Ids.requireValid(typeId);
        }
    }

    record Subcircuit(CircuitId circuitId) implements ComponentRef {
        public Subcircuit {
            Objects.requireNonNull(circuitId);
        }
    }
}
