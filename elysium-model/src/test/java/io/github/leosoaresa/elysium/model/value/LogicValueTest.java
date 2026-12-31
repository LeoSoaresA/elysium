package io.github.leosoaresa.elysium.model.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class LogicValueTest {

    @Test
    void symbolRoundTrips() {
        for (LogicValue state : LogicValue.values()) {
            assertThat(LogicValue.fromSymbol(state.symbol())).isEqualTo(state);
        }
    }

    @Test
    void rejectsUnknownSymbol() {
        assertThatIllegalArgumentException().isThrownBy(() -> LogicValue.fromSymbol('2'));
    }
}
