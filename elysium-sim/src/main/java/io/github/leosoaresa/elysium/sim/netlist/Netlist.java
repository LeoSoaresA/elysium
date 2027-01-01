package io.github.leosoaresa.elysium.sim.netlist;

import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.NetId;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * The flat form of a project: primitive nodes connected by numbered nets. The hierarchy survives
 * only as names. In lookups, the scope is the path of the circuit instance that holds the pin or
 * net.
 */
public final class Netlist {

    record ScopedPin(InstancePath scope, PinRef pin) {
    }

    record ScopedNet(InstancePath scope, NetId net) {
    }

    private final List<SimNode> nodes;
    private final List<Integer> widths;
    private final Map<InstancePath, CircuitId> scopes;
    private final Map<ScopedPin, Integer> pins;
    private final Map<ScopedNet, Integer> nets;

    Netlist(List<SimNode> nodes, List<Integer> widths, Map<InstancePath, CircuitId> scopes,
            Map<ScopedPin, Integer> pins, Map<ScopedNet, Integer> nets) {
        this.nodes = List.copyOf(nodes);
        this.widths = List.copyOf(widths);
        this.scopes = Collections.unmodifiableMap(new LinkedHashMap<>(scopes));
        this.pins = Map.copyOf(pins);
        this.nets = Map.copyOf(nets);
    }

    public List<SimNode> nodes() {
        return nodes;
    }

    public int netCount() {
        return widths.size();
    }

    public int width(int net) {
        return widths.get(net);
    }

    /** Every circuit instance, starting at the root, and the circuit it instantiates. */
    public Map<InstancePath, CircuitId> scopes() {
        return scopes;
    }

    public OptionalInt netOf(InstancePath scope, PinRef pin) {
        return optional(pins.get(new ScopedPin(scope, pin)));
    }

    public OptionalInt netOf(InstancePath scope, NetId net) {
        return optional(nets.get(new ScopedNet(scope, net)));
    }

    private static OptionalInt optional(Integer index) {
        return index == null ? OptionalInt.empty() : OptionalInt.of(index);
    }
}
