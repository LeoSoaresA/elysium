package io.github.leosoaresa.elysium.sim.netlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import io.github.leosoaresa.elysium.model.diagnostic.Diagnostic;
import io.github.leosoaresa.elysium.model.diagnostic.DiagnosticCode;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ElaboratorTest {

    private final Elaborator elaborator = new Elaborator(ComponentCatalog.standard());

    /** a -> not -> y */
    private final Circuit inverter = Circuit.empty(new CircuitId("inv"), "Inverter")
            .withComponent(builtin("a", "pin.input"))
            .withComponent(builtin("g", "gate.not"))
            .withComponent(builtin("y", "pin.output"))
            .withNet(net("n1", pin("a", "out"), pin("g", "in")))
            .withNet(net("n2", pin("g", "out"), pin("y", "in")));

    /** x -> inv -> inv -> z */
    private final Circuit buffer = Circuit.empty(new CircuitId("buf"), "Buffer")
            .withComponent(builtin("x", "pin.input"))
            .withComponent(subcircuit("u1", "inv"))
            .withComponent(subcircuit("u2", "inv"))
            .withComponent(builtin("z", "pin.output"))
            .withNet(net("n1", pin("x", "out"), pin("u1", "a")))
            .withNet(net("n2", pin("u1", "y"), pin("u2", "a")))
            .withNet(net("n3", pin("u2", "y"), pin("z", "in")));

    private final Project project = Project.of(buffer).withCircuit(inverter);

    @Test
    void keepsTopPinsAndDissolvesInnerPins() {
        Netlist netlist = elaborator.elaborate(project);

        assertThat(netlist.nodes()).extracting(node -> node.path().toString())
                .containsExactly("x", "u1/g", "u2/g", "z");
        assertThat(netlist.netCount()).isEqualTo(3);
    }

    @Test
    void mergesNetsAcrossSubcircuitPins() {
        Netlist netlist = elaborator.elaborate(project);
        int outside = netlist.netOf(InstancePath.ROOT, new NetId("n1")).orElseThrow();

        assertThat(netlist.netOf(InstancePath.of("u1"), new NetId("n1"))).hasValue(outside);
        assertThat(netlist.netOf(InstancePath.of("u1"), pin("g", "in"))).hasValue(outside);
        assertThat(netlist.nodes().get(1).inputs()).containsExactly(outside);
        assertThat(netlist.nodes().get(0).outputs()).containsExactly(outside);
    }

    @Test
    void givesEachInstanceItsOwnInternalNets() {
        Netlist netlist = elaborator.elaborate(project);

        assertThat(netlist.nodes().get(1).outputs()).isNotEqualTo(netlist.nodes().get(2).outputs());
        assertThat(netlist.scopes()).containsOnlyKeys(
                InstancePath.ROOT, InstancePath.of("u1"), InstancePath.of("u2"));
    }

    @Test
    void namesNestedInstancesByPath() {
        Circuit top = Circuit.empty(new CircuitId("top"), "Top")
                .withComponent(subcircuit("cpu", "buf"));

        Netlist netlist = elaborator.elaborate(new Project(
                Map.of(top.id(), top, buffer.id(), buffer, inverter.id(), inverter), top.id()));

        assertThat(netlist.nodes()).extracting(node -> node.path().toString())
                .containsExactly("cpu/u1/g", "cpu/u2/g");
        assertThat(netlist.scopes()).containsKey(InstancePath.of("cpu", "u1"));
    }

    @Test
    void givesAnUnconnectedInputItsOwnNet() {
        Circuit circuit = Circuit.empty(new CircuitId("c"), "C").withComponent(builtin("g", "gate.and"));

        Netlist netlist = elaborator.elaborate(Project.of(circuit));

        assertThat(netlist.netCount()).isEqualTo(3);
        assertThat(netlist.nodes().getFirst().inputs()).doesNotHaveDuplicates();
    }

    @Test
    void refusesCircuitsWithErrors() {
        Circuit wide = inverter.withReplacedComponent(new ComponentInstance(new ComponentId("a"), "",
                new ComponentRef.Builtin("pin.input"), Map.of("width", ParamValue.of(8))));

        assertThatThrownBy(() -> elaborator.elaborate(Project.of(wide)))
                .isInstanceOfSatisfying(ElaborationException.class, e -> assertThat(e.diagnostics())
                        .extracting(Diagnostic::code).containsExactly(DiagnosticCode.WIDTH_MISMATCH));
    }

    @Test
    void ignoresErrorsInCircuitsNobodyUses() {
        Circuit broken = Circuit.empty(new CircuitId("broken"), "Broken")
                .withComponent(builtin("u", "gate.maybe"));

        assertThat(elaborator.elaborate(project.withCircuit(broken)).nodes()).hasSize(4);
    }

    private static ComponentInstance builtin(String id, String type) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin(type), Map.of());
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
