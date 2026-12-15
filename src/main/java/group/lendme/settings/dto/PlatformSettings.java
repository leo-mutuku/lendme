// LendMe integration authored by Wilson Mutua.
package group.lendme.settings.dto;

/**
 * The rules LendMe is running with, for the admin settings page. Read-only: they come from
 * configuration (application.yaml and environment variables). Secrets are never included.
 */
public record PlatformSettings(Loans loans, Security security, Email email) {

    public record Loans(int defaultAfterDays, String statusJobCron, String timeZone) {}

    public record Security(long accessTokenMinutes, long refreshTokenDays,
                           int maxFailedLogins, long lockMinutes,
                           long otpMinutes, int otpMaxAttempts, long otpResendSeconds) {}

    public record Email(String channel, String from) {}
}
