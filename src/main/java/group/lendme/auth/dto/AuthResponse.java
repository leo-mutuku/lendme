package group.lendme.auth.dto;

import java.time.Instant;
import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        Instant expiresAt,
        String refreshToken,
        Instant refreshTokenExpiresAt,
        UUID userId,
        UserSummary user
) {
    public static AuthResponse bearer(String accessToken, Instant expiresAt,
                                      String refreshToken, Instant refreshTokenExpiresAt, UserSummary user) {
        return new AuthResponse(accessToken, "Bearer", expiresAt, refreshToken, refreshTokenExpiresAt,
                user.id(), user);
    }
}
