package io.github.leosoaresa.elysium.model.circuit;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class IdsTest {

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "cpu/alu"})
    void rejectsInvalidIds(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new ComponentId(value));
    }

    @Test
    void rejectsNetWithoutPins() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Net(new NetId("n1"), "", Set.of()));
    }
}
