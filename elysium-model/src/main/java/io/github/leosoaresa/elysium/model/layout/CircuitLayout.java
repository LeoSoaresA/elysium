package io.github.leosoaresa.elysium.model.layout;

import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** How one circuit is drawn. A component may have no placement; the editor then chooses one. */
public record CircuitLayout(Map<ComponentId, ComponentPlacement> placements, List<Annotation> annotations) {

    public static final CircuitLayout EMPTY = new CircuitLayout(Map.of(), List.of());

    public CircuitLayout {
        placements = Collections.unmodifiableMap(new LinkedHashMap<>(placements));
        placements.forEach((component, placement) -> {
            Objects.requireNonNull(component);
            Objects.requireNonNull(placement);
        });
        annotations = List.copyOf(annotations);
    }

    public boolean isEmpty() {
        return placements.isEmpty() && annotations.isEmpty();
    }

    /** Places or moves a component. */
    public CircuitLayout withPlacement(ComponentId component, ComponentPlacement placement) {
        var updated = new LinkedHashMap<>(placements);
        updated.put(component, placement);
        return new CircuitLayout(updated, annotations);
    }

    /** Keeps only the placements of the given components. Annotations stay. */
    CircuitLayout retaining(Set<ComponentId> components) {
        var kept = new LinkedHashMap<>(placements);
        kept.keySet().retainAll(components);
        return new CircuitLayout(kept, annotations);
    }
}
