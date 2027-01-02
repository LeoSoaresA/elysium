package io.github.leosoaresa.elysium.model.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.leosoaresa.elysium.model.circuit.ParamValue;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ComponentCatalogTest {

    private final ComponentCatalog catalog = ComponentCatalog.standard();

    @Test
    void gateHasTwoOneBitInputsByDefault() {
        assertThat(catalog.require("gate.and").ports(Map.of()))
                .containsExactly(PortSpec.in("in0", 1), PortSpec.in("in1", 1), PortSpec.out("out", 1));
    }

    @Test
    void parametersShapeThePorts() {
        var params = Map.of("inputs", ParamValue.of(3), "width", ParamValue.of(8));

        assertThat(catalog.require("gate.or").ports(params))
                .containsExactly(PortSpec.in("in0", 8), PortSpec.in("in1", 8), PortSpec.in("in2", 8),
                        PortSpec.out("out", 8));
    }

    @Test
    void reductionGateTurnsABusIntoOneBit() {
        assertThat(catalog.require("reduce.nor").ports(Map.of("width", ParamValue.of(32))))
                .containsExactly(PortSpec.in("in", 32), PortSpec.out("out", 1));
    }

    @Test
    void listsParametersInInspectorOrder() {
        assertThat(catalog.require("gate.and").parameters().keySet())
                .containsExactly("inputs", "width", "delay");
    }

    @ParameterizedTest
    @CsvSource({"gate.and,inputs,1", "gate.and,width,65", "gate.and,delay,-1", "gate.and,widht,8",
        "reduce.or,width,1"})
    void rejectsBadParameters(String type, String name, long value) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> catalog.require(type).ports(Map.of(name, ParamValue.of(value))));
    }

    @Test
    void rejectsAValueOfTheWrongKind() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> catalog.require("gate.and").ports(Map.of("width", ParamValue.of(true))));
    }

    @Test
    void booleanParameterCanAddAPort() {
        var register = new ComponentType("test.register",
                Map.of("enable", new ParameterSpec.BoolSpec(false)),
                p -> p.boolValue("enable")
                        ? List.of(PortSpec.in("d", 1), PortSpec.in("en", 1))
                        : List.of(PortSpec.in("d", 1)));

        assertThat(register.ports(Map.of())).extracting(PortSpec::id).containsExactly("d");
        assertThat(register.ports(Map.of("enable", ParamValue.of(true))))
                .extracting(PortSpec::id).containsExactly("d", "en");
    }

    @Test
    void choiceParameterAcceptsOnlyItsOptions() {
        var edge = new ParameterSpec.ChoiceSpec("rising", List.of("rising", "falling"));

        assertThat(edge.accepts(ParamValue.of("falling"))).isTrue();
        assertThat(edge.accepts(ParamValue.of("both"))).isFalse();
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ParameterSpec.ChoiceSpec("both", List.of("rising")));
    }

    @ParameterizedTest
    @CsvSource({"a,0", "a,65", "a/b,1", "' ',1"})
    void rejectsInvalidPortSpecs(String id, int width) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PortSpec(id, PortDirection.IN, width));
    }

    @Test
    void rejectsBlankOrRepeatedOptions() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ParameterSpec.ChoiceSpec("a", List.of("a", " ")));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ParameterSpec.ChoiceSpec("a", List.of("a", "a")));
    }

    @Test
    void effectiveParametersKeepTheDeclarationOrder() {
        var names = List.of("width", "inputs", "delay", "edge", "enable", "reset", "size", "mode");
        var specs = new LinkedHashMap<String, ParameterSpec>();
        names.forEach(name -> specs.put(name, new ParameterSpec.BoolSpec(false)));
        var type = new ComponentType("test.ordered", specs, p -> List.of());

        var effective = type.effectiveParameters(Map.of("size", ParamValue.of(true)));

        assertThat(effective.values().keySet()).containsExactlyElementsOf(names);
    }

    @Test
    void rejectsAMalformedTypeDefinition() {
        var spec = new ParameterSpec.BoolSpec(false);
        var nullSpec = new LinkedHashMap<String, ParameterSpec>();
        nullSpec.put("enable", null);
        var nullName = new LinkedHashMap<String, ParameterSpec>();
        nullName.put(null, spec);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ComponentType("a/b", Map.of(), p -> List.of()));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ComponentType("t", Map.of(" ", spec), p -> List.of()));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ComponentType("t", nullSpec, p -> List.of()));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ComponentType("t", nullName, p -> List.of()));
        assertThatThrownBy(() -> new ComponentType("t", Map.of(), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejectsUnknownAndDuplicateTypes() {
        var type = catalog.require("gate.and");

        assertThatIllegalArgumentException().isThrownBy(() -> catalog.require("gate.maybe"));
        assertThatIllegalArgumentException().isThrownBy(() -> new ComponentCatalog(List.of(type, type)));
    }
}
