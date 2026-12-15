package group.lendme.auth.otp;

/**
 * Why a one-time code was sent. Each purpose knows how to describe itself in the email,
 * so adding a purpose means adding one constant here, not editing switch statements
 * elsewhere (open/closed principle; behaviour lives with the data).
 */
public enum OtpPurpose {
    EMAIL_VERIFICATION("Verify your LendMe email", "verify your email address"),
    PASSWORD_RESET("Reset your LendMe password", "reset your password"),
    LOGIN("Your LendMe login code", "log in to your account");

    private final String emailSubject;
    private final String action;

    OtpPurpose(String emailSubject, String action) {
        this.emailSubject = emailSubject;
        this.action = action;
    }

    public String emailSubject() { return emailSubject; }

    /** Completes the sentence "Your LendMe code to ... is". */
    public String action() { return action; }
}
