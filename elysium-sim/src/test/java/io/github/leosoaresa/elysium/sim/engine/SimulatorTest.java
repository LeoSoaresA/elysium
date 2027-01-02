package io.github.leosoaresa.elysium.sim.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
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
import io.github.leosoaresa.elysium.model.value.LogicValue;
import io.github.leosoaresa.elysium.model.value.Signal;
import io.github.leosoaresa.elysium.sim.netlist.Elaborator;
import io.github.leosoaresa.elysium.sim.netlist.InstancePath;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The gates here are one-bit stand-ins; the real ones have their own issue. */
class SimulatorTest {

    private static final Signal ZERO = Signal.of(1, 0);
    private static final Signal ONE = Signal.of(1, 1);
    private static final Signal UNKNOWN = Signal.filled(1, LogicValue.X);

    private static final CombinationalBehavior NOT = (parameters, inputs) -> {
        Signal in = inputs.getFirst();
        return List.of(in.equals(ZERO) ? ONE : in.equals(ONE) ? ZERO : UNKNOWN);
    };

    private static final CombinationalBehavior AND = (parameters, inputs) -> {
        if (inputs.contains(ZERO)) {
            return List.of(ZERO);
        }
        return List.of(inputs.stream().allMatch(ONE::equals) ? ONE : UNKNOWN);
    };

    private static final Map<String, ComponentBehavior<?>> GATES = Map.of("gate.not", NOT, "gate.and", AND);

    /** a -> n1 -> n2 -> y */
    private static Circuit chain(long delay) {
        return Circuit.empty(new CircuitId("chain"), "Chain")
                .withComponent(builtin("a", "pin.input"))
                .withComponent(gate("g1", "gate.not", delay))
                .withComponent(gate("g2", "gate.not", delay))
                .withComponent(builtin("y", "pin.output"))
                .withNet(net("in", pin("a", "out"), pin("g1", "in")))
                .withNet(net("mid", pin("g1", "out"), pin("g2", "in")))
                .withNet(net("out", pin("g2", "out"), pin("y", "in")));
    }

    /** enable AND the inverted output: stable while disabled, oscillates when enabled. */
    private static Circuit ring(long delay) {
        return Circuit.empty(new CircuitId("ring"), "Ring")
                .withComponent(builtin("en", "pin.input"))
                .withComponent(gate("and", "gate.and", delay))
                .withComponent(gate("not", "gate.not", delay))
                .withNet(net("enable", pin("en", "out"), pin("and", "in0")))
                .withNet(net("a", pin("and", "out"), pin("not", "in")))
                .withNet(net("b", pin("not", "out"), pin("and", "in1")));
    }

    @Test
    void startsWithInputsAtZeroAndGateOutputsUnknown() {
        Simulator simulator = simulate(chain(1), GATES);

        assertThat(read(simulator, "in")).isEqualTo(ZERO);
        assertThat(read(simulator, "out")).isEqualTo(UNKNOWN);
        assertThat(simulator.settle()).isEqualTo(RunStatus.STABLE);
        assertThat(read(simulator, "out")).isEqualTo(ZERO);
    }

    @Test
    void eachGateTakesOneTimeUnit() {
        Simulator simulator = simulate(chain(1), GATES);
        simulator.settle();
        long start = simulator.time();
        simulator.setInput(InstancePath.of("a"), ONE);

        assertThat(simulator.step()).isEqualTo(RunStatus.PENDING);
        assertThat(read(simulator, "mid")).isEqualTo(ONE);
        assertThat(simulator.step()).isEqualTo(RunStatus.PENDING);
        assertThat(read(simulator, "mid")).isEqualTo(ZERO);
        assertThat(simulator.step()).isEqualTo(RunStatus.STABLE);
        assertThat(read(simulator, "out")).isEqualTo(ONE);
        assertThat(simulator.time()).isEqualTo(start + 2);
    }

    @Test
    void zeroDelayResolvesInDeltaCycles() {
        Simulator simulator = simulate(chain(0), GATES);
        var deltas = new ArrayList<Integer>();
        simulator.addListener((time, delta, net, value) -> deltas.add(delta));

        simulator.settle();

        assertThat(simulator.time()).isZero();
        assertThat(deltas).containsExactly(1, 2);
        assertThat(read(simulator, "out")).isEqualTo(ZERO);
    }

    @Test
    void keepsAPulseShorterThanTheDelay() {
        Simulator simulator = simulate(chain(5), GATES);
        simulator.settle();
        long start = simulator.time();
        var changes = new ArrayList<Long>();
        simulator.addListener((time, delta, net, value) -> {
            if (value.equals(ZERO) && time > start + 2) {
                changes.add(time - start);
            }
        });

        simulator.setInput(InstancePath.of("a"), ONE);
        simulator.runFor(2);
        simulator.setInput(InstancePath.of("a"), ZERO);
        simulator.settle();

        // g1 output pulses low from 5 to 7; g2 output pulses high from 10 to 12.
        assertThat(changes).containsExactly(5L, 12L);
    }

    @Test
    void reportsOscillationAndRecovers() {
        for (long delay : new long[] {0, 1}) {
            Simulator simulator = new Simulator(
                    new Elaborator(ComponentCatalog.standard()).elaborate(Project.of(ring(delay))), GATES, 100);
            assertThat(simulator.settle()).isEqualTo(RunStatus.STABLE);

            simulator.setInput(InstancePath.of("en"), ONE);
            assertThat(simulator.settle()).isEqualTo(RunStatus.OSCILLATING);

            simulator.setInput(InstancePath.of("en"), ZERO);
            assertThat(simulator.settle()).isEqualTo(RunStatus.STABLE);
        }
    }

    @Test
    void resolvesSeveralDriversOfANet() {
        Circuit circuit = Circuit.empty(new CircuitId("c"), "C")
                .withComponent(builtin("a", "pin.input"))
                .withComponent(builtin("b", "pin.input"))
                .withNet(net("bus", pin("a", "out"), pin("b", "out")));
        Simulator simulator = simulate(circuit, GATES);

        simulator.setInput(InstancePath.of("a"), ONE);
        simulator.settle();

        assertThat(read(simulator, "bus")).isEqualTo(UNKNOWN);
    }

    @Test
    void keepsTheStateOfEachInstanceApart() {
        // Stands in for a sequential component: counts the evaluations that saw a one.
        var states = new ArrayList<Integer>();
        ComponentBehavior<Integer> counter = new ComponentBehavior<>() {
            @Override
            public Integer initialState(io.github.leosoaresa.elysium.model.catalog.Parameters parameters) {
                return 0;
            }

            @Override
            public Evaluation<Integer> evaluate(io.github.leosoaresa.elysium.model.catalog.Parameters parameters,
                    List<Signal> inputs, Integer count) {
                int updated = inputs.getFirst().equals(ONE) ? count + 1 : count;
                states.add(updated);
                return new Evaluation<>(List.of(ZERO), updated);
            }
        };
        Circuit circuit = Circuit.empty(new CircuitId("c"), "C")
                .withComponent(builtin("a", "pin.input"))
                .withComponent(builtin("u1", "gate.not"))
                .withComponent(builtin("u2", "gate.not"))
                .withNet(net("in", pin("a", "out"), pin("u1", "in"), pin("u2", "in")));
        Simulator simulator = simulate(circuit, Map.of("gate.not", counter));

        simulator.setInput(InstancePath.of("a"), ONE);
        simulator.settle();

        assertThat(states).containsExactly(0, 0, 1, 1);
    }

    @Test
    void rejectsANonPositiveEventLimit() {
        var netlist = new Elaborator(ComponentCatalog.standard()).elaborate(Project.of(chain(1)));

        for (int limit : new int[] {0, -1}) {
            assertThatIllegalArgumentException().isThrownBy(() -> new Simulator(netlist, GATES, limit));
        }
    }

    @Test
    void failsInsteadOfOverflowingTheClock() {
        Simulator simulator = simulate(chain(1), GATES);
        simulator.settle();
        simulator.runFor(Long.MAX_VALUE - simulator.time());
        simulator.setInput(InstancePath.of("a"), ONE);

        assertThatThrownBy(simulator::settle).isInstanceOf(ArithmeticException.class);
    }

    @Test
    void rejectsBadInputs() {
        Simulator simulator = simulate(chain(1), GATES);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> simulator.setInput(InstancePath.of("g1"), ONE));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> simulator.setInput(InstancePath.of("a"), Signal.of(2, 1)));
    }

    private static Simulator simulate(Circuit circuit, Map<String, ComponentBehavior<?>> behaviors) {
        var netlist = new Elaborator(ComponentCatalog.standard()).elaborate(Project.of(circuit));
        return new Simulator(netlist, behaviors);
    }

    private static Signal read(Simulator simulator, String net) {
        return simulator.value(InstancePath.ROOT, new NetId(net));
    }

    private static ComponentInstance builtin(String id, String type) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin(type), Map.of());
    }

    private static ComponentInstance gate(String id, String type, long delay) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin(type),
                Map.of("delay", ParamValue.of(delay)));
    }

    private static PinRef pin(String component, String port) {
        return new PinRef(new ComponentId(component), port);
    }

    private static Net net(String id, PinRef... pins) {
        return new Net(new NetId(id), "", Set.of(pins));
    }
}
