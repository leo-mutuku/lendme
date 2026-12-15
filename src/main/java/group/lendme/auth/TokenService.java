package group.lendme.auth;

import group.lendme.user.AccountType;
import group.lendme.user.User;

import java.time.Instant;

/**
 * Issues the short-lived JWT access tokens sent as "Authorization: Bearer ...".
 */
public interface TokenService {

    /** Claim holding the session's mode (BORROWER or LENDER). Absent until the user picks one. */
    String MODE_CLAIM = "mode";

    record AccessToken(String value, Instant expiresAt) {}

    /** @param mode the session's mode, or null if the user still has to choose one */
    AccessToken issueAccessToken(User user, AccountType mode);
}
