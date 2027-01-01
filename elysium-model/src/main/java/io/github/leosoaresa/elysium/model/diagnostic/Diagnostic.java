package io.github.leosoaresa.elysium.model.diagnostic;

import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import io.github.leosoaresa.elysium.model.circuit.NetId;
import io.github.leosoaresa.elysium.model.circuit.PinRef;

/**
 * One problem in one circuit. The target says what to highlight; the detail is a note for
 * developers and may be empty.
 */
public record Diagnostic(DiagnosticCode code, CircuitId circuit, Target target, String detail) {

    public sealed interface Target {
        record OfComponent(ComponentId id) implements Target {
        }

        record OfNet(NetId id) implements Target {
        }

        record OfPin(PinRef pin) implements Target {
        }
    }

    public Severity severity() {
        return code.severity();
    }
}
