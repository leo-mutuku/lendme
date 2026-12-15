// LendMe integration authored by Wilson Mutua.
package group.lendme.settings;

import group.lendme.config.SecurityProperties;
import group.lendme.loan.LoanProperties;
import group.lendme.notification.EmailSender;
import group.lendme.settings.dto.PlatformSettings;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SettingsServiceImpl implements SettingsService {

    private final LoanProperties loans;
    private final SecurityProperties security;
    private final EmailSender emailSender;
    private final String mailFrom;

    public SettingsServiceImpl(LoanProperties loans, SecurityProperties security, EmailSender emailSender,
                               @Value("${lendme.mail.from}") String mailFrom) {
        this.loans = loans;
        this.security = security;
        this.emailSender = emailSender;
        this.mailFrom = mailFrom;
    }

    @Override
    public PlatformSettings current() {
        return new PlatformSettings(
                new PlatformSettings.Loans(loans.defaultAfterDays(), loans.statusJobCron(), loans.zone().getId()),
                new PlatformSettings.Security(
                        security.jwt().accessTokenTtl().toMinutes(),
                        security.jwt().refreshTokenTtl().toDays(),
                        security.login().maxFailedAttempts(),
                        security.login().lockDuration().toMinutes(),
                        security.otp().ttl().toMinutes(),
                        security.otp().maxAttempts(),
                        security.otp().resendCooldown().toSeconds()),
                new PlatformSettings.Email(emailSender.channel(), mailFrom));   // the sender describes itself
    }
}
