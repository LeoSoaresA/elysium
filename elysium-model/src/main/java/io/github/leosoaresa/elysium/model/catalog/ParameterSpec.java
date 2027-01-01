package io.github.leosoaresa.elysium.model.catalog;

import io.github.leosoaresa.elysium.model.circuit.ParamValue;
import java.util.List;

/** What a parameter accepts and its default. The property inspector is built from this. */
public sealed interface ParameterSpec {

    ParamValue defaultValue();

    boolean accepts(ParamValue value);

    record IntSpec(long initial, long min, long max) implements ParameterSpec {
        public IntSpec {
            if (initial < min || initial > max) {
                throw new IllegalArgumentException("Default out of range: " + initial);
            }
        }

        @Override
        public ParamValue defaultValue() {
            return ParamValue.of(initial);
        }

        @Override
        public boolean accepts(ParamValue value) {
            return value instanceof ParamValue.IntValue(long number) && number >= min && number <= max;
        }
    }

    record BoolSpec(boolean initial) implements ParameterSpec {
        @Override
        public ParamValue defaultValue() {
            return ParamValue.of(initial);
        }

        @Override
        public boolean accepts(ParamValue value) {
            return value instanceof ParamValue.BoolValue;
        }
    }

    record ChoiceSpec(String initial, List<String> options) implements ParameterSpec {
        public ChoiceSpec {
            options = List.copyOf(options);
            if (options.stream().anyMatch(String::isBlank)
                    || options.stream().distinct().count() != options.size()) {
                throw new IllegalArgumentException("Blank or repeated option: " + options);
            }
            if (!options.contains(initial)) {
                throw new IllegalArgumentException("Default is not an option: " + initial);
            }
        }

        @Override
        public ParamValue defaultValue() {
            return ParamValue.of(initial);
        }

        @Override
        public boolean accepts(ParamValue value) {
            return value instanceof ParamValue.ChoiceValue(String choice) && options.contains(choice);
        }
    }
}
