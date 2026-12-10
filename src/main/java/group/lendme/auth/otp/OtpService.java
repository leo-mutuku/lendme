package group.lendme.auth.otp;

import group.lendme.user.User;

import java.time.Duration;

/**
 * Issues and checks the 6-digit codes emailed to users (one-time passwords).
 */
public interface OtpService {

    enum IssueResult { SENT, COOLDOWN }

    /**
     * Creates a new code (replacing any open one) and emails it.
     * Returns COOLDOWN without sending if a code was sent too recently.
     */
    IssueResult issue(User user, OtpPurpose purpose);

    /**
     * Checks the code and consumes it on success.
     * Runs in its own transaction so a wrong guess is counted even if the caller then fails.
     */
    boolean verify(User user, OtpPurpose purpose, String code);

    Duration resendCooldown();
}
