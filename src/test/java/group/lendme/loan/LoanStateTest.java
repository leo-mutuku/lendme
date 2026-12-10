package group.lendme.loan;

import group.lendme.common.exception.BusinessRuleException;
import group.lendme.loan.application.LoanApplication;
import group.lendme.loan.offer.LoanOffer;
import group.lendme.loan.offer.OfferTerms;
import group.lendme.repayment.Repayment;
import group.lendme.user.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Every (state, action) pair of the Loan State pattern:
 * allowed actions move the loan to the expected state, refused ones throw INVALID_LOAN_STATE.
 */
class LoanStateTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 1);

    private Loan loan;   // principal 1000 + 10% flat interest = balance 1100

    @BeforeEach
    void openLoan() {
        User lender = user("Lena", "+254700000001", "lena@example.com", "1111111");
        lender.markKycVerified();
        User borrower = user("Ben", "+254700000002", "ben@example.com", "2222222");

        LoanOffer offer = new LoanOffer(lender, new OfferTerms("Starter loan", "For testing",
                money(100), money(5000), money(10000), money(10), 1, 12));
        LoanApplication application = new LoanApplication(offer, borrower, money(1000), 6, "School fees", START);
        loan = application.approve(lender, START);
    }

    @Test
    void newLoanIsActiveWithPrincipalPlusInterest() {
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        assertThat(loan.getBalance()).isEqualByComparingTo("1100");
        assertThat(loan.getDueDate()).isEqualTo(START.plusMonths(6));
    }

    @Nested
    class Active {

        @Test
        void partRepaymentReducesBalanceAndStaysActive() {
            pay(400);
            assertThat(loan.getBalance()).isEqualByComparingTo("700");
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        }

        @Test
        void fullRepaymentCompletesTheLoan() {
            pay(1100);
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.COMPLETED);
        }

        @Test
        void overpaymentIsRefusedAndNothingChanges() {
            assertRefused(() -> pay(1101), "OVERPAYMENT");
            assertThat(loan.getBalance()).isEqualByComparingTo("1100");
        }

        @Test
        void canBecomeOverdue() {
            loan.markOverdue();
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.OVERDUE);
        }

        @Test
        void cannotDefaultBeforeBeingOverdue() {
            assertRefused(loan::markDefaulted, "INVALID_LOAN_STATE");
        }
    }

    @Nested
    class Overdue {

        @BeforeEach
        void makeOverdue() {
            loan.markOverdue();
        }

        @Test
        void repaymentIsStillAccepted() {
            pay(100);
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.OVERDUE);
        }

        @Test
        void fullRepaymentCompletesTheLoan() {
            pay(1100);
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.COMPLETED);
        }

        @Test
        void canDefault() {
            loan.markDefaulted();
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.DEFAULTED);
        }

        @Test
        void cannotBeMarkedOverdueAgain() {
            assertRefused(loan::markOverdue, "INVALID_LOAN_STATE");
        }
    }

    @Nested
    class Completed {

        @Test
        void refusesEveryAction() {
            pay(1100);
            assertRefused(() -> pay(1), "INVALID_LOAN_STATE");
            assertRefused(loan::markOverdue, "INVALID_LOAN_STATE");
            assertRefused(loan::markDefaulted, "INVALID_LOAN_STATE");
        }
    }

    @Nested
    class Defaulted {

        @Test
        void refusesEveryAction() {
            loan.markOverdue();
            loan.markDefaulted();
            assertRefused(() -> pay(1), "INVALID_LOAN_STATE");
            assertRefused(loan::markOverdue, "INVALID_LOAN_STATE");
            assertRefused(loan::markDefaulted, "INVALID_LOAN_STATE");
        }
    }

    @Test
    void stateIsRebuiltFromTheStoredStatusAfterLoading() {
        loan.markOverdue();
        ReflectionTestUtils.setField(loan, "state", null);         // as if just loaded by JPA
        ReflectionTestUtils.invokeMethod(loan, "restoreState");    // what @PostLoad does

        loan.markDefaulted();                                      // only OverdueState allows this
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.DEFAULTED);
    }

    // ---------- helpers ----------

    private void pay(int amount) {
        loan.recordRepayment(new Repayment(loan, money(amount), START.plusDays(10)));
    }

    private static void assertRefused(Runnable action, String errorCode) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(errorCode));
    }

    private static BigDecimal money(int amount) {
        return BigDecimal.valueOf(amount);
    }

    /** Users get their id from the database; set one here because the rules compare ids. */
    private static User user(String name, String phone, String email, String idNumber) {
        User user = new User(name, "Test", new NationalId(idNumber), AccountType.BORROWER,
                new PhoneNumber(phone), new Email(email), "hash");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
