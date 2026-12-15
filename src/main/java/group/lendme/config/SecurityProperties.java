package group.lendme.config;


import group.lendme.user.Email;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "lendme.security")
public record SecurityProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Login login,
        @Valid @NotNull Otp otp,
        @Valid @NotNull Cors cors
) {
    /** Browser origins (scheme + host + port) allowed to call the API, e.g. http://localhost:5173. */
    public record Cors(
            @NotEmpty List<@NotBlank String> allowedOrigins
    ) {}

    public record Jwt(
            @NotBlank String secret,
            @NotBlank String issuer,
            @NotNull Duration accessTokenTtl,
            @NotNull Duration refreshTokenTtl
    ) {}

    public record Login(
            @Min(1) int maxFailedAttempts,
            @NotNull Duration lockDuration
    ) {}

    /**
     * @param exemptEmails demo/test accounts that log in without an emailed code. Empty by default;
     *                     set OTP_EXEMPT_EMAILS only on machines used for demos, never in production.
     */
    public record Otp(
            @NotNull Duration ttl,
            @Min(1) int maxAttempts,
            @NotNull Duration resendCooldown,
            List<String> exemptEmails
    ) {
        public Otp {
            exemptEmails = exemptEmails == null ? List.of()
                    : exemptEmails.stream().map(String::trim).filter(e -> !e.isEmpty()).map(String::toLowerCase).toList();
        }

        /** Information expert: the OTP settings decide who skips the login code. */
        public boolean isExempt(Email email) {
            return email != null && exemptEmails.contains(email.value().toLowerCase());
        }
    }
}
