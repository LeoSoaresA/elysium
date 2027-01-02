package io.github.leosoaresa.elysium.model.layout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CircuitLayoutTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 90, 180, 270})
    void acceptsRightAngles(int degrees) {
        assertThat(Rotation.fromDegrees(degrees).degrees()).isEqualTo(degrees);
    }

    @ParameterizedTest
    @ValueSource(ints = {-90, 45, 360})
    void rejectsOtherAngles(int degrees) {
        assertThatIllegalArgumentException().isThrownBy(() -> Rotation.fromDegrees(degrees));
    }

    @Test
    void rejectsABlankAnnotation() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Annotation(" ", 0, 0));
    }

    @Test
    void copiesItsCollectionsKeepingOrder() {
        var placements = new LinkedHashMap<ComponentId, ComponentPlacement>();
        List.of("z", "a", "m").forEach(id -> placements.put(new ComponentId(id), ComponentPlacement.at(0, 0)));
        var annotations = new ArrayList<>(List.of(new Annotation("one", 0, 0), new Annotation("two", 0, 1)));

        var layout = new CircuitLayout(placements, annotations);
        placements.clear();
        annotations.clear();

        assertThat(layout.placements().keySet()).extracting(ComponentId::value).containsExactly("z", "a", "m");
        assertThat(layout.annotations()).extracting(Annotation::text).containsExactly("one", "two");
        assertThatThrownBy(() -> layout.placements().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void movingAComponentGivesANewLayout() {
        var id = new ComponentId("g");
        var layout = new CircuitLayout(Map.of(id, ComponentPlacement.at(1, 1)), List.of());

        var moved = layout.withPlacement(id, ComponentPlacement.at(5, 1));

        assertThat(layout.placements().get(id).x()).isEqualTo(1);
        assertThat(moved.placements().get(id).x()).isEqualTo(5);
    }
}
