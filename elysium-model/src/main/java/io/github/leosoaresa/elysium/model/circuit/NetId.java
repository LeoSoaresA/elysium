package io.github.leosoaresa.elysium.model.circuit;

public record NetId(String value) {

    public NetId {
        Ids.requireValid(value);
    }
}
