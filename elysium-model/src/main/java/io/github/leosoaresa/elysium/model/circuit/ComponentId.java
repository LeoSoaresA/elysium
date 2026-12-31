package io.github.leosoaresa.elysium.model.circuit;

public record ComponentId(String value) {

    public ComponentId {
        Ids.requireValid(value);
    }
}
