package io.github.leosoaresa.elysium.model.layout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import io.github.leosoaresa.elysium.model.circuit.ComponentInstance;
import io.github.leosoaresa.elysium.model.circuit.ComponentRef;
import io.github.leosoaresa.elysium.model.circuit.Project;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProjectDocumentTest {

    private static final CircuitId TOP = new CircuitId("top");
    private static final ComponentId G1 = new ComponentId("g1");
    private static final ComponentId G2 = new ComponentId("g2");

    private final Circuit top = Circuit.empty(TOP, "Top").withComponent(gate(G1)).withComponent(gate(G2));
    private final Project project = Project.of(top);

    private final CircuitLayout layout = new CircuitLayout(
            Map.of(G1, ComponentPlacement.at(0, 0), G2, ComponentPlacement.at(4, 0)),
            List.of(new Annotation("note", 0, 5)));

    private final ProjectDocument document = ProjectDocument.of(project).withLayout(TOP, layout);

    @Test
    void movingAComponentLeavesTheProjectUntouched() {
        var moved = document.withLayout(TOP, layout.withPlacement(G1, ComponentPlacement.at(9, 9)));

        assertThat(moved.project()).isSameAs(project);
        assertThat(moved).isNotEqualTo(document);
    }

    @Test
    void allowsComponentsWithoutPlacement() {
        var partial = new CircuitLayout(Map.of(G1, ComponentPlacement.at(0, 0)), List.of());

        assertThat(document.withLayout(TOP, partial).layoutOf(TOP).placements()).containsOnlyKeys(G1);
    }

    @Test
    void rejectsLayoutOfSomethingThatDoesNotExist() {
        var ghost = new CircuitLayout(Map.of(new ComponentId("ghost"), ComponentPlacement.at(0, 0)), List.of());

        assertThatIllegalArgumentException().isThrownBy(() -> document.withLayout(TOP, ghost));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> document.withLayout(new CircuitId("ghost"), layout));
        assertThatIllegalArgumentException().isThrownBy(() -> document.layoutOf(new CircuitId("ghost")));
    }

    @Test
    void doesNotKeepEmptyLayouts() {
        var cleared = document.withLayout(TOP, CircuitLayout.EMPTY);

        assertThat(cleared).isEqualTo(ProjectDocument.of(project));
        assertThat(cleared.layoutOf(TOP)).isEqualTo(CircuitLayout.EMPTY);
    }

    @Test
    void removingAComponentDiscardsItsPlacement() {
        var edited = document.withProject(project.withReplacedCircuit(top.withoutComponent(G1)));

        assertThat(edited.layoutOf(TOP).placements()).containsOnlyKeys(G2);
        assertThat(edited.layoutOf(TOP).annotations()).hasSize(1);
    }

    @Test
    void removingACircuitDiscardsItsLayout() {
        var other = Circuit.empty(new CircuitId("other"), "Other");

        var edited = document.withProject(Project.of(other));

        assertThat(edited.layouts()).isEmpty();
    }

    private static ComponentInstance gate(ComponentId id) {
        return new ComponentInstance(id, "", new ComponentRef.Builtin("gate.not"), Map.of());
    }
}
