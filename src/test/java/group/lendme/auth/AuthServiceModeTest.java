package group.lendme.auth;

import group.lendme.auth.dto.AuthResponse;
import group.lendme.auth.dto.ChooseModeRequest;
import group.lendme.auth.dto.RefreshTokenRequest;
import group.lendme.auth.otp.OtpService;
import group.lendme.auth.token.RefreshTokenService;
import group.lendme.common.exception.BusinessRuleException;
import group.lendme.common.exception.UnauthorizedException;
import group.lendme.user.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Choosing or switching the session mode, and keeping it on refresh. */
class AuthServiceModeTest {

    private static final UUID USER_ID = UUID.randomUUID();

    private UserRepository users;
    private TokenService tokenService;
    private RefreshTokenService refreshTokenService;
    private AuthService authService;
    private User user;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        tokenService = mock(TokenService.class);
        refreshTokenService = mock(RefreshTokenService.class);
        authService = new AuthServiceImpl(users, null, mock(OtpService.class), tokenService,
                refreshTokenService, null, null);

        user = new User("Jane", "Doe", new NationalId("12345678"), AccountType.BORROWER,
                new PhoneNumber("+254712345678"), new Email("jane@example.com"), "hash");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        user.markEmailVerified();
        user.markKycVerified();
        user.addAccountType(AccountType.LENDER);
        when(users.findById(USER_ID)).thenReturn(Optional.of(user));

        Instant later = Instant.now().plusSeconds(900);
        when(tokenService.issueAccessToken(any(), any())).thenReturn(new TokenService.AccessToken("access", later));
        when(refreshTokenService.issue(any(), any())).thenReturn(new RefreshTokenService.IssuedRefreshToken("refresh", later));
    }

    @Test
    void choosingAModeIssuesTokensForIt() {
        when(refreshTokenService.consume("old")).thenReturn(new RefreshTokenService.Session(USER_ID, null));

        AuthResponse response = authService.chooseMode(USER_ID, new ChooseModeRequest(AccountType.LENDER, "old"));

        assertThat(response.user().mode()).isEqualTo(AccountType.LENDER);
        verify(tokenService).issueAccessToken(user, AccountType.LENDER);
        verify(refreshTokenService).issue(USER_ID, AccountType.LENDER);
    }

    @Test
    void aModeThatIsNotTurnedOnIsRefused() {
        user.removeAccountType(AccountType.LENDER);
        when(refreshTokenService.consume("old")).thenReturn(new RefreshTokenService.Session(USER_ID, AccountType.BORROWER));

        assertThatThrownBy(() -> authService.chooseMode(USER_ID, new ChooseModeRequest(AccountType.LENDER, "old")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("settings");
        verifyNoInteractions(tokenService);
    }

    @Test
    void someoneElsesRefreshTokenIsRefused() {
        when(refreshTokenService.consume("theirs")).thenReturn(new RefreshTokenService.Session(UUID.randomUUID(), null));

        assertThatThrownBy(() -> authService.chooseMode(USER_ID, new ChooseModeRequest(AccountType.LENDER, "theirs")))
                .isInstanceOf(UnauthorizedException.class);
        verifyNoInteractions(tokenService);
    }

    @Test
    void refreshKeepsTheSessionMode() {
        when(refreshTokenService.consume("old")).thenReturn(new RefreshTokenService.Session(USER_ID, AccountType.LENDER));

        AuthResponse response = authService.refresh(new RefreshTokenRequest("old"));

        assertThat(response.user().mode()).isEqualTo(AccountType.LENDER);
    }

    @Test
    void refreshDropsAModeThatWasTurnedOff() {
        user.removeAccountType(AccountType.LENDER);
        when(refreshTokenService.consume("old")).thenReturn(new RefreshTokenService.Session(USER_ID, AccountType.LENDER));

        AuthResponse response = authService.refresh(new RefreshTokenRequest("old"));

        assertThat(response.user().mode()).isEqualTo(AccountType.BORROWER); // the only type left
    }
}
