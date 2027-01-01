package io.github.leosoaresa.elysium.model.edit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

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
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProjectEditorTest {

    private static final CircuitId TOP = new CircuitId("top");
    private static final CircuitId CHILD = new CircuitId("child");
    private static final NetId N1 = new NetId("n1");

    private final ProjectEditor editor = new ProjectEditor(ComponentCatalog.standard());

    private final Circuit child = Circuit.empty(CHILD, "Child")
            .withComponent(builtin("a", "pin.input"));

    private final Project project = Project.of(Circuit.empty(TOP, "Top")
                    .withComponent(builtin("g1", "gate.not"))
                    .withComponent(new ComponentInstance(new ComponentId("u1"), "",
                            new ComponentRef.Subcircuit(CHILD), Map.of())))
            .withCircuit(child);

    @Test
    void connectsExistingPorts() {
        Project edited = editor.connect(project, TOP, net(pin("g1", "out"), pin("u1", "a")));

        assertThat(edited.circuits().get(TOP).nets()).containsOnlyKeys(N1);
    }

    @Test
    void rejectsUnknownPorts() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> editor.connect(project, TOP, net(pin("g1", "in5"))));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> editor.connect(project, TOP, net(pin("u1", "b"))));
    }

    @Test
    void keepsAPinLeftDanglingByASubcircuitChange() {
        Project connected = editor.connect(project, TOP, net(pin("u1", "a")));
        Project changed = connected.withReplacedCircuit(child.withoutComponent(new ComponentId("a")));

        Project edited = editor.connect(changed, TOP, net(pin("u1", "a"), pin("g1", "out")));

        assertThat(edited.circuits().get(TOP).nets().get(N1).pins()).hasSize(2);
    }

    private static ComponentInstance builtin(String id, String type) {
        return new ComponentInstance(new ComponentId(id), "", new ComponentRef.Builtin(type), Map.of());
    }

    private static PinRef pin(String component, String port) {
        return new PinRef(new ComponentId(component), port);
    }

    private static Net net(PinRef... pins) {
        return new Net(N1, "", Set.of(pins));
    }
}
