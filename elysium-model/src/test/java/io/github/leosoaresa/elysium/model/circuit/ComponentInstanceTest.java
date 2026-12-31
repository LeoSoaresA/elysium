package io.github.leosoaresa.elysium.model.circuit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ComponentInstanceTest {

    @Test
    void holdsTypedParametersSortedByName() {
        ComponentInstance register = instance(Map.of(
                "width", ParamValue.of(8), "enable", ParamValue.of(true), "edge", ParamValue.of("rising")));

        assertThat(register.params().keySet()).containsExactly("edge", "enable", "width");
        assertThat(register.params()).containsEntry("width", new ParamValue.IntValue(8));
    }

    @Test
    void copiesTheParameters() {
        var params = new HashMap<String, ParamValue>();
        ComponentInstance instance = instance(params);

        params.put("width", ParamValue.of(8));

        assertThat(instance.params()).isEmpty();
        assertThatThrownBy(() -> instance.params().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsMissingValues() {
        var params = new HashMap<String, ParamValue>();
        params.put("width", null);

        assertThatThrownBy(() -> instance(params)).isInstanceOf(NullPointerException.class);
        assertThatIllegalArgumentException().isThrownBy(() -> ParamValue.of(" "));
    }

    private static ComponentInstance instance(Map<String, ParamValue> params) {
        return new ComponentInstance(new ComponentId("u1"), "",
                new ComponentRef.Builtin("seq.register"), params);
    }
}
