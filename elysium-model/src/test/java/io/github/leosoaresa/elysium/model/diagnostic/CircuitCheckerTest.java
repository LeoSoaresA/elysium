package io.github.leosoaresa.elysium.model.diagnostic;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.leosoaresa.elysium.model.catalog.ComponentCatalog;
import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import io.github.leosoaresa.elysium.model.circuit.ComponentInstance;
import io.github.leosoaresa.elysium.model.circuit.ComponentRef;
import io.github.leosoaresa.elysium.model.circuit.Net;
import io.github.leosoaresa.elysium.model.circuit.NetId;
import io.github.leosoaresa.elysium.model.circuit.ParamValue;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import io.github.leosoaresa.elysium.model.circuit.Project;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CircuitCheckerTest {

    private final CircuitChecker checker = new CircuitChecker(ComponentCatalog.standard());

    /** a -> not -> y */
    private final Circuit inverter = Circuit.empty(new CircuitId("inv"), "Inverter")
            .withComponent(builtin("a", "pin.input"))
            .withComponent(builtin("g", "gate.not"))
            .withComponent(builtin("y", "pin.output"))
            .withNet(net("n1", pin("a", "out"), pin("g", "in")))
            .withNet(net("n2", pin("g", "out"), pin("y", "in")));

    @Test
    void acceptsACorrectCircuit() {
        assertThat(checker.check(Project.of(inverter))).isEmpty();
    }

    @Test
    void reportsWidthMismatch() {
        Circuit circuit = inverter.withReplacedComponent(builtin("a", "pin.input", "width", 8));

        assertThat(codes(circuit)).containsExactly(DiagnosticCode.WIDTH_MISMATCH);
    }

    @Test
    void warnsAboutMultipleDrivers() {
        Circuit circuit = inverter
                .withComponent(builtin("b", "pin.input"))
                .withReplacedNet(net("n1", pin("a", "out"), pin("b", "out"), pin("g", "in")));

        var found = checker.check(Project.of(circuit));

        assertThat(found).hasSize(1);
        assertThat(found.getFirst().code()).isEqualTo(DiagnosticCode.MULTIPLE_DRIVERS);
        assertThat(found.getFirst().severity()).isEqualTo(Severity.WARNING);
        assertThat(found.getFirst().target()).isEqualTo(new Diagnostic.Target.OfNet(new NetId("n1")));
    }

    @Test
    void warnsAboutInputsWithoutADriver() {
        Circuit circuit = inverter.withoutComponent(new ComponentId("a"));

        assertThat(checker.check(Project.of(circuit)))
                .extracting(Diagnostic::target)
                .containsExactly(new Diagnostic.Target.OfPin(pin("g", "in")));
    }

    @Test
    void reportsAMissingSubcircuitWithoutCascading() {
        Circuit circuit = Circuit.empty(new CircuitId("top"), "Top")
                .withComponent(subcircuit("u1", "ghost"))
                .withComponent(builtin("y", "pin.output"))
                .withNet(net("n1", pin("u1", "q"), pin("y", "in")));

        assertThat(codes(circuit)).containsExactly(DiagnosticCode.MISSING_SUBCIRCUIT);
    }

    @Test
    void reportsPortsLeftDanglingByASubcircuitChange() {
        Circuit top = Circuit.empty(new CircuitId("top"), "Top")
                .withComponent(subcircuit("u1", "inv"))
                .withComponent(builtin("x", "pin.input"))
                .withNet(net("n1", pin("x", "out"), pin("u1", "a")));
        Circuit changed = inverter.withoutComponent(new ComponentId("a"));

        var found = checker.check(Project.of(top).withCircuit(changed));

        assertThat(found)
                .filteredOn(diagnostic -> diagnostic.circuit().equals(top.id()))
                .extracting(Diagnostic::code)
                .containsExactly(DiagnosticCode.DANGLING_PORT);
    }

    @Test
    void reportsUnknownTypesAndInvalidParameters() {
        Circuit circuit = Circuit.empty(new CircuitId("c"), "C")
                .withComponent(builtin("u1", "gate.maybe"))
                .withComponent(builtin("u2", "gate.and", "inputs", 1));

        assertThat(codes(circuit)).containsExactly(
                DiagnosticCode.INVALID_COMPONENT, DiagnosticCode.INVALID_COMPONENT);
    }

    @Test
    void reportsAnInvalidSubcircuitPinOnlyInTheSubcircuit() {
        Circuit child = Circuit.empty(new CircuitId("child"), "Child")
                .withComponent(builtin("a", "pin.input", "width", 99));
        Circuit top = Circuit.empty(new CircuitId("top"), "Top")
                .withComponent(subcircuit("u1", "child"));

        var found = checker.check(Project.of(top).withCircuit(child));

        assertThat(found).extracting(Diagnostic::circuit).containsExactly(child.id());
    }

    private List<DiagnosticCode> codes(Circuit circuit) {
        return checker.check(Project.of(circuit)).stream().map(Diagnostic::code).toList();
    }

    private static ComponentInstance builtin(String id, String type) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin(type), Map.of());
    }

    private static ComponentInstance builtin(String id, String type, String param, long value) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin(type),
                Map.of(param, ParamValue.of(value)));
    }

    private static ComponentInstance subcircuit(String id, String circuit) {
        return new ComponentInstance(new ComponentId(id), "",
                new ComponentRef.Subcircuit(new CircuitId(circuit)), Map.of());
    }

    private static PinRef pin(String component, String port) {
        return new PinRef(new ComponentId(component), port);
    }

    private static Net net(String id, PinRef... pins) {
        return new Net(new NetId(id), "", Set.of(pins));
    }
}
