package group.lendme.auth;

import group.lendme.user.User;

import java.time.Instant;

/**
 * Issues the short-lived JWT access tokens sent as "Authorization: Bearer ...".
 */
public interface TokenService {

    record AccessToken(String value, Instant expiresAt) {}

    AccessToken issueAccessToken(User user);
}
