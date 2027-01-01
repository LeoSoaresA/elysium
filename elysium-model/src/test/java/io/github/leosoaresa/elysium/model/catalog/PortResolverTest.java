package io.github.leosoaresa.elysium.model.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import io.github.leosoaresa.elysium.model.circuit.ComponentInstance;
import io.github.leosoaresa.elysium.model.circuit.ComponentRef;
import io.github.leosoaresa.elysium.model.circuit.ParamValue;
import io.github.leosoaresa.elysium.model.circuit.Project;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PortResolverTest {

    private final Circuit child = Circuit.empty(new CircuitId("child"), "Child")
            .withComponent(builtin("sum", "pin.output", Map.of("width", ParamValue.of(8))))
            .withComponent(builtin("g1", "gate.and", Map.of()))
            .withComponent(builtin("a", "pin.input", Map.of()));

    private final PortResolver ports =
            new PortResolver(ComponentCatalog.standard(), Project.of(child));

    @Test
    void derivesSubcircuitPortsFromItsPinsInOrder() {
        assertThat(ports.portsOf(subcircuit("child"))).hasValueSatisfying(specs -> assertThat(specs)
                .containsExactly(PortSpec.out("sum", 8), PortSpec.in("a", 1)));
    }

    @Test
    void hasNoPortsForAMissingSubcircuit() {
        assertThat(ports.portsOf(subcircuit("ghost"))).isEmpty();
    }

    private static ComponentInstance builtin(String id, String type, Map<String, ParamValue> params) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin(type), params);
    }

    private static ComponentInstance subcircuit(String circuit) {
        return new ComponentInstance(new ComponentId("u1"), "",
                new ComponentRef.Subcircuit(new CircuitId(circuit)), Map.of());
    }
}
