// LendMe integration authored by Wilson Mutua.
package group.lendme.auth.token;

import group.lendme.common.exception.UnauthorizedException;
import group.lendme.config.SecurityProperties;
import group.lendme.user.AccountType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokens;
    private final SecurityProperties props;

    @Transactional
    @Override
    public IssuedRefreshToken issue(UUID userId, AccountType mode) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Instant expiresAt = Instant.now().plus(props.jwt().refreshTokenTtl());
        refreshTokens.save(new RefreshToken(userId, hash(raw), expiresAt, mode));
        return new IssuedRefreshToken(raw, expiresAt);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    @Override
    public Session consume(String rawToken) {
        Instant now = Instant.now();
        RefreshToken token = refreshTokens.findByTokenHash(hash(rawToken))
                .orElseThrow(RefreshTokenServiceImpl::invalid);

        if (token.isRevoked() && token.isRotated()) {
            log.warn("Revoked refresh token reused for user {}; revoking all sessions", token.getUserId());
            refreshTokens.revokeAllForUser(token.getUserId(), now);
            throw invalid();
        }
        if (token.isRevoked() || token.isExpired(now)) {
            throw invalid();
        }

        token.rotate(now);
        return new Session(token.getUserId(), token.getMode());
    }

    @Transactional
    @Override
    public void revoke(String rawToken) {
        refreshTokens.findByTokenHash(hash(rawToken)).ifPresent(t -> t.revoke(Instant.now()));
    }

    @Transactional
    @Override
    public void revokeAll(UUID userId) {
        refreshTokens.revokeAllForUser(userId, Instant.now());
    }

    private static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private static UnauthorizedException invalid() {
        return new UnauthorizedException("INVALID_REFRESH_TOKEN", "Refresh token is invalid or expired. Please log in again.");
    }
}
