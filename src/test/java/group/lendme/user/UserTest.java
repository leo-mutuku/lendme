package group.lendme.user;

import group.lendme.common.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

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
        assertThat(user.getAccountTypes()).containsExactly(AccountType.LENDER);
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

    @Test
    void lendingCanOnlyBeTurnedOnAfterKyc() {
        User user = new User("Jane", "Doe", ID, AccountType.BORROWER, PHONE, EMAIL, "hash");

        assertThatThrownBy(() -> user.addAccountType(AccountType.LENDER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("KYC");

        user.markKycVerified();
        user.addAccountType(AccountType.LENDER);
        assertThat(user.getAccountTypes()).containsExactlyInAnyOrder(AccountType.BORROWER, AccountType.LENDER);
    }

    @Test
    void theLastAccountTypeCannotBeRemoved() {
        User user = new User("Jane", "Doe", ID, AccountType.BORROWER, PHONE, EMAIL, "hash");

        assertThatThrownBy(() -> user.removeAccountType(AccountType.BORROWER))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(user.has(AccountType.BORROWER)).isTrue();
    }

    @Test
    void defaultModeIsTheOnlyAccountTypeOrNoneWhenBoth() {
        User user = new User("Jane", "Doe", ID, AccountType.BORROWER, PHONE, EMAIL, "hash");
        assertThat(user.defaultMode()).contains(AccountType.BORROWER);

        user.markKycVerified();
        user.addAccountType(AccountType.LENDER);
        assertThat(user.defaultMode()).isEmpty();

        user.removeAccountType(AccountType.BORROWER);
        assertThat(user.defaultMode()).contains(AccountType.LENDER);
    }

    @Test
    void memberStatusFollowsTheSignUpSteps() {
        User user = new User("Jane", "Doe", ID, AccountType.BORROWER, PHONE, EMAIL, "hash");
        assertThat(user.memberStatus()).isEqualTo(MemberStatus.EMAIL_NOT_VERIFIED);

        user.markEmailVerified();
        assertThat(user.memberStatus()).isEqualTo(MemberStatus.KYC_PENDING);

        user.markKycVerified();
        assertThat(user.memberStatus()).isEqualTo(MemberStatus.VERIFIED);

        user.disable();
        assertThat(user.memberStatus()).isEqualTo(MemberStatus.DISABLED);
    }

    @Test
    void onlyAMemberWaitingForKycCanBeVerified() {
        User user = new User("Jane", "Doe", ID, AccountType.BORROWER, PHONE, EMAIL, "hash");

        assertThatThrownBy(user::verifyIdentity)              // email not confirmed yet
                .isInstanceOf(BusinessRuleException.class);

        user.markEmailVerified();
        user.verifyIdentity();
        assertThat(user.memberStatus()).isEqualTo(MemberStatus.VERIFIED);
        assertThat(user.canLend()).isTrue();

        assertThatThrownBy(user::verifyIdentity)              // already verified
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void accessIsDecidedByTheUser() {
        Instant now = Instant.now();
        User user = new User("Jane", "Doe", ID, AccountType.BORROWER, PHONE, EMAIL, "hash");
        assertThat(user.accountAccess(now)).isEqualTo(AccountAccess.EMAIL_NOT_VERIFIED);

        user.markEmailVerified();
        assertThat(user.accountAccess(now)).isEqualTo(AccountAccess.ALLOWED);

        user.recordFailedLogin(1, Duration.ofMinutes(15), now);
        assertThat(user.accountAccess(now)).isEqualTo(AccountAccess.LOCKED);

        user.disable();
        assertThat(user.accountAccess(now)).isEqualTo(AccountAccess.DISABLED);
    }
}
