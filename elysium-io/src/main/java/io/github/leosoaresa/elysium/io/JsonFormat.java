package io.github.leosoaresa.elysium.io;

import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.core.util.Separators;
import tools.jackson.databind.ObjectWriter;
import tools.jackson.databind.json.JsonMapper;
import java.util.Arrays;

/** Deterministic JSON: the same bytes on every operating system. */
final class JsonFormat {

    private static final ObjectWriter WRITER = writer();

    private JsonFormat() {
    }

    static byte[] toBytes(Object dto) {
        byte[] json = WRITER.writeValueAsBytes(dto);
        byte[] withNewline = Arrays.copyOf(json, json.length + 1);
        withNewline[json.length] = '\n';
        return withNewline;
    }

    private static ObjectWriter writer() {
        var indenter = new DefaultIndenter("  ", "\n");
        var separators = Separators.createDefaultInstance()
                .withObjectNameValueSpacing(Separators.Spacing.AFTER)
                .withObjectEmptySeparator("")
                .withArrayEmptySeparator("");
        var printer = new DefaultPrettyPrinter()
                .withSeparators(separators)
                .withObjectIndenter(indenter)
                .withArrayIndenter(indenter);
        // Records are written in the order of their components.
        return JsonMapper.builder()
                .build()
                .writer()
                .with(printer);
    }
}
