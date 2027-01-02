package io.github.leosoaresa.elysium.io;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

/** The shape of the files. Component order here is the order of the keys in the JSON. */
final class Dto {

    static final int FORMAT_VERSION = 1;

    private Dto() {
    }

    record Manifest(int formatVersion, String top, List<String> circuits) {
    }

    record CircuitFile(
            int formatVersion,
            String id,
            @JsonInclude(JsonInclude.Include.NON_EMPTY) String name,
            List<Component> components,
            List<Net> nets,
            @JsonInclude(JsonInclude.Include.NON_NULL) Layout layout) {
    }

    record Component(
            String id,
            @JsonInclude(JsonInclude.Include.NON_EMPTY) String label,
            @JsonInclude(JsonInclude.Include.NON_NULL) String type,
            @JsonInclude(JsonInclude.Include.NON_NULL) String circuit,
            @JsonInclude(JsonInclude.Include.NON_EMPTY) Map<String, Object> params) {
    }

    record Net(String id, @JsonInclude(JsonInclude.Include.NON_EMPTY) String name, List<String> pins) {
    }

    record Layout(
            @JsonInclude(JsonInclude.Include.NON_EMPTY) List<Placement> components,
            @JsonInclude(JsonInclude.Include.NON_EMPTY) List<Note> annotations) {
    }

    record Placement(
            String id,
            int x,
            int y,
            @JsonInclude(JsonInclude.Include.NON_DEFAULT) int rotation,
            @JsonInclude(JsonInclude.Include.NON_DEFAULT) boolean mirrored) {
    }

    record Note(String text, int x, int y) {
    }
}
