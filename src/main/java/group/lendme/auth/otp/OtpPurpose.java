package group.lendme.auth.otp;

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

    public String emailSubject() {
        return emailSubject;
    }

    public String action() {
        return action;
    }
}
