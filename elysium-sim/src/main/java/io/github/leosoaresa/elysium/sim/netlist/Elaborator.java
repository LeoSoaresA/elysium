package io.github.leosoaresa.elysium.sim.netlist;

import io.github.leosoaresa.elysium.model.catalog.ComponentCatalog;
import io.github.leosoaresa.elysium.model.catalog.PortDirection;
import io.github.leosoaresa.elysium.model.catalog.PortResolver;
import io.github.leosoaresa.elysium.model.catalog.PortSpec;
import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.ComponentInstance;
import io.github.leosoaresa.elysium.model.circuit.ComponentRef;
import io.github.leosoaresa.elysium.model.circuit.Net;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import io.github.leosoaresa.elysium.model.circuit.Project;
import io.github.leosoaresa.elysium.model.diagnostic.CircuitChecker;
import io.github.leosoaresa.elysium.model.diagnostic.Diagnostic;
import io.github.leosoaresa.elysium.model.diagnostic.Severity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Expands the hierarchy of a project into a flat netlist. */
public final class Elaborator {

    private final ComponentCatalog catalog;

    public Elaborator(ComponentCatalog catalog) {
        this.catalog = catalog;
    }

    public Netlist elaborate(Project project) {
        requireNoErrors(project);
        var expansion = new Expansion(project);
        expansion.expand(InstancePath.ROOT, project.top());
        return expansion.toNetlist();
    }

    /** Only circuits the top circuit actually uses can block the simulation. */
    private void requireNoErrors(Project project) {
        var reachable = new HashSet<CircuitId>();
        collectReachable(project, project.top(), reachable);
        List<Diagnostic> errors = new CircuitChecker(catalog).check(project).stream()
                .filter(diagnostic -> diagnostic.severity() == Severity.ERROR)
                .filter(diagnostic -> reachable.contains(diagnostic.circuit()))
                .toList();
        if (!errors.isEmpty()) {
            throw new ElaborationException(errors);
        }
    }

    private static void collectReachable(Project project, CircuitId id, Set<CircuitId> reachable) {
        Circuit circuit = project.circuits().get(id);
        if (circuit == null || !reachable.add(id)) {
            return;
        }
        for (ComponentInstance component : circuit.components().values()) {
            if (component.ref() instanceof ComponentRef.Subcircuit(CircuitId child)) {
                collectReachable(project, child, reachable);
            }
        }
    }

    /**
     * Walks the hierarchy giving each port of each instance a slot, then merges the slots that are
     * wired together (union-find). Each resulting group is one net.
     */
    private final class Expansion {

        private record Pending(InstancePath path, String typeId, ComponentInstance component,
                List<Integer> inputs, List<Integer> outputs) {
        }

        private final Project project;
        private final PortResolver resolver;
        private final Map<Netlist.ScopedPin, Integer> slots = new LinkedHashMap<>();
        private final Map<Netlist.ScopedNet, Integer> netSlots = new LinkedHashMap<>();
        private final Map<InstancePath, CircuitId> scopes = new LinkedHashMap<>();
        private final List<Integer> parents = new ArrayList<>();
        private final List<Integer> widths = new ArrayList<>();
        private final List<Pending> pending = new ArrayList<>();

        Expansion(Project project) {
            this.project = project;
            this.resolver = new PortResolver(catalog, project);
        }

        void expand(InstancePath scope, CircuitId circuitId) {
            scopes.put(scope, circuitId);
            Circuit circuit = project.circuits().get(circuitId);
            for (ComponentInstance component : circuit.components().values()) {
                List<PortSpec> ports = resolver.portsOf(component).orElseThrow();
                for (PortSpec port : ports) {
                    addSlot(scope, new PinRef(component.id(), port.id()), port.width());
                }
                switch (component.ref()) {
                    case ComponentRef.Subcircuit(CircuitId child) -> expandChild(scope, component, child);
                    case ComponentRef.Builtin(String typeId) -> addNode(scope, component, typeId, ports);
                }
            }
            for (Net net : circuit.nets().values()) {
                int first = slot(scope, net.pins().iterator().next());
                net.pins().forEach(pin -> union(first, slot(scope, pin)));
                netSlots.put(new Netlist.ScopedNet(scope, net.id()), first);
            }
        }

        /** Each pin inside the child is the same wire as the matching port outside it. */
        private void expandChild(InstancePath scope, ComponentInstance instance, CircuitId childId) {
            InstancePath childScope = scope.child(instance.id());
            expand(childScope, childId);
            for (ComponentInstance inner : project.circuits().get(childId).components().values()) {
                if (isPin(inner.ref())) {
                    String innerPort = resolver.portsOf(inner).orElseThrow().getFirst().id();
                    union(slot(scope, new PinRef(instance.id(), inner.id().value())),
                            slot(childScope, new PinRef(inner.id(), innerPort)));
                }
            }
        }

        private void addNode(InstancePath scope, ComponentInstance component, String typeId,
                List<PortSpec> ports) {
            // Pins of a subcircuit are just wires; pins of the top circuit are the outside world.
            if (isPin(component.ref()) && !scope.isRoot()) {
                return;
            }
            var inputs = new ArrayList<Integer>();
            var outputs = new ArrayList<Integer>();
            for (PortSpec port : ports) {
                int slot = slot(scope, new PinRef(component.id(), port.id()));
                (port.direction() == PortDirection.IN ? inputs : outputs).add(slot);
            }
            pending.add(new Pending(scope.child(component.id()), typeId, component, inputs, outputs));
        }

        private boolean isPin(ComponentRef ref) {
            return ref instanceof ComponentRef.Builtin(String typeId)
                    && (typeId.equals(ComponentCatalog.INPUT_PIN) || typeId.equals(ComponentCatalog.OUTPUT_PIN));
        }

        private void addSlot(InstancePath scope, PinRef pin, int width) {
            slots.put(new Netlist.ScopedPin(scope, pin), parents.size());
            parents.add(parents.size());
            widths.add(width);
        }

        private int slot(InstancePath scope, PinRef pin) {
            return slots.get(new Netlist.ScopedPin(scope, pin));
        }

        private int find(int slot) {
            while (parents.get(slot) != slot) {
                parents.set(slot, parents.get(parents.get(slot)));
                slot = parents.get(slot);
            }
            return slot;
        }

        private void union(int a, int b) {
            parents.set(find(b), find(a));
        }

        Netlist toNetlist() {
            // Number the groups in the order they first appear, so the result is deterministic.
            var indexOfRoot = new LinkedHashMap<Integer, Integer>();
            var netWidths = new ArrayList<Integer>();
            for (int slot = 0; slot < parents.size(); slot++) {
                if (indexOfRoot.putIfAbsent(find(slot), netWidths.size()) == null) {
                    netWidths.add(widths.get(slot));
                }
            }
            var nodes = pending.stream()
                    .map(node -> new SimNode(node.path(), node.typeId(),
                            catalog.require(node.typeId()).effectiveParameters(node.component().params()),
                            node.inputs().stream().map(slot -> indexOfRoot.get(find(slot))).toList(),
                            node.outputs().stream().map(slot -> indexOfRoot.get(find(slot))).toList()))
                    .toList();
            var pins = new LinkedHashMap<Netlist.ScopedPin, Integer>();
            slots.forEach((pin, slot) -> pins.put(pin, indexOfRoot.get(find(slot))));
            var nets = new LinkedHashMap<Netlist.ScopedNet, Integer>();
            netSlots.forEach((net, slot) -> nets.put(net, indexOfRoot.get(find(slot))));
            return new Netlist(nodes, netWidths, scopes, pins, nets);
        }
    }
}
