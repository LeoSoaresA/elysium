package io.github.leosoaresa.elysium.model.circuit;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The circuits of a project and which one is the top level. Recursion between circuits is rejected.
 * A reference to a missing circuit is allowed here and reported later as a diagnostic.
 */
public record Project(Map<CircuitId, Circuit> circuits, CircuitId top) {

    public Project {
        Objects.requireNonNull(top);
        circuits = Collections.unmodifiableMap(new LinkedHashMap<>(circuits));
        for (var entry : circuits.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Circuit under the wrong id: " + entry.getKey());
            }
        }
        if (!circuits.containsKey(top)) {
            throw new IllegalArgumentException("Unknown top circuit: " + top);
        }
        Set<CircuitId> verified = new HashSet<>();
        for (CircuitId circuit : circuits.keySet()) {
            rejectRecursion(circuits, circuit, new HashSet<>(), verified);
        }
    }

    public static Project of(Circuit top) {
        return new Project(Map.of(top.id(), top), top.id());
    }

    public Project withCircuit(Circuit circuit) {
        if (circuits.containsKey(circuit.id())) {
            throw new IllegalArgumentException("Duplicate circuit: " + circuit.id());
        }
        return put(circuit);
    }

    public Project withReplacedCircuit(Circuit circuit) {
        if (!circuits.containsKey(circuit.id())) {
            throw new IllegalArgumentException("Unknown circuit: " + circuit.id());
        }
        return put(circuit);
    }

    private Project put(Circuit circuit) {
        var updated = new LinkedHashMap<>(circuits);
        updated.put(circuit.id(), circuit);
        return new Project(updated, top);
    }

    /** Depth-first search: {@code path} holds the circuits currently being expanded. */
    private static void rejectRecursion(Map<CircuitId, Circuit> circuits, CircuitId id,
            Set<CircuitId> path, Set<CircuitId> verified) {
        Circuit circuit = circuits.get(id);
        if (circuit == null || verified.contains(id)) {
            return;
        }
        if (!path.add(id)) {
            throw new IllegalArgumentException("Recursive subcircuit: " + id.value());
        }
        for (ComponentInstance component : circuit.components().values()) {
            if (component.ref() instanceof ComponentRef.Subcircuit(CircuitId child)) {
                rejectRecursion(circuits, child, path, verified);
            }
        }
        path.remove(id);
        verified.add(id);
    }
}
