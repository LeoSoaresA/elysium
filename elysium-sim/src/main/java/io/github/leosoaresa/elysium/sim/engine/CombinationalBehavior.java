package io.github.leosoaresa.elysium.sim.engine;

import io.github.leosoaresa.elysium.model.catalog.Parameters;
import io.github.leosoaresa.elysium.model.value.Signal;
import java.util.List;

/** A behavior without state: the outputs depend only on the inputs. */
@FunctionalInterface
public interface CombinationalBehavior extends ComponentBehavior<Void> {

    List<Signal> compute(Parameters parameters, List<Signal> inputs);

    @Override
    default Void initialState(Parameters parameters) {
        return null;
    }

    @Override
    default Evaluation<Void> evaluate(Parameters parameters, List<Signal> inputs, Void state) {
        return new Evaluation<>(compute(parameters, inputs), null);
    }
}
