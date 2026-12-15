package group.lendme.auth.dto;

import group.lendme.user.*;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserSummaryTest {

    @Test
    void exposesProfileAccountTypesModeAndSortedRoles() {
        User user = new User("Jane", "Doe", new NationalId("12345678"), AccountType.BORROWER,
                new PhoneNumber("+254712345678"), new Email("Jane@Example.com"), "hash");
        user.grantRole(Role.ADMIN);

        UserSummary summary = UserSummary.from(user, AccountType.BORROWER);

        assertThat(summary.firstName()).isEqualTo("Jane");
        assertThat(summary.email()).isEqualTo("jane@example.com");
        assertThat(summary.accountTypes()).containsExactly(AccountType.BORROWER);
        assertThat(summary.mode()).isEqualTo(AccountType.BORROWER);
        assertThat(summary.kycVerified()).isFalse();
        assertThat(summary.roles()).containsExactly("ADMIN", "USER");
    }
}
