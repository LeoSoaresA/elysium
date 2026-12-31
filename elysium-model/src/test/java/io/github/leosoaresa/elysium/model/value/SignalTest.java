package io.github.leosoaresa.elysium.model.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SignalTest {

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 65})
    void rejectsInvalidWidth(int width) {
        assertThatIllegalArgumentException().isThrownBy(() -> Signal.of(width, 0));
    }

    @Test
    void discardsBitsAboveTheWidth() {
        assertThat(Signal.of(4, 0x1F)).isEqualTo(Signal.of(4, 0xF));
    }

    @Test
    void parsesAndReadsBits() {
        Signal signal = Signal.parse("10_XZ");

        assertThat(signal.width()).isEqualTo(4);
        assertThat(signal.bit(3)).isEqualTo(LogicValue.ONE);
        assertThat(signal.bit(2)).isEqualTo(LogicValue.ZERO);
        assertThat(signal.bit(1)).isEqualTo(LogicValue.X);
        assertThat(signal.bit(0)).isEqualTo(LogicValue.Z);
        assertThat(signal.toBinaryString()).isEqualTo("10XZ");
        assertThatThrownBy(() -> signal.bit(4)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @ParameterizedTest
    @CsvSource({
        "0,0,0", "0,1,X", "0,X,X", "0,Z,0",
        "1,0,X", "1,1,1", "1,X,X", "1,Z,1",
        "X,0,X", "X,1,X", "X,X,X", "X,Z,X",
        "Z,0,0", "Z,1,1", "Z,X,X", "Z,Z,Z"
    })
    void resolvesTwoDrivers(String a, String b, String expected) {
        assertThat(Signal.parse(a).resolve(Signal.parse(b))).isEqualTo(Signal.parse(expected));
    }

    @Test
    void resolvesEachBitIndependently() {
        assertThat(Signal.parse("01ZZ").resolve(Signal.parse("ZZ10"))).isEqualTo(Signal.parse("0110"));
    }

    @Test
    void refusesToResolveDifferentWidths() {
        assertThatIllegalArgumentException().isThrownBy(() -> Signal.of(4, 0).resolve(Signal.of(8, 0)));
    }

    @Test
    void fillsEveryBit() {
        assertThat(Signal.filled(3, LogicValue.X).toBinaryString()).isEqualTo("XXX");
        assertThat(Signal.filled(3, LogicValue.Z).isHighImpedance()).isTrue();
        assertThat(Signal.filled(64, LogicValue.ONE)).isEqualTo(Signal.of(64, -1));
    }

    @ParameterizedTest
    @CsvSource({
        "1010_1111, AF",
        "1_0110, 16",
        "ZZZZ_0001, Z1",
        "0XZ1_0000, X0",
        "ZZ_0011, Z3"
    })
    void formatsHexadecimal(String bits, String expected) {
        assertThat(Signal.parse(bits).toHexString()).isEqualTo(expected);
    }

    @Test
    void formatsDecimalUnsignedAndSigned() {
        assertThat(Signal.of(8, 0xFF).toUnsignedDecimalString()).isEqualTo("255");
        assertThat(Signal.of(8, 0xFF).toSignedDecimalString()).isEqualTo("-1");
        assertThat(Signal.of(8, 0x7F).toSignedDecimalString()).isEqualTo("127");
        assertThat(Signal.of(1, 1).toSignedDecimalString()).isEqualTo("-1");
        assertThat(Signal.of(64, -1).toUnsignedDecimalString()).isEqualTo("18446744073709551615");
        assertThat(Signal.of(64, -1).toSignedDecimalString()).isEqualTo("-1");
    }

    @Test
    void formatsDecimalWithUnknownBits() {
        assertThat(Signal.parse("ZZZZ").toUnsignedDecimalString()).isEqualTo("Z");
        assertThat(Signal.parse("10ZZ").toUnsignedDecimalString()).isEqualTo("X");
        assertThat(Signal.parse("1X00").toSignedDecimalString()).isEqualTo("X");
    }
}
