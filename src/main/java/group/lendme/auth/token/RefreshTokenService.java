package group.lendme.auth.token;

import java.time.Instant;
import java.util.UUID;

/**
 * Long-lived refresh tokens: issue, consume once (rotation), and revoke.
 */
public interface RefreshTokenService {

    /** The raw token goes to the client once; we keep only its hash. */
    record IssuedRefreshToken(String value, Instant expiresAt) {}

    IssuedRefreshToken issue(UUID userId);

    /**
     * Checks the token and rotates it (it can be used once).
     * Using an already-rotated token means it was probably stolen, so every
     * session of that user is ended. Tokens revoked by logout or a password
     * change are just rejected.
     *
     * @return the id of the user the token belongs to
     */
    UUID consume(String rawToken);

    /** Logout: revoke this one token. Unknown or already revoked tokens are ignored. */
    void revoke(String rawToken);

    void revokeAll(UUID userId);
}
