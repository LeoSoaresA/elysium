package io.github.leosoaresa.elysium.model.diagnostic;

import io.github.leosoaresa.elysium.model.catalog.ComponentCatalog;
import io.github.leosoaresa.elysium.model.catalog.InvalidInterfaceException;
import io.github.leosoaresa.elysium.model.catalog.PortDirection;
import io.github.leosoaresa.elysium.model.catalog.PortResolver;
import io.github.leosoaresa.elysium.model.catalog.PortSpec;
import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import io.github.leosoaresa.elysium.model.circuit.ComponentInstance;
import io.github.leosoaresa.elysium.model.circuit.Net;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import io.github.leosoaresa.elysium.model.circuit.Project;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Finds what keeps a circuit from running, or looks suspicious. */
public final class CircuitChecker {

    private final ComponentCatalog catalog;

    public CircuitChecker(ComponentCatalog catalog) {
        this.catalog = catalog;
    }

    /** The diagnostics of every circuit in the project. */
    public List<Diagnostic> check(Project project) {
        var resolver = new PortResolver(catalog, project);
        var found = new ArrayList<Diagnostic>();
        for (Circuit circuit : project.circuits().values()) {
            var ports = resolvePorts(circuit, resolver, found);
            var driven = checkNets(circuit, ports, found);
            checkFloatingInputs(circuit, ports, driven, found);
        }
        return List.copyOf(found);
    }

    /** Components whose ports cannot be known are reported and left out of the result. */
    private static Map<ComponentId, Map<String, PortSpec>> resolvePorts(Circuit circuit,
            PortResolver resolver, List<Diagnostic> found) {
        var resolved = new LinkedHashMap<ComponentId, Map<String, PortSpec>>();
        for (ComponentInstance component : circuit.components().values()) {
            var target = new Diagnostic.Target.OfComponent(component.id());
            try {
                var ports = resolver.portsOf(component);
                if (ports.isEmpty()) {
                    found.add(new Diagnostic(DiagnosticCode.MISSING_SUBCIRCUIT, circuit.id(), target, ""));
                    continue;
                }
                var byId = new LinkedHashMap<String, PortSpec>();
                ports.get().forEach(port -> byId.put(port.id(), port));
                resolved.put(component.id(), byId);
            } catch (InvalidInterfaceException e) {
                // The subcircuit reports its own pin. This instance stays unresolved, without a second error.
            } catch (IllegalArgumentException e) {
                found.add(new Diagnostic(DiagnosticCode.INVALID_COMPONENT, circuit.id(), target,
                        e.getMessage()));
            }
        }
        return resolved;
    }

    /** Checks each net and returns the pins that have, or may have, a driver. */
    private static Set<PinRef> checkNets(Circuit circuit, Map<ComponentId, Map<String, PortSpec>> ports,
            List<Diagnostic> found) {
        var driven = new HashSet<PinRef>();
        for (Net net : circuit.nets().values()) {
            var connected = new ArrayList<PortSpec>();
            boolean unresolved = false;
            for (PinRef pin : net.pins()) {
                var componentPorts = ports.get(pin.component());
                if (componentPorts == null) {
                    unresolved = true;
                } else if (componentPorts.containsKey(pin.port())) {
                    connected.add(componentPorts.get(pin.port()));
                } else {
                    found.add(new Diagnostic(DiagnosticCode.DANGLING_PORT, circuit.id(),
                            new Diagnostic.Target.OfPin(pin), ""));
                }
            }
            var target = new Diagnostic.Target.OfNet(net.id());
            if (connected.stream().mapToInt(PortSpec::width).distinct().count() > 1) {
                found.add(new Diagnostic(DiagnosticCode.WIDTH_MISMATCH, circuit.id(), target, ""));
            }
            long drivers = connected.stream().filter(port -> port.direction() == PortDirection.OUT).count();
            if (drivers > 1) {
                found.add(new Diagnostic(DiagnosticCode.MULTIPLE_DRIVERS, circuit.id(), target, ""));
            }
            // An unresolved component might be the driver, so do not pile warnings on top of its error.
            if (drivers > 0 || unresolved) {
                driven.addAll(net.pins());
            }
        }
        return driven;
    }

    private static void checkFloatingInputs(Circuit circuit, Map<ComponentId, Map<String, PortSpec>> ports,
            Set<PinRef> driven, List<Diagnostic> found) {
        ports.forEach((component, componentPorts) -> componentPorts.values().forEach(port -> {
            var pin = new PinRef(component, port.id());
            if (port.direction() == PortDirection.IN && !driven.contains(pin)) {
                found.add(new Diagnostic(DiagnosticCode.FLOATING_INPUT, circuit.id(),
                        new Diagnostic.Target.OfPin(pin), ""));
            }
        }));
    }
}
