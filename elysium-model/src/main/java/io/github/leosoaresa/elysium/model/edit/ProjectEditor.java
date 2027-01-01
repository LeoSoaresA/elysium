package io.github.leosoaresa.elysium.model.edit;

import io.github.leosoaresa.elysium.model.catalog.ComponentCatalog;
import io.github.leosoaresa.elysium.model.catalog.PortResolver;
import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.Net;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import io.github.leosoaresa.elysium.model.circuit.Project;

/** Edits that need the whole project to be validated. */
public final class ProjectEditor {

    private final ComponentCatalog catalog;

    public ProjectEditor(ComponentCatalog catalog) {
        this.catalog = catalog;
    }

    /**
     * Adds the net, or replaces the one with the same id. Pins being connected now must exist.
     * Pins already in the net are kept even if a subcircuit change left them dangling.
     */
    public Project connect(Project project, CircuitId circuitId, Net net) {
        Circuit circuit = project.circuits().get(circuitId);
        if (circuit == null) {
            throw new IllegalArgumentException("Unknown circuit: " + circuitId);
        }
        var ports = new PortResolver(catalog, project);
        Net previous = circuit.nets().get(net.id());
        for (PinRef pin : net.pins()) {
            boolean alreadyConnected = previous != null && previous.pins().contains(pin);
            if (!alreadyConnected && ports.find(circuit, pin).isEmpty()) {
                throw new IllegalArgumentException("Unknown port: " + pin);
            }
        }
        Circuit edited = previous == null ? circuit.withNet(net) : circuit.withReplacedNet(net);
        return project.withReplacedCircuit(edited);
    }
}
