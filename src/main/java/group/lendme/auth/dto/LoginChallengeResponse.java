package group.lendme.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * First step of login: the password was correct and a code was emailed.
 * No tokens yet; send the code to /auth/login/verify to get them.
 */
public record LoginChallengeResponse(
        @Schema(description = "Always true: the client must ask for the emailed code")
        boolean otpRequired,
        @Schema(description = "Where the code was sent, partly hidden, e.g. le****@gmail.com")
        String sentTo,
        String message
) {
    public static LoginChallengeResponse sentTo(String maskedEmail, boolean newCodeSent) {
        String message = newCodeSent
                ? "We sent a 6-digit login code to " + maskedEmail + "."
                : "A login code was sent to " + maskedEmail + " less than a minute ago. Use that code.";
        return new LoginChallengeResponse(true, maskedEmail, message);
    }
}
