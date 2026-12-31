package io.github.leosoaresa.elysium.model.value;

import java.util.Objects;

/**
 * An immutable bus value of 1 to 64 bits; bit 0 is the least significant.
 *
 * <p>Each bit is encoded by one bit of each mask (see ADR 0002), as (unknown, value):
 * (0,0) is 0, (0,1) is 1, (1,0) is Z and (1,1) is X. Bits above the width are discarded,
 * so two equal signals always have equal masks.
 */
public record Signal(int width, long valueBits, long unknownBits) {

    public static final int MAX_WIDTH = 64;

    public Signal {
        if (width < 1 || width > MAX_WIDTH) {
            throw new IllegalArgumentException("Width must be between 1 and 64: " + width);
        }
        valueBits &= mask(width);
        unknownBits &= mask(width);
    }

    /** A fully known signal. Bits of {@code value} above the width are discarded. */
    public static Signal of(int width, long value) {
        return new Signal(width, value, 0);
    }

    /** A signal with every bit set to the same state. */
    public static Signal filled(int width, LogicValue state) {
        long ones = -1L;
        return switch (state) {
            case ZERO -> new Signal(width, 0, 0);
            case ONE -> new Signal(width, ones, 0);
            case Z -> new Signal(width, 0, ones);
            case X -> new Signal(width, ones, ones);
        };
    }

    /** Parses a binary literal, most significant bit first, such as {@code "10XZ"} or {@code "1010_0001"}. */
    public static Signal parse(String text) {
        String bits = text.replace("_", "");
        if (bits.isEmpty() || bits.length() > MAX_WIDTH) {
            throw new IllegalArgumentException("Expected 1 to 64 bits: " + text);
        }
        long value = 0;
        long unknown = 0;
        for (char symbol : bits.toCharArray()) {
            LogicValue state = LogicValue.fromSymbol(symbol);
            value <<= 1;
            unknown <<= 1;
            if (state == LogicValue.ONE || state == LogicValue.X) {
                value |= 1;
            }
            if (state == LogicValue.X || state == LogicValue.Z) {
                unknown |= 1;
            }
        }
        return new Signal(bits.length(), value, unknown);
    }

    public LogicValue bit(int index) {
        Objects.checkIndex(index, width);
        boolean value = ((valueBits >>> index) & 1) != 0;
        boolean unknown = ((unknownBits >>> index) & 1) != 0;
        if (unknown) {
            return value ? LogicValue.X : LogicValue.Z;
        }
        return value ? LogicValue.ONE : LogicValue.ZERO;
    }

    public boolean isFullyKnown() {
        return unknownBits == 0;
    }

    public boolean isHighImpedance() {
        return unknownBits == mask(width) && valueBits == 0;
    }

    /** Combines two drivers of the same net: Z yields, equal bits stay, anything else is X. */
    public Signal resolve(Signal other) {
        if (other.width != width) {
            throw new IllegalArgumentException("Width mismatch: " + width + " and " + other.width);
        }
        long thisZ = unknownBits & ~valueBits;
        long otherZ = other.unknownBits & ~other.valueBits;
        long same = ~((valueBits ^ other.valueBits) | (unknownBits ^ other.unknownBits));
        long conflict = ~thisZ & ~otherZ & ~same;

        // Take the other driver where this one is Z, then force conflicts to X.
        long value = (thisZ & other.valueBits) | (~thisZ & valueBits) | conflict;
        long unknown = (thisZ & other.unknownBits) | (~thisZ & unknownBits) | conflict;
        return new Signal(width, value, unknown);
    }

    public String toBinaryString() {
        StringBuilder text = new StringBuilder(width);
        for (int i = width - 1; i >= 0; i--) {
            text.append(bit(i).symbol());
        }
        return text.toString();
    }

    /** One digit per 4-bit group; a group that is not fully known shows Z (all Z) or X. */
    public String toHexString() {
        StringBuilder text = new StringBuilder();
        for (int shift = ((width - 1) / 4) * 4; shift >= 0; shift -= 4) {
            long group = (0xFL << shift) & mask(width);
            if ((unknownBits & group) == 0) {
                int digit = (int) ((valueBits & group) >>> shift);
                text.append(Character.toUpperCase(Character.forDigit(digit, 16)));
            } else if ((unknownBits & group) == group && (valueBits & group) == 0) {
                text.append('Z');
            } else {
                text.append('X');
            }
        }
        return text.toString();
    }

    public String toUnsignedDecimalString() {
        return isFullyKnown() ? Long.toUnsignedString(valueBits) : unknownSymbol();
    }

    /** Two's complement over the signal width. */
    public String toSignedDecimalString() {
        if (!isFullyKnown()) {
            return unknownSymbol();
        }
        int unused = MAX_WIDTH - width;
        return Long.toString((valueBits << unused) >> unused);
    }

    @Override
    public String toString() {
        return toBinaryString();
    }

    private String unknownSymbol() {
        return isHighImpedance() ? "Z" : "X";
    }

    private static long mask(int width) {
        return width == MAX_WIDTH ? -1L : (1L << width) - 1;
    }
}
