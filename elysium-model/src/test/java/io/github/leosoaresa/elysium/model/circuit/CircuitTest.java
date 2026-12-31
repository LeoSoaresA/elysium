package io.github.leosoaresa.elysium.model.circuit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CircuitTest {

    private static final PinRef SOURCE_OUT = pin("source", "out");
    private static final PinRef SINK_IN = pin("sink", "in0");

    private final Circuit circuit = Circuit.empty(new CircuitId("main"), "Main")
            .withComponent(gate("source"))
            .withComponent(gate("sink"))
            .withNet(net("n1", SOURCE_OUT, SINK_IN));

    @Test
    void editingLeavesTheOriginalUntouched() {
        Circuit edited = circuit.withComponent(gate("extra"));

        assertThat(circuit.components()).hasSize(2);
        assertThat(edited.components()).hasSize(3);
    }

    @Test
    void copiesTheMapsItReceives() {
        var components = new LinkedHashMap<ComponentId, ComponentInstance>();
        Circuit empty = new Circuit(new CircuitId("c"), "C", components, Map.of());

        components.put(new ComponentId("late"), gate("late"));

        assertThat(empty.components()).isEmpty();
        assertThatThrownBy(() -> empty.components().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void keepsInsertionOrder() {
        assertThat(circuit.withComponent(gate("a")).components().keySet())
                .extracting(ComponentId::value)
                .containsExactly("source", "sink", "a");
    }

    @Test
    void rejectsDuplicateIds() {
        assertThatIllegalArgumentException().isThrownBy(() -> circuit.withComponent(gate("sink")));
        assertThatIllegalArgumentException().isThrownBy(() -> circuit.withNet(net("n1", pin("sink", "in1"))));
    }

    @Test
    void rejectsAPinInTwoNets() {
        assertThatIllegalArgumentException().isThrownBy(() -> circuit.withNet(net("n2", SINK_IN)));
    }

    @Test
    void rejectsAPinOfAnUnknownComponent() {
        assertThatIllegalArgumentException().isThrownBy(() -> circuit.withNet(net("n2", pin("ghost", "out"))));
    }

    @Test
    void removingAComponentRemovesItsPins() {
        Circuit edited = circuit.withoutComponent(new ComponentId("source"));

        assertThat(edited.nets().get(new NetId("n1")).pins()).containsExactly(SINK_IN);
    }

    @Test
    void removingAComponentDropsEmptyNets() {
        Circuit edited = circuit
                .withoutComponent(new ComponentId("source"))
                .withoutComponent(new ComponentId("sink"));

        assertThat(edited.nets()).isEmpty();
    }

    @Test
    void replacesAndRemovesNets() {
        Circuit edited = circuit.withReplacedNet(net("n1", SINK_IN));

        assertThat(edited.nets().get(new NetId("n1")).pins()).containsExactly(SINK_IN);
        assertThat(edited.withoutNet(new NetId("n1")).nets()).isEmpty();
    }

    private static ComponentInstance gate(String id) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin("gate.and"), Map.of());
    }

    private static PinRef pin(String component, String port) {
        return new PinRef(new ComponentId(component), port);
    }

    private static Net net(String id, PinRef... pins) {
        return new Net(new NetId(id), "", Set.of(pins));
    }
}
