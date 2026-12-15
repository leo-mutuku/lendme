package group.lendme.settings;

import group.lendme.config.SecurityProperties;
import group.lendme.loan.LoanProperties;
import group.lendme.notification.EmailSender;
import group.lendme.settings.dto.PlatformSettings;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SettingsServiceImplTest {

    private static final String SECRET = "a-very-secret-signing-key-that-must-stay-private";

    @Test
    void showsTheRulesInForceButNeverTheSecret() {
        SecurityProperties security = new SecurityProperties(
                new SecurityProperties.Jwt(SECRET, "lendme", Duration.ofMinutes(15), Duration.ofDays(30)),
                new SecurityProperties.Login(5, Duration.ofMinutes(15)),
                new SecurityProperties.Otp(Duration.ofMinutes(10), 5, Duration.ofSeconds(60), List.of()),
                new SecurityProperties.Cors(List.of("http://localhost:5173")));
        EmailSender sender = mock(EmailSender.class);
        when(sender.channel()).thenReturn("Real email (SMTP)");

        PlatformSettings settings = new SettingsServiceImpl(
                new LoanProperties(30, "0 5 0 * * *", ZoneId.of("Africa/Nairobi")), security, sender,
                "no-reply@lendme.local").current();

        assertThat(settings.loans().defaultAfterDays()).isEqualTo(30);
        assertThat(settings.security().accessTokenMinutes()).isEqualTo(15);
        assertThat(settings.security().otpResendSeconds()).isEqualTo(60);
        assertThat(settings.email().channel()).isEqualTo("Real email (SMTP)");   // asked of the sender itself
        assertThat(settings.toString()).doesNotContain(SECRET);
    }
}
