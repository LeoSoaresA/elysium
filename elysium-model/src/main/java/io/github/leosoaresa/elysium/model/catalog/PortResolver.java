package io.github.leosoaresa.elysium.model.catalog;

import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.ComponentInstance;
import io.github.leosoaresa.elysium.model.circuit.ComponentRef;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import io.github.leosoaresa.elysium.model.circuit.Project;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Answers which ports the instances of a project have, built-ins and subcircuits alike. */
public final class PortResolver {

    private final ComponentCatalog catalog;
    private final Project project;

    public PortResolver(ComponentCatalog catalog, Project project) {
        this.catalog = catalog;
        this.project = project;
    }

    /** Empty when the instance refers to a circuit that is not in the project. */
    public Optional<List<PortSpec>> portsOf(ComponentInstance instance) {
        return switch (instance.ref()) {
            case ComponentRef.Builtin(String typeId) ->
                    Optional.of(catalog.require(typeId).ports(instance.params()));
            case ComponentRef.Subcircuit(CircuitId circuitId) -> {
                if (!instance.params().isEmpty()) {
                    throw new IllegalArgumentException("Subcircuits take no parameters: " + instance.id());
                }
                yield Optional.ofNullable(project.circuits().get(circuitId)).map(this::interfaceOf);
            }
        };
    }

    /** The ports a circuit shows when used as a subcircuit: one per pin, in the order they were added. */
    public List<PortSpec> interfaceOf(Circuit circuit) {
        var ports = new ArrayList<PortSpec>();
        for (ComponentInstance component : circuit.components().values()) {
            if (component.ref() instanceof ComponentRef.Builtin(String typeId)) {
                boolean input = typeId.equals(ComponentCatalog.INPUT_PIN);
                if (input || typeId.equals(ComponentCatalog.OUTPUT_PIN)) {
                    int width = pinWidth(circuit, component, typeId);
                    var direction = input ? PortDirection.IN : PortDirection.OUT;
                    ports.add(new PortSpec(component.id().value(), direction, width));
                }
            }
        }
        return List.copyOf(ports);
    }

    private int pinWidth(Circuit circuit, ComponentInstance pin, String typeId) {
        try {
            return catalog.require(typeId).effectiveParameters(pin.params()).intValue("width");
        } catch (IllegalArgumentException e) {
            throw new InvalidInterfaceException("Invalid pin " + pin.id().value() + " in "
                    + circuit.id().value() + ": " + e.getMessage(), e);
        }
    }

    public Optional<PortSpec> find(Circuit circuit, PinRef pin) {
        return Optional.ofNullable(circuit.components().get(pin.component()))
                .flatMap(this::portsOf)
                .flatMap(ports -> ports.stream().filter(port -> port.id().equals(pin.port())).findFirst());
    }
}
