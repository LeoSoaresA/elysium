package io.github.leosoaresa.elysium.model.circuit;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * An immutable circuit definition (ADR 0001). Every edit returns a new circuit.
 * Components and nets keep their insertion order.
 */
public record Circuit(CircuitId id, String name,
        Map<ComponentId, ComponentInstance> components, Map<NetId, Net> nets) {

    public Circuit {
        Objects.requireNonNull(id);
        Objects.requireNonNull(name);
        components = Collections.unmodifiableMap(new LinkedHashMap<>(components));
        nets = Collections.unmodifiableMap(new LinkedHashMap<>(nets));

        for (var entry : components.entrySet()) {
            require(entry.getKey().equals(entry.getValue().id()), "Component under the wrong id: " + entry.getKey());
        }
        Set<PinRef> connected = new HashSet<>();
        for (var entry : nets.entrySet()) {
            require(entry.getKey().equals(entry.getValue().id()), "Net under the wrong id: " + entry.getKey());
            for (PinRef pin : entry.getValue().pins()) {
                require(components.containsKey(pin.component()), "Unknown component: " + pin.component());
                require(connected.add(pin), "Pin in two nets: " + pin);
            }
        }
    }

    public static Circuit empty(CircuitId id, String name) {
        return new Circuit(id, name, Map.of(), Map.of());
    }

    public Circuit withComponent(ComponentInstance component) {
        require(!components.containsKey(component.id()), "Duplicate component: " + component.id());
        return putComponent(component);
    }

    public Circuit withReplacedComponent(ComponentInstance component) {
        require(components.containsKey(component.id()), "Unknown component: " + component.id());
        return putComponent(component);
    }

    /** Removes the component and its pins from every net; nets left empty are dropped. */
    public Circuit withoutComponent(ComponentId componentId) {
        require(components.containsKey(componentId), "Unknown component: " + componentId);
        var remainingComponents = new LinkedHashMap<>(components);
        remainingComponents.remove(componentId);

        var remainingNets = new LinkedHashMap<NetId, Net>();
        for (Net net : nets.values()) {
            var pins = new LinkedHashSet<>(net.pins());
            pins.removeIf(pin -> pin.component().equals(componentId));
            if (!pins.isEmpty()) {
                remainingNets.put(net.id(), new Net(net.id(), net.name(), pins));
            }
        }
        return new Circuit(id, name, remainingComponents, remainingNets);
    }

    public Circuit withNet(Net net) {
        require(!nets.containsKey(net.id()), "Duplicate net: " + net.id());
        return putNet(net);
    }

    public Circuit withReplacedNet(Net net) {
        require(nets.containsKey(net.id()), "Unknown net: " + net.id());
        return putNet(net);
    }

    public Circuit withoutNet(NetId netId) {
        require(nets.containsKey(netId), "Unknown net: " + netId);
        var remaining = new LinkedHashMap<>(nets);
        remaining.remove(netId);
        return new Circuit(id, name, components, remaining);
    }

    private Circuit putComponent(ComponentInstance component) {
        var updated = new LinkedHashMap<>(components);
        updated.put(component.id(), component);
        return new Circuit(id, name, updated, nets);
    }

    private Circuit putNet(Net net) {
        var updated = new LinkedHashMap<>(nets);
        updated.put(net.id(), net);
        return new Circuit(id, name, components, updated);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
