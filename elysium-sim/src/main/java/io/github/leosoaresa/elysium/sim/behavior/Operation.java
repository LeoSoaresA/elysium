package io.github.leosoaresa.elysium.sim.behavior;

import io.github.leosoaresa.elysium.model.value.LogicValue;
import io.github.leosoaresa.elysium.model.value.Signal;

/**
 * The three basic operations in four-state logic. Z is read as X. A 0 decides an AND and a 1
 * decides an OR even when the other side is unknown.
 */
enum Operation {
    AND, OR, XOR;

    /** Combines two buses of the same width, bit by bit. */
    Signal combine(Signal a, Signal b) {
        long ones;
        long zeros;
        switch (this) {
            case AND -> {
                ones = ones(a) & ones(b);
                zeros = zeros(a) | zeros(b);
            }
            case OR -> {
                ones = ones(a) | ones(b);
                zeros = zeros(a) & zeros(b);
            }
            default -> {
                long known = ~a.unknownBits() & ~b.unknownBits();
                ones = known & (a.valueBits() ^ b.valueBits());
                zeros = known & ~(a.valueBits() ^ b.valueBits());
            }
        }
        return of(a.width(), ones, zeros);
    }

    /** Combines all the bits of one bus into a single bit. */
    Signal reduce(Signal bus) {
        Signal result = identity(1);
        for (int i = 0; i < bus.width(); i++) {
            result = combine(result, Signal.filled(1, bus.bit(i)));
        }
        return result;
    }

    /** The value that leaves any operand unchanged, except that Z becomes X. */
    Signal identity(int width) {
        return Signal.filled(width, this == AND ? LogicValue.ONE : LogicValue.ZERO);
    }

    static Signal not(Signal a) {
        return of(a.width(), zeros(a), ones(a));
    }

    private static long ones(Signal a) {
        return ~a.unknownBits() & a.valueBits();
    }

    private static long zeros(Signal a) {
        return ~a.unknownBits() & ~a.valueBits();
    }

    /** Bits that are neither known ones nor known zeros are X. */
    private static Signal of(int width, long ones, long zeros) {
        long unknown = ~(ones | zeros);
        return new Signal(width, ones | unknown, unknown);
    }
}
