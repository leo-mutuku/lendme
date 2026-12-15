package group.lendme.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * First step of login: the password was correct and a code was emailed.
 * No tokens yet; send the code to /auth/login/verify to get them.
 * Exception: demo accounts exempt from the code get their session straight away.
 */
public record LoginChallengeResponse(
        @Schema(description = "True: the client must ask for the emailed code. False: `session` is filled.")
        boolean otpRequired,
        @Schema(description = "Where the code was sent, partly hidden, e.g. le****@gmail.com")
        String sentTo,
        String message,
        @Schema(description = "Only for accounts exempt from the code (demo accounts)")
        AuthResponse session
) {
    /** A demo account exempt from the code: logged in already. */
    public static LoginChallengeResponse signedIn(AuthResponse session) {
        return new LoginChallengeResponse(false, null, "Logged in without a code (demo account).", session);
    }

    public static LoginChallengeResponse sentTo(String maskedEmail, boolean newCodeSent) {
        String message = newCodeSent
                ? "We sent a 6-digit login code to " + maskedEmail + "."
                : "A login code was sent to " + maskedEmail + " less than a minute ago. Use that code.";
        return new LoginChallengeResponse(true, maskedEmail, message, null);
    }
}
