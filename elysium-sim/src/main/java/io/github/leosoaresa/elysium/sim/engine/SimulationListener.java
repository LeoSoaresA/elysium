package io.github.leosoaresa.elysium.sim.engine;

import io.github.leosoaresa.elysium.model.value.Signal;

/** Told about every net that changes, which is what a waveform view needs. */
@FunctionalInterface
public interface SimulationListener {

    void netChanged(long time, int delta, int net, Signal value);
}
