package io.github.leosoaresa.elysium.sim.behavior;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.leosoaresa.elysium.model.catalog.ComponentCatalog;
import io.github.leosoaresa.elysium.model.catalog.Parameters;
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
import io.github.leosoaresa.elysium.model.value.Signal;
import io.github.leosoaresa.elysium.sim.engine.CombinationalBehavior;
import io.github.leosoaresa.elysium.sim.engine.Simulator;
import io.github.leosoaresa.elysium.sim.netlist.Elaborator;
import io.github.leosoaresa.elysium.sim.netlist.InstancePath;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StandardBehaviorsTest {

    @ParameterizedTest
    @CsvSource({
        // a, b, and, or, nand, nor, xor, xnor
        "0,0, 0,0,1,1,0,1", "0,1, 0,1,1,0,1,0", "0,X, 0,X,1,X,X,X", "0,Z, 0,X,1,X,X,X",
        "1,0, 0,1,1,0,1,0", "1,1, 1,1,0,0,0,1", "1,X, X,1,X,0,X,X", "1,Z, X,1,X,0,X,X",
        "X,0, 0,X,1,X,X,X", "X,1, X,1,X,0,X,X", "X,X, X,X,X,X,X,X", "X,Z, X,X,X,X,X,X",
        "Z,0, 0,X,1,X,X,X", "Z,1, X,1,X,0,X,X", "Z,X, X,X,X,X,X,X", "Z,Z, X,X,X,X,X,X"
    })
    void twoInputTruthTable(String a, String b, String and, String or, String nand, String nor,
            String xor, String xnor) {
        assertThat(run("gate.and", a, b)).isEqualTo(and);
        assertThat(run("gate.or", a, b)).isEqualTo(or);
        assertThat(run("gate.nand", a, b)).isEqualTo(nand);
        assertThat(run("gate.nor", a, b)).isEqualTo(nor);
        assertThat(run("gate.xor", a, b)).isEqualTo(xor);
        assertThat(run("gate.xnor", a, b)).isEqualTo(xnor);
    }

    @ParameterizedTest
    @CsvSource({
        // bus, and, or, nand, nor, xor, xnor
        "1111, 1,1,0,0,0,1", "0000, 0,0,1,1,0,1", "1110, 0,1,1,0,1,0",
        "1X10, 0,1,1,0,X,X", "11XZ, X,1,X,0,X,X", "00XZ, 0,X,1,X,X,X"
    })
    void reductionTruthTable(String bus, String and, String or, String nand, String nor,
            String xor, String xnor) {
        assertThat(run("reduce.and", bus)).isEqualTo(and);
        assertThat(run("reduce.or", bus)).isEqualTo(or);
        assertThat(run("reduce.nand", bus)).isEqualTo(nand);
        assertThat(run("reduce.nor", bus)).isEqualTo(nor);
        assertThat(run("reduce.xor", bus)).isEqualTo(xor);
        assertThat(run("reduce.xnor", bus)).isEqualTo(xnor);
    }

    @Test
    void worksBitByBitOnBuses() {
        assertThat(run("gate.and", "10XZ", "1111")).isEqualTo("10XX");
        assertThat(run("gate.or", "10XZ", "0000")).isEqualTo("10XX");
        assertThat(run("gate.not", "01XZ")).isEqualTo("10XX");
    }

    @Test
    void xorOfManyInputsIsOddParity() {
        assertThat(run("gate.xor", "1", "1", "1")).isEqualTo("1");
        assertThat(run("gate.xnor", "1", "1", "1")).isEqualTo("0");
    }

    @Test
    void everyCatalogTypeButThePinsHasABehavior() {
        var expected = ComponentCatalog.standard().typeIds().stream()
                .filter(id -> !id.startsWith("pin."))
                .toList();

        assertThat(StandardBehaviors.all().keySet()).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    void computesAZeroFlagInTheSimulator() {
        Circuit circuit = Circuit.empty(new CircuitId("zero"), "Zero flag")
                .withComponent(component("result", "pin.input", Map.of("width", ParamValue.of(32))))
                .withComponent(component("nor", "reduce.nor", Map.of("width", ParamValue.of(32))))
                .withNet(new Net(new NetId("bus"), "", Set.of(pin("result", "out"), pin("nor", "in"))))
                .withNet(new Net(new NetId("zero"), "", Set.of(pin("nor", "out"))));
        var netlist = new Elaborator(ComponentCatalog.standard()).elaborate(Project.of(circuit));
        var simulator = new Simulator(netlist, StandardBehaviors.all());

        simulator.settle();
        assertThat(simulator.value(InstancePath.ROOT, new NetId("zero"))).isEqualTo(Signal.of(1, 1));

        simulator.setInput(InstancePath.of("result"), Signal.of(32, 0x8000_0000L));
        simulator.settle();
        assertThat(simulator.value(InstancePath.ROOT, new NetId("zero"))).isEqualTo(Signal.of(1, 0));
    }

    /** Runs one behavior on binary literals. */
    private static String run(String type, String... inputs) {
        var behavior = (CombinationalBehavior) StandardBehaviors.all().get(type);
        List<Signal> signals = Arrays.stream(inputs).map(Signal::parse).toList();
        return behavior.compute(new Parameters(Map.of()), signals).getFirst().toBinaryString();
    }

    private static ComponentInstance component(String id, String type, Map<String, ParamValue> params) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin(type), params);
    }

    private static PinRef pin(String component, String port) {
        return new PinRef(new ComponentId(component), port);
    }
}
