package io.github.leosoaresa.elysium.sim.netlist;

import io.github.leosoaresa.elysium.model.diagnostic.Diagnostic;
import java.util.List;

/** The project cannot be simulated; the diagnostics say why. */
public class ElaborationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient List<Diagnostic> diagnostics;

    ElaborationException(List<Diagnostic> diagnostics) {
        super("Cannot elaborate: " + diagnostics.size() + " error(s)");
        this.diagnostics = List.copyOf(diagnostics);
    }

    public List<Diagnostic> diagnostics() {
        return diagnostics;
    }
}
