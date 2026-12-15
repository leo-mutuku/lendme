package group.lendme.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NationalIdTest {

    @ParameterizedTest
    @ValueSource(strings = {"1234567", "12345678"})
    void acceptsSevenOrEightDigits(String raw) {
        assertThat(new NationalId(raw).value()).isEqualTo(raw);
    }

    @Test
    void trimsSurroundingWhitespace() {
        assertThat(new NationalId(" 12345678 ").value()).isEqualTo("12345678");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "123456", "123456789", "1234567a", "12-34567"})
    void rejectsInvalidIds(String raw) {
        assertThatThrownBy(() -> new NationalId(raw))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Kenyan ID");
    }

    @Test
    void isEqualByValue() {
        assertThat(new NationalId("12345678")).isEqualTo(new NationalId(" 12345678"));
    }
}
