package group.lendme.auth.otp;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class OtpPurposeTest {

    /** Every purpose must describe itself, so a new constant can't send a blank email. */
    @ParameterizedTest
    @EnumSource(OtpPurpose.class)
    void everyPurposeHasEmailText(OtpPurpose purpose) {
        assertThat(purpose.emailSubject()).contains("LendMe");
        assertThat(purpose.action()).isNotBlank();
    }
}
