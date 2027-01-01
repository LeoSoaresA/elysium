package io.github.leosoaresa.elysium.sim.engine;

import io.github.leosoaresa.elysium.model.catalog.Parameters;
import io.github.leosoaresa.elysium.model.value.Signal;
import java.util.List;

/**
 * How a component type reacts to its inputs. One behavior serves every instance: the state of each
 * instance is held by the simulator, handed in and returned, and should be immutable.
 */
public interface ComponentBehavior<S> {

    S initialState(Parameters parameters);

    /** Inputs and outputs follow the order in which the catalog declares the ports. */
    Evaluation<S> evaluate(Parameters parameters, List<Signal> inputs, S state);

    record Evaluation<S>(List<Signal> outputs, S state) {
        public Evaluation {
            outputs = List.copyOf(outputs);
        }
    }
}
