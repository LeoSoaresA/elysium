package io.github.leosoaresa.elysium.model.circuit;

public record CircuitId(String value) {

    public CircuitId {
        Ids.requireValid(value);
    }
}
