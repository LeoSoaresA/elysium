package io.github.leosoaresa.elysium.model.circuit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ProjectTest {

    @Test
    void rejectsACircuitThatContainsItself() {
        assertThatIllegalArgumentException().isThrownBy(() -> Project.of(circuit("a", "a")));
    }

    @Test
    void rejectsIndirectRecursion() {
        Project project = Project.of(circuit("a", "b")).withCircuit(circuit("b", "c"));

        assertThatIllegalArgumentException().isThrownBy(() -> project.withCircuit(circuit("c", "a")));
    }

    @Test
    void allowsSharingASubcircuit() {
        Project project = Project.of(circuit("top", "left", "right"))
                .withCircuit(circuit("left", "shared"))
                .withCircuit(circuit("right", "shared"))
                .withCircuit(circuit("shared"));

        assertThat(project.circuits()).hasSize(4);
    }

    @Test
    void allowsAMissingSubcircuit() {
        assertThat(Project.of(circuit("top", "missing")).circuits()).hasSize(1);
    }

    @Test
    void rejectsDuplicateAndUnknownCircuits() {
        Project project = Project.of(circuit("top"));

        assertThatIllegalArgumentException().isThrownBy(() -> project.withCircuit(circuit("top")));
        assertThatIllegalArgumentException().isThrownBy(() -> project.withReplacedCircuit(circuit("other")));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Project(Map.of(), new CircuitId("top")));
    }

    /** A circuit with one instance of each child. */
    private static Circuit circuit(String id, String... children) {
        Circuit circuit = Circuit.empty(new CircuitId(id), id);
        for (String child : children) {
            circuit = circuit.withComponent(new ComponentInstance(new ComponentId(child), "",
                    new ComponentRef.Subcircuit(new CircuitId(child)), Map.of()));
        }
        return circuit;
    }
}
