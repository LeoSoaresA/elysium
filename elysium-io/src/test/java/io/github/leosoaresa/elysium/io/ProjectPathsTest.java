package io.github.leosoaresa.elysium.io;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ProjectPathsTest {

    @ParameterizedTest
    @CsvSource({
        "ALU, alu",
        "Somador Básico, somador-basico",
        "a:b*c?, a-b-c-",
        "..x, --x",
        "'end. ', end--",
        "con, circuit-con",
        "PRN, circuit-prn",
        "com1, circuit-com1",
        "lpt9, circuit-lpt9",
        "console, console"
    })
    void buildsSlugsThatWindowsAccepts(String id, String slug) {
        assertThat(ProjectPaths.slug(id)).isEqualTo(slug);
    }

    @Test
    void limitsTheLengthOfASlug() {
        assertThat(ProjectPaths.slug("a".repeat(200))).hasSize(64);
    }

    @Test
    void numbersATakenName() {
        var taken = Set.of("circuits/alu.json", "circuits/alu-2.json");

        assertThat(ProjectPaths.newFile("ALU", taken)).isEqualTo("circuits/alu-3.json");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "../a.json", "circuits/../a.json", "circuits/./a.json", "/a.json", "circuits//a.json",
        "circuits\\a.json", "c:/a.json", "a.txt", "elysium.json", "dir./a.json", "dir /a.json",
        ".json", "circuits/.json", "circuits/ .json", "a*.json", "a?.json", "a\".json", "a<.json", "a>.json",
        "a|.json", "a\0.json", "a\t.json", "con.json", "circuits/nul.json", "aux/a.json", "COM1.v2.json",
        "lpt\u00B9.json", "con .json"
    })
    void rejectsUnsafePaths(String file) {
        assertThatIllegalArgumentException().isThrownBy(() -> ProjectPaths.requireValid(file));
    }

    @Test
    void rejectsANullCircuitId() {
        var files = new HashMap<CircuitId, String>();
        files.put(null, "a.json");

        assertThatThrownBy(() -> new ProjectLocation(Path.of("p"), files)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void namesACircuitWhoseIdLeavesNothingBehind() {
        assertThat(ProjectPaths.slug("\u0301")).isEqualTo("circuit-");
    }

    @Test
    void keepsItsOwnCopyOfTheFiles() {
        var files = new HashMap<CircuitId, String>();
        var location = new ProjectLocation(Path.of("p"), files);

        files.put(new CircuitId("a"), "a.json");

        assertThat(location.files()).isEmpty();
        assertThatThrownBy(() -> location.files().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsTwoCircuitsInOneFileIgnoringCase() {
        var files = Map.of(new CircuitId("a"), "circuits/a.json", new CircuitId("b"), "circuits/A.json");

        assertThatIllegalArgumentException().isThrownBy(() -> new ProjectLocation(Path.of("p"), files));
    }
}
