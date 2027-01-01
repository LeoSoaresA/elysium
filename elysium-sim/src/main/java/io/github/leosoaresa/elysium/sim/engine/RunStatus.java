package io.github.leosoaresa.elysium.sim.engine;

public enum RunStatus {
    /** Nothing left to do. */
    STABLE,
    /** Events are waiting for a later time. */
    PENDING,
    /** The event limit was reached: the circuit does not seem to settle. */
    OSCILLATING
}
