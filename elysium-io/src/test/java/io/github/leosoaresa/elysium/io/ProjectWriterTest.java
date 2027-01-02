package io.github.leosoaresa.elysium.io;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.leosoaresa.elysium.model.circuit.Circuit;
import io.github.leosoaresa.elysium.model.circuit.CircuitId;
import io.github.leosoaresa.elysium.model.circuit.ComponentId;
import io.github.leosoaresa.elysium.model.circuit.ComponentInstance;
import io.github.leosoaresa.elysium.model.circuit.ComponentRef;
import io.github.leosoaresa.elysium.model.circuit.Net;
import io.github.leosoaresa.elysium.model.circuit.NetId;
import io.github.leosoaresa.elysium.model.circuit.ParamValue;
import io.github.leosoaresa.elysium.model.circuit.PinRef;
import io.github.leosoaresa.elysium.model.circuit.Project;
import io.github.leosoaresa.elysium.model.layout.Annotation;
import io.github.leosoaresa.elysium.model.layout.CircuitLayout;
import io.github.leosoaresa.elysium.model.layout.ComponentPlacement;
import io.github.leosoaresa.elysium.model.layout.ProjectDocument;
import io.github.leosoaresa.elysium.model.layout.Rotation;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProjectWriterTest {

    @TempDir
    Path folder;

    private final ProjectWriter writer = new ProjectWriter();

    @Test
    void writesTheFormatOfTheAdr() throws IOException {
        writer.saveNew(sample(), folder);

        assertThat(read("elysium.json")).isEqualTo("""
                {
                  "formatVersion": 1,
                  "top": "main",
                  "circuits": [
                    "circuits/main.json"
                  ]
                }
                """);
        assertThat(read("circuits/main.json")).isEqualTo("""
                {
                  "formatVersion": 1,
                  "id": "main",
                  "name": "Somador básico",
                  "components": [
                    {
                      "id": "a",
                      "type": "pin.input"
                    },
                    {
                      "id": "a-1",
                      "label": "B",
                      "type": "pin.input"
                    },
                    {
                      "id": "g",
                      "type": "gate.and",
                      "params": {
                        "delay": 1,
                        "inputs": 2
                      }
                    },
                    {
                      "id": "u",
                      "circuit": "half-adder"
                    }
                  ],
                  "nets": [
                    {
                      "id": "n1",
                      "name": "carry",
                      "pins": [
                        "a/out",
                        "a-1/out",
                        "g/in0"
                      ]
                    }
                  ],
                  "layout": {
                    "components": [
                      {
                        "id": "a",
                        "x": 0,
                        "y": 0
                      },
                      {
                        "id": "g",
                        "x": 8,
                        "y": -2,
                        "rotation": 90,
                        "mirrored": true
                      }
                    ],
                    "annotations": [
                      {
                        "text": "S = A ⊕ B",
                        "x": 1,
                        "y": 5
                      }
                    ]
                  }
                }
                """);
    }

    @Test
    void writesEmptyListsAndOmitsWhatIsEmpty() throws IOException {
        var empty = Circuit.empty(new CircuitId("e"), "");

        writer.saveNew(ProjectDocument.of(Project.of(empty)), folder);

        assertThat(read("circuits/e.json")).isEqualTo("""
                {
                  "formatVersion": 1,
                  "id": "e",
                  "components": [],
                  "nets": []
                }
                """);
    }

    @Test
    void refusesAFolderThatAlreadyHoldsAProject() throws IOException {
        writer.saveNew(sample(), folder);

        assertThatThrownBy(() -> writer.saveNew(sample(), folder)).isInstanceOf(FileAlreadyExistsException.class);
    }

    @Test
    void seesABrokenLinkAsAnExistingManifest() {
        assumeLink(folder.resolve("elysium.json"), folder.resolve("nowhere"));

        assertThatThrownBy(() -> writer.saveNew(sample(), folder)).isInstanceOf(FileAlreadyExistsException.class);
        assertThat(folder.resolve("circuits")).doesNotExist();
    }

    /** Windows only allows links in developer mode; the CI runs these tests on Linux. */
    private static void assumeLink(Path link, Path target) {
        try {
            Files.createSymbolicLink(link, target);
        } catch (IOException | UnsupportedOperationException e) {
            Assumptions.abort("Symbolic links are not available: " + e.getMessage());
        }
    }

    @Test
    void writesNothingWhenOneTargetIsBlocked() throws IOException {
        var other = Circuit.empty(new CircuitId("other"), "Other");
        var both = ProjectDocument.of(sample().project().withCircuit(other));
        var location = new ProjectLocation(folder, Map.of(
                new CircuitId("main"), "top.json", new CircuitId("other"), "sub/other.json"));
        Files.writeString(folder.resolve("sub"), "a file where a folder should be");

        assertThatThrownBy(() -> writer.save(both, location)).isInstanceOf(IOException.class);
        assertThat(folder.resolve("top.json")).doesNotExist();
    }

    @Test
    void neverOverwritesAFileOfSomeoneElse() throws IOException {
        Files.createDirectories(folder.resolve("circuits"));
        Files.writeString(folder.resolve("circuits/MAIN.json"), "mine");

        var location = writer.saveNew(sample(), folder);

        assertThat(location.files()).containsEntry(new CircuitId("main"), "circuits/main-2.json");
        assertThat(read("circuits/MAIN.json")).isEqualTo("mine");
    }

    @Test
    void reusesFilesAndNeverDeletesThem() throws IOException {
        var other = Circuit.empty(new CircuitId("other"), "Other");
        var both = ProjectDocument.of(sample().project().withCircuit(other));
        var location = new ProjectLocation(folder, Map.of(new CircuitId("main"), "top.json"));

        location = writer.save(both, location);
        var after = writer.save(sample(), location);

        assertThat(folder.resolve("top.json")).exists();
        assertThat(folder.resolve("circuits/other.json")).exists();
        assertThat(read("elysium.json")).doesNotContain("other");
        assertThat(after.files()).containsEntry(new CircuitId("other"), "circuits/other.json");
    }

    private String read(String file) throws IOException {
        return Files.readString(folder.resolve(file), StandardCharsets.UTF_8);
    }

    /** Components "a" and "a-1" sort differently as pairs and as joined strings. */
    private static ProjectDocument sample() {
        var and = new LinkedHashMap<String, ParamValue>();
        and.put("inputs", ParamValue.of(2));
        and.put("delay", ParamValue.of(1));
        var circuit = Circuit.empty(new CircuitId("main"), "Somador básico")
                .withComponent(builtin("a", "", "pin.input", Map.of()))
                .withComponent(builtin("a-1", "B", "pin.input", Map.of()))
                .withComponent(builtin("g", "", "gate.and", and))
                .withComponent(new ComponentInstance(new ComponentId("u"), "",
                        new ComponentRef.Subcircuit(new CircuitId("half-adder")), Map.of()))
                .withNet(new Net(new NetId("n1"), "carry",
                        new LinkedHashSet<>(List.of(pin("g", "in0"), pin("a-1", "out"), pin("a", "out")))));
        var placements = new LinkedHashMap<ComponentId, ComponentPlacement>();
        placements.put(new ComponentId("g"), new ComponentPlacement(8, -2, Rotation.R90, true));
        placements.put(new ComponentId("a"), ComponentPlacement.at(0, 0));
        var layout = new CircuitLayout(placements, List.of(new Annotation("S = A ⊕ B", 1, 5)));
        return ProjectDocument.of(Project.of(circuit)).withLayout(circuit.id(), layout);
    }

    private static ComponentInstance builtin(String id, String label, String type,
            Map<String, ParamValue> params) {
        return new ComponentInstance(new ComponentId(id), label, new ComponentRef.Builtin(type), params);
    }

    private static PinRef pin(String component, String port) {
        return new PinRef(new ComponentId(component), port);
    }
}
