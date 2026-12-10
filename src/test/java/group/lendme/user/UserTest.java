package group.lendme.user;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    private static final NationalId ID = new NationalId("12345678");
    private static final PhoneNumber PHONE = new PhoneNumber("+254712345678");
    private static final Email EMAIL = new Email("jane@example.com");

    @Test
    void newUserKeepsIdNumberAndAccountTypeAndGetsUserRole() {
        User user = new User("Jane", "Doe", ID, AccountType.LENDER, PHONE, EMAIL, "hash");

        assertThat(user.getIdNumber()).isEqualTo(ID);
        assertThat(user.getAccountType()).isEqualTo(AccountType.LENDER);
        assertThat(user.getRoles()).containsExactly(Role.USER);
    }

    @Test
    void requiresIdNumber() {
        assertThatThrownBy(() -> new User("Jane", "Doe", null, AccountType.BORROWER, PHONE, EMAIL, "hash"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("idNumber");
    }

    @Test
    void requiresAccountType() {
        assertThatThrownBy(() -> new User("Jane", "Doe", ID, null, PHONE, EMAIL, "hash"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("accountType");
    }
}
