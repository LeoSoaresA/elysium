package io.github.leosoaresa.elysium.sim.netlist;

import io.github.leosoaresa.elysium.model.catalog.Parameters;
import java.util.List;

/**
 * A primitive to be simulated. Inputs and outputs are net indices, in the order the catalog
 * declares the ports.
 */
public record SimNode(InstancePath path, String typeId, Parameters parameters,
        List<Integer> inputs, List<Integer> outputs) {

    public SimNode {
        inputs = List.copyOf(inputs);
        outputs = List.copyOf(outputs);
    }
}
