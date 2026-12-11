package group.lendme.auth;

import group.lendme.auth.dto.RegisterRequest;
import group.lendme.auth.otp.OtpPurpose;
import group.lendme.auth.otp.OtpService;
import group.lendme.common.exception.ConflictException;
import group.lendme.user.AccountType;
import group.lendme.user.NationalId;
import group.lendme.user.User;
import group.lendme.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Unit test: AuthService talks to its collaborators only through mocks, no database or Spring context. */
class AuthServiceRegisterTest {

    private UserRepository users;
    private PasswordEncoder passwordEncoder;
    private OtpService otpService;
    private AuthService authService;

    private final RegisterRequest request = new RegisterRequest(
            "Jane", "Doe", "12345678", AccountType.LENDER, "+254712345678", "jane@example.com", "secret#123");

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        otpService = mock(OtpService.class);
        authService = new AuthServiceImpl(users, passwordEncoder, otpService, null, null, null, null);

        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void savesUserWithIdNumberAndAccountTypeAndSendsOtp() {
        authService.register(request);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getIdNumber()).isEqualTo(new NationalId("12345678"));
        assertThat(saved.getValue().getAccountTypes()).containsExactly(AccountType.LENDER);
        verify(otpService).issue(saved.getValue(), OtpPurpose.EMAIL_VERIFICATION);
    }

    @Test
    void rejectsDuplicateIdNumber() {
        when(users.existsByIdNumber(new NationalId("12345678"))).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("ID number is already registered");
        verify(users, never()).save(any());
        verify(otpService, never()).issue(any(), eq(OtpPurpose.EMAIL_VERIFICATION));
    }
}
