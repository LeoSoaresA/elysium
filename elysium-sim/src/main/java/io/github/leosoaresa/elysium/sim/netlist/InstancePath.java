package io.github.leosoaresa.elysium.sim.netlist;

import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Where an instance sits in the hierarchy, such as {@code cpu/alu/adder0}. */
public record InstancePath(List<ComponentId> steps) {

    /** The top circuit itself. */
    public static final InstancePath ROOT = new InstancePath(List.of());

    public InstancePath {
        steps = List.copyOf(steps);
    }

    public static InstancePath of(String... ids) {
        return new InstancePath(Arrays.stream(ids).map(ComponentId::new).toList());
    }

    public InstancePath child(ComponentId id) {
        var extended = new ArrayList<>(steps);
        extended.add(id);
        return new InstancePath(extended);
    }

    public boolean isRoot() {
        return steps.isEmpty();
    }

    @Override
    public String toString() {
        return steps.stream().map(ComponentId::value).collect(Collectors.joining("/"));
    }
}
