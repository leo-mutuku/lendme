package group.lendme.user;

import group.lendme.auth.dto.UserSummary;
import group.lendme.common.exception.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Turning borrowing and lending on and off in settings. */
class UserServiceImplTest {

    private static final UUID USER_ID = UUID.randomUUID();

    private UserService userService;
    private User user;

    @BeforeEach
    void setUp() {
        UserRepository users = mock(UserRepository.class);
        userService = new UserServiceImpl(users);
        user = new User("Jane", "Doe", new NationalId("12345678"), AccountType.BORROWER,
                new PhoneNumber("+254712345678"), new Email("jane@example.com"), "hash");
        user.markKycVerified();
        when(users.findById(USER_ID)).thenReturn(Optional.of(user));
    }

    @Test
    void addingLenderKeepsTheCurrentMode() {
        UserSummary summary = userService.addAccountType(USER_ID, AccountType.BORROWER, AccountType.LENDER);

        assertThat(summary.accountTypes()).containsExactly(AccountType.BORROWER, AccountType.LENDER);
        assertThat(summary.mode()).isEqualTo(AccountType.BORROWER);
    }

    @Test
    void theModeInUseCannotBeTurnedOff() {
        userService.addAccountType(USER_ID, AccountType.BORROWER, AccountType.LENDER);

        assertThatThrownBy(() -> userService.removeAccountType(USER_ID, AccountType.BORROWER, AccountType.BORROWER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Switch mode");
        assertThat(user.has(AccountType.BORROWER)).isTrue();
    }

    @Test
    void anotherTypeCanBeTurnedOff() {
        userService.addAccountType(USER_ID, AccountType.BORROWER, AccountType.LENDER);

        UserSummary summary = userService.removeAccountType(USER_ID, AccountType.BORROWER, AccountType.LENDER);

        assertThat(summary.accountTypes()).containsExactly(AccountType.BORROWER);
    }
}
