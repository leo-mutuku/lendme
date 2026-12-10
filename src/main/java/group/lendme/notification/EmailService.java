package group.lendme.notification;

import group.lendme.auth.otp.OtpPurpose;

import java.time.Duration;

/**
 * The emails LendMe sends to users.
 */
public interface EmailService {

    /** A one-time code; the purpose decides the subject and wording. */
    void sendOtp(String to, String firstName, OtpPurpose purpose, String code, Duration ttl);

    /** Security notice after a password change. */
    void sendPasswordChanged(String to, String firstName);

    /** Tells a borrower whether the lender approved or rejected their application. */
    void sendApplicationDecision(String to, String firstName, String offerTitle,
                                 boolean approved, String details);
}
