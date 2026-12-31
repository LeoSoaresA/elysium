package io.github.leosoaresa.elysium.model.value;

/** The four states a single bit can take. */
public enum LogicValue {
    ZERO('0'),
    ONE('1'),
    /** Unknown or conflicting. */
    X('X'),
    /** High impedance: nothing is driving the line. */
    Z('Z');

    private final char symbol;

    LogicValue(char symbol) {
        this.symbol = symbol;
    }

    public char symbol() {
        return symbol;
    }

    public static LogicValue fromSymbol(char symbol) {
        return switch (symbol) {
            case '0' -> ZERO;
            case '1' -> ONE;
            case 'x', 'X' -> X;
            case 'z', 'Z' -> Z;
            default -> throw new IllegalArgumentException("Not a logic value: " + symbol);
        };
    }
}
