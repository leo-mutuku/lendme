package group.lendme.auth;

import group.lendme.auth.dto.*;
import group.lendme.user.AccountType;

import java.util.UUID;

/**
 * Account and session use cases: register, verify email, two-step login,
 * choosing the session mode, password reset and change, refresh and logout.
 * Controllers depend on this interface; AuthServiceImpl is the implementation.
 */
public interface AuthService {

    MessageResponse register(RegisterRequest req);

    AuthResponse verifyEmail(VerifyEmailRequest req);

    MessageResponse resendVerification(EmailRequest req);

    /**
     * Step 1 of 2: checks the password, then emails a login code.
     * No tokens are issued until the code is confirmed in {@link #verifyLogin}.
     */
    LoginChallengeResponse login(LoginRequest req);

    /**
     * Step 2 of 2: the emailed code proves the user owns the account's email; returns tokens.
     * A user with one account type is put in that mode. A user with both gets tokens
     * without a mode (user.mode is null) and must call {@link #chooseMode} next.
     */
    AuthResponse verifyLogin(VerifyLoginRequest req);

    /**
     * Act as a borrower or a lender: right after login, or later to switch.
     * The given refresh token is used up; the response holds new tokens for the chosen mode.
     */
    AuthResponse chooseMode(UUID userId, ChooseModeRequest req);

    MessageResponse forgotPassword(EmailRequest req);

    MessageResponse resetPassword(ResetPasswordRequest req);

    /**
     * A wrong current password counts as a failed login, so a stolen access token
     * can't be used to guess the password. On success every other session is ended
     * and this one gets fresh tokens.
     */
    AuthResponse changePassword(UUID userId, AccountType mode, ChangePasswordRequest req);

    /** New tokens in the same mode. Revocations (and reuse detection) stick even when we reject the request. */
    AuthResponse refresh(RefreshTokenRequest req);

    /**
     * Revokes the refresh token. The current access token keeps working until it
     * expires (at most the access-token TTL), so clients should also discard it.
     */
    void logout(RefreshTokenRequest req);
}
