package io.github.leosoaresa.elysium.model.circuit;

/** The value of a component parameter (ADR 0005). */
public sealed interface ParamValue {

    record IntValue(long value) implements ParamValue {
    }

    record BoolValue(boolean value) implements ParamValue {
    }

    /** One of the options a parameter offers, such as "rising" or "falling". */
    record ChoiceValue(String value) implements ParamValue {
        public ChoiceValue {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Blank choice");
            }
        }
    }

    static ParamValue of(long value) {
        return new IntValue(value);
    }

    static ParamValue of(boolean value) {
        return new BoolValue(value);
    }

    static ParamValue of(String choice) {
        return new ChoiceValue(choice);
    }
}
