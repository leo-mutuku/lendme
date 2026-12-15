package group.lendme.user;

import group.lendme.common.exception.BusinessRuleException;
import group.lendme.notification.EmailService;
import group.lendme.user.dto.MemberResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/** An admin verifying a member's identity. */
class UserAdminServiceImplTest {

    private static final UUID USER_ID = UUID.randomUUID();

    private EmailService emailService;
    private UserAdminService service;
    private User user;

    @BeforeEach
    void setUp() {
        UserRepository users = mock(UserRepository.class);
        emailService = mock(EmailService.class);
        service = new UserAdminServiceImpl(users, emailService);
        user = new User("Jane", "Doe", new NationalId("12345678"), AccountType.BORROWER,
                new PhoneNumber("+254712345678"), new Email("jane@example.com"), "hash");
        when(users.findById(USER_ID)).thenReturn(Optional.of(user));
    }

    @Test
    void verifyingAPendingMemberLetsThemLendAndEmailsThem() {
        user.markEmailVerified();

        MemberResponse member = service.verifyKyc(USER_ID);

        assertThat(member.status()).isEqualTo(MemberStatus.VERIFIED);
        assertThat(user.canLend()).isTrue();
        verify(emailService).sendKycVerified("jane@example.com", "Jane");
    }

    @Test
    void aMemberWhoHasNotConfirmedTheirEmailCannotBeVerified() {
        assertThatThrownBy(() -> service.verifyKyc(USER_ID))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("EMAIL_NOT_VERIFIED");
        verifyNoInteractions(emailService);
    }
}
