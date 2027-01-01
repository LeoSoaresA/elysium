package io.github.leosoaresa.elysium.sim.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.leosoaresa.elysium.model.catalog.ComponentCatalog;
import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import io.github.leosoaresa.elysium.model.circuit.ComponentInstance;
import io.github.leosoaresa.elysium.model.circuit.ComponentRef;
import io.github.leosoaresa.elysium.model.circuit.Net;
import io.github.leosoaresa.elysium.model.circuit.NetId;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import io.github.leosoaresa.elysium.model.circuit.Project;
import io.github.leosoaresa.elysium.model.value.Signal;
import io.github.leosoaresa.elysium.sim.behavior.StandardBehaviors;
import io.github.leosoaresa.elysium.sim.engine.RunStatus;
import io.github.leosoaresa.elysium.sim.engine.Simulator;
import io.github.leosoaresa.elysium.sim.netlist.Elaborator;
import io.github.leosoaresa.elysium.sim.netlist.InstancePath;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The circuits that say v0.1 is done, built with the public API and the real gates. */
class AcceptanceTest {

    private static final Circuit HALF_ADDER = Circuit.empty(new CircuitId("half-adder"), "Half adder")
            .withComponent(input("a"))
            .withComponent(input("b"))
            .withComponent(gate("xor", "gate.xor"))
            .withComponent(gate("and", "gate.and"))
            .withComponent(output("s"))
            .withComponent(output("c"))
            .withNet(net("a", pin("a", "out"), pin("xor", "in0"), pin("and", "in0")))
            .withNet(net("b", pin("b", "out"), pin("xor", "in1"), pin("and", "in1")))
            .withNet(net("s", pin("xor", "out"), pin("s", "in")))
            .withNet(net("c", pin("and", "out"), pin("c", "in")));

    private static final Circuit FULL_ADDER = Circuit.empty(new CircuitId("full-adder"), "Full adder")
            .withComponent(input("a"))
            .withComponent(input("b"))
            .withComponent(input("cin"))
            .withComponent(halfAdder("ha1"))
            .withComponent(halfAdder("ha2"))
            .withComponent(gate("or", "gate.or"))
            .withComponent(output("sum"))
            .withComponent(output("cout"))
            .withNet(net("a", pin("a", "out"), pin("ha1", "a")))
            .withNet(net("b", pin("b", "out"), pin("ha1", "b")))
            .withNet(net("partial", pin("ha1", "s"), pin("ha2", "a")))
            .withNet(net("cin", pin("cin", "out"), pin("ha2", "b")))
            .withNet(net("carry1", pin("ha1", "c"), pin("or", "in0")))
            .withNet(net("carry2", pin("ha2", "c"), pin("or", "in1")))
            .withNet(net("sum", pin("ha2", "s"), pin("sum", "in")))
            .withNet(net("cout", pin("or", "out"), pin("cout", "in")));

    @ParameterizedTest
    @CsvSource({
        "0,0,0, 0,0", "0,0,1, 1,0", "0,1,0, 1,0", "0,1,1, 0,1",
        "1,0,0, 1,0", "1,0,1, 0,1", "1,1,0, 0,1", "1,1,1, 1,1"
    })
    void fullAdderBuiltFromTwoHalfAdders(int a, int b, int cin, int sum, int cout) {
        Simulator simulator = simulate(Project.of(FULL_ADDER).withCircuit(HALF_ADDER));

        set(simulator, "a", a);
        set(simulator, "b", b);
        set(simulator, "cin", cin);

        assertThat(simulator.settle()).isEqualTo(RunStatus.STABLE);
        assertThat(read(simulator, "sum")).isEqualTo(Signal.of(1, sum));
        assertThat(read(simulator, "cout")).isEqualTo(Signal.of(1, cout));
    }

    @Test
    void srLatchRemembersWhatWasSet() {
        Simulator simulator = simulate(Project.of(srLatch()));
        simulator.settle();
        assertThat(read(simulator, "q")).hasToString("X");

        pulse(simulator, "s");
        assertThat(read(simulator, "q")).hasToString("1");
        assertThat(read(simulator, "qn")).hasToString("0");

        pulse(simulator, "r");
        assertThat(read(simulator, "q")).hasToString("0");
        assertThat(read(simulator, "qn")).hasToString("1");
    }

    @Test
    void srLatchOscillatesWhenBothInputsAreReleasedTogether() {
        Simulator simulator = simulate(Project.of(srLatch()));
        set(simulator, "s", 1);
        set(simulator, "r", 1);
        simulator.settle();

        set(simulator, "s", 0);
        set(simulator, "r", 0);

        assertThat(simulator.settle()).isEqualTo(RunStatus.OSCILLATING);
    }

    @Test
    void enabledRingOscillatorReachesTheLimit() {
        Circuit ring = Circuit.empty(new CircuitId("ring"), "Ring oscillator")
                .withComponent(input("en"))
                .withComponent(gate("nand", "gate.nand"))
                .withComponent(gate("not1", "gate.not"))
                .withComponent(gate("not2", "gate.not"))
                .withNet(net("en", pin("en", "out"), pin("nand", "in0")))
                .withNet(net("x", pin("nand", "out"), pin("not1", "in")))
                .withNet(net("y", pin("not1", "out"), pin("not2", "in")))
                .withNet(net("z", pin("not2", "out"), pin("nand", "in1")));
        Simulator simulator = simulate(Project.of(ring));
        assertThat(simulator.settle()).isEqualTo(RunStatus.STABLE);

        set(simulator, "en", 1);

        assertThat(simulator.settle()).isEqualTo(RunStatus.OSCILLATING);
    }

    /** Regression from the first prototype, where one loose input forced an OR to 0. */
    @Test
    void orWithAFloatingInputStillSeesTheOtherOne() {
        Circuit circuit = Circuit.empty(new CircuitId("or"), "Or")
                .withComponent(input("a"))
                .withComponent(gate("or", "gate.or"))
                .withNet(net("a", pin("a", "out"), pin("or", "in0")))
                .withNet(net("y", pin("or", "out")));
        Simulator simulator = simulate(Project.of(circuit));

        set(simulator, "a", 1);
        simulator.settle();

        assertThat(read(simulator, "y")).hasToString("1");
    }

    /** q = NOR(r, qn) and qn = NOR(s, q). */
    private static Circuit srLatch() {
        return Circuit.empty(new CircuitId("sr"), "SR latch")
                .withComponent(input("s"))
                .withComponent(input("r"))
                .withComponent(gate("top", "gate.nor"))
                .withComponent(gate("bottom", "gate.nor"))
                .withNet(net("s", pin("s", "out"), pin("bottom", "in0")))
                .withNet(net("r", pin("r", "out"), pin("top", "in0")))
                .withNet(net("q", pin("top", "out"), pin("bottom", "in1")))
                .withNet(net("qn", pin("bottom", "out"), pin("top", "in1")));
    }

    private static Simulator simulate(Project project) {
        var netlist = new Elaborator(ComponentCatalog.standard()).elaborate(project);
        return new Simulator(netlist, StandardBehaviors.all());
    }

    private static void set(Simulator simulator, String input, int value) {
        simulator.setInput(InstancePath.of(input), Signal.of(1, value));
    }

    private static void pulse(Simulator simulator, String input) {
        set(simulator, input, 1);
        simulator.settle();
        set(simulator, input, 0);
        assertThat(simulator.settle()).isEqualTo(RunStatus.STABLE);
    }

    private static Signal read(Simulator simulator, String net) {
        return simulator.value(InstancePath.ROOT, new NetId(net));
    }

    private static ComponentInstance input(String id) {
        return gate(id, "pin.input");
    }

    private static ComponentInstance output(String id) {
        return gate(id, "pin.output");
    }

    private static ComponentInstance gate(String id, String type) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin(type), Map.of());
    }

    private static ComponentInstance halfAdder(String id) {
        return new ComponentInstance(new ComponentId(id), "",
                new ComponentRef.Subcircuit(new CircuitId("half-adder")), Map.of());
    }

    private static PinRef pin(String component, String port) {
        return new PinRef(new ComponentId(component), port);
    }

    private static Net net(String id, PinRef... pins) {
        return new Net(new NetId(id), "", Set.of(pins));
    }
}
