package io.github.leosoaresa.elysium.model.diagnostic;

/** Every problem the checker can find. The UI translates these codes into messages. */
public enum DiagnosticCode {
    INVALID_COMPONENT(Severity.ERROR),
    MISSING_SUBCIRCUIT(Severity.ERROR),
    DANGLING_PORT(Severity.ERROR),
    WIDTH_MISMATCH(Severity.ERROR),
    FLOATING_INPUT(Severity.WARNING),
    MULTIPLE_DRIVERS(Severity.WARNING);

    private final Severity severity;

    DiagnosticCode(Severity severity) {
        this.severity = severity;
    }

    public Severity severity() {
        return severity;
    }
}
