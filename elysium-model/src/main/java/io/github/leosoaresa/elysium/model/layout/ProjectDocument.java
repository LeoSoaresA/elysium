package io.github.leosoaresa.elysium.model.layout;

import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import io.github.leosoaresa.elysium.model.circuit.Project;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * What is saved and edited: the logical project and how its circuits are drawn (ADR 0006).
 * Every layout refers to an existing circuit and existing components. Empty layouts are not
 * kept, so documents that draw the same are equal.
 */
public record ProjectDocument(Project project, Map<CircuitId, CircuitLayout> layouts) {

    public ProjectDocument {
        Objects.requireNonNull(project);
        var kept = new LinkedHashMap<CircuitId, CircuitLayout>();
        for (var entry : layouts.entrySet()) {
            Circuit circuit = project.circuits().get(entry.getKey());
            if (circuit == null) {
                throw new IllegalArgumentException("Layout of an unknown circuit: " + entry.getKey());
            }
            for (ComponentId component : entry.getValue().placements().keySet()) {
                if (!circuit.components().containsKey(component)) {
                    throw new IllegalArgumentException("Placement of an unknown component: " + component);
                }
            }
            if (!entry.getValue().isEmpty()) {
                kept.put(entry.getKey(), entry.getValue());
            }
        }
        layouts = Collections.unmodifiableMap(kept);
    }

    /** A document in which nothing has been placed yet. */
    public static ProjectDocument of(Project project) {
        return new ProjectDocument(project, Map.of());
    }

    public CircuitLayout layoutOf(CircuitId circuit) {
        if (!project.circuits().containsKey(circuit)) {
            throw new IllegalArgumentException("Unknown circuit: " + circuit);
        }
        return layouts.getOrDefault(circuit, CircuitLayout.EMPTY);
    }

    public ProjectDocument withLayout(CircuitId circuit, CircuitLayout layout) {
        var updated = new LinkedHashMap<>(layouts);
        updated.put(circuit, layout);
        return new ProjectDocument(project, updated);
    }

    /** Applies a logical edit, discarding the layout of whatever the edit removed. */
    public ProjectDocument withProject(Project edited) {
        var updated = new LinkedHashMap<CircuitId, CircuitLayout>();
        layouts.forEach((id, layout) -> {
            Circuit circuit = edited.circuits().get(id);
            if (circuit != null) {
                updated.put(id, layout.retaining(circuit.components().keySet()));
            }
        });
        return new ProjectDocument(edited, updated);
    }
}
