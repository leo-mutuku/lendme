package group.lendme.auth;

import group.lendme.auth.dto.AuthResponse;
import group.lendme.auth.dto.LoginChallengeResponse;
import group.lendme.auth.dto.LoginRequest;
import group.lendme.auth.dto.VerifyLoginRequest;
import group.lendme.auth.otp.OtpPurpose;
import group.lendme.auth.otp.OtpService;
import group.lendme.auth.token.RefreshTokenService;
import group.lendme.common.exception.BadRequestException;
import group.lendme.common.exception.ForbiddenException;
import group.lendme.user.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import group.lendme.config.SecurityProperties;
import java.time.Duration;
import java.util.List;
import group.lendme.common.exception.UnauthorizedException;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Two-step login: password, then an emailed code. Collaborators are mocks; no Spring context. */
class AuthServiceLoginTest {

    private static final String EMAIL = "jane@example.com";

    private UserRepository users;
    private PasswordEncoder passwordEncoder;
    private OtpService otpService;
    private TokenService tokenService;
    private RefreshTokenService refreshTokenService;
    private AuthService authService;
    private User user;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        otpService = mock(OtpService.class);
        tokenService = mock(TokenService.class);
        refreshTokenService = mock(RefreshTokenService.class);
        SecurityProperties props = new SecurityProperties(
                new SecurityProperties.Jwt("secret", "lendme", Duration.ofMinutes(15), Duration.ofDays(30)),
                new SecurityProperties.Login(5, Duration.ofMinutes(15)),
                new SecurityProperties.Otp(Duration.ofMinutes(10), 5, Duration.ofSeconds(60), List.of(" Demo@Example.com ")),
                new SecurityProperties.Cors(List.of("http://localhost:5173")));
        authService = new AuthServiceImpl(users, passwordEncoder, otpService, tokenService,
                refreshTokenService, null, props);

        user = new User("Jane", "Doe", new NationalId("12345678"), AccountType.BORROWER,
                new PhoneNumber("+254712345678"), new Email(EMAIL), "hash");
        user.markEmailVerified();
        when(users.findByEmail(new Email(EMAIL))).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret#123", "hash")).thenReturn(true);
    }

    @Test
    void correctPasswordSendsLoginCodeInsteadOfTokens() {
        when(otpService.issue(user, OtpPurpose.LOGIN)).thenReturn(OtpService.IssueResult.SENT);

        LoginChallengeResponse response = authService.login(new LoginRequest(EMAIL, "secret#123"));

        assertThat(response.otpRequired()).isTrue();
        assertThat(response.sentTo()).isEqualTo("ja****@example.com");
        verify(otpService).issue(user, OtpPurpose.LOGIN);
        verifyNoInteractions(tokenService, refreshTokenService);
    }

    @Test
    void exemptDemoAccountLogsInWithoutACode() {
        User demo = new User("Demo", "User", new NationalId("30000009"), AccountType.BORROWER,
                new PhoneNumber("+254700000009"), new Email("demo@example.com"), "hash");
        demo.markEmailVerified();
        when(users.findByEmail(new Email("demo@example.com"))).thenReturn(Optional.of(demo));
        Instant later = Instant.now().plusSeconds(900);
        when(tokenService.issueAccessToken(any(), any())).thenReturn(new TokenService.AccessToken("access", later));
        when(refreshTokenService.issue(any(), any())).thenReturn(new RefreshTokenService.IssuedRefreshToken("refresh", later));

        LoginChallengeResponse response = authService.login(new LoginRequest("demo@example.com", "secret#123"));

        assertThat(response.otpRequired()).isFalse();
        assertThat(response.session().accessToken()).isEqualTo("access");
        verifyNoInteractions(otpService);
    }

    @Test
    void exemptAccountStillNeedsTheRightPassword() {
        User demo = new User("Demo", "User", new NationalId("30000009"), AccountType.BORROWER,
                new PhoneNumber("+254700000009"), new Email("demo@example.com"), "hash");
        demo.markEmailVerified();
        when(users.findByEmail(new Email("demo@example.com"))).thenReturn(Optional.of(demo));

        assertThatThrownBy(() -> authService.login(new LoginRequest("demo@example.com", "wrong")))
                .isInstanceOf(UnauthorizedException.class);
        verifyNoInteractions(tokenService, refreshTokenService);
    }

    @Test
    void unverifiedEmailCannotStartLogin() {
        User unverified = new User("Sam", "Roe", new NationalId("7654321"), AccountType.LENDER,
                new PhoneNumber("+254700000002"), new Email("sam@example.com"), "hash");
        when(users.findByEmail(new Email("sam@example.com"))).thenReturn(Optional.of(unverified));

        assertThatThrownBy(() -> authService.login(new LoginRequest("sam@example.com", "secret#123")))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("verify your email");
        verify(otpService, never()).issue(any(), any());
    }

    @Test
    void wrongCodeIsRejected() {
        when(otpService.verify(user, OtpPurpose.LOGIN, "000000")).thenReturn(false);

        assertThatThrownBy(() -> authService.verifyLogin(new VerifyLoginRequest(EMAIL, "000000")))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(tokenService, refreshTokenService);
    }

    @Test
    void correctCodeReturnsTokens() {
        Instant later = Instant.now().plusSeconds(900);
        when(otpService.verify(user, OtpPurpose.LOGIN, "123456")).thenReturn(true);
        when(tokenService.issueAccessToken(any(), any())).thenReturn(new TokenService.AccessToken("access", later));
        when(refreshTokenService.issue(any(), any())).thenReturn(new RefreshTokenService.IssuedRefreshToken("refresh", later));

        AuthResponse response = authService.verifyLogin(new VerifyLoginRequest(EMAIL, "123456"));

        assertThat(response.accessToken()).isEqualTo("access");
        assertThat(response.refreshToken()).isEqualTo("refresh");
        assertThat(response.user().accountTypes()).containsExactly(AccountType.BORROWER);
        assertThat(user.getLastLoginAt()).isNotNull();
    }

    @Test
    void userWithOneAccountTypeLogsStraightIntoThatMode() {
        Instant later = Instant.now().plusSeconds(900);
        when(otpService.verify(user, OtpPurpose.LOGIN, "123456")).thenReturn(true);
        when(tokenService.issueAccessToken(any(), any())).thenReturn(new TokenService.AccessToken("access", later));
        when(refreshTokenService.issue(any(), any())).thenReturn(new RefreshTokenService.IssuedRefreshToken("refresh", later));

        AuthResponse response = authService.verifyLogin(new VerifyLoginRequest(EMAIL, "123456"));

        assertThat(response.user().mode()).isEqualTo(AccountType.BORROWER);
        verify(tokenService).issueAccessToken(user, AccountType.BORROWER);
        verify(refreshTokenService).issue(user.getId(), AccountType.BORROWER);
    }

    @Test
    void userWithBothAccountTypesMustChooseAModeAfterLogin() {
        user.markKycVerified();
        user.addAccountType(AccountType.LENDER);
        Instant later = Instant.now().plusSeconds(900);
        when(otpService.verify(user, OtpPurpose.LOGIN, "123456")).thenReturn(true);
        when(tokenService.issueAccessToken(any(), any())).thenReturn(new TokenService.AccessToken("access", later));
        when(refreshTokenService.issue(any(), any())).thenReturn(new RefreshTokenService.IssuedRefreshToken("refresh", later));

        AuthResponse response = authService.verifyLogin(new VerifyLoginRequest(EMAIL, "123456"));

        assertThat(response.user().mode()).isNull();
        verify(tokenService).issueAccessToken(user, null);
    }
}
