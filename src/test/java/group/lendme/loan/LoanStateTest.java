package group.lendme.loan;

import group.lendme.common.exception.BusinessRuleException;
import group.lendme.repayment.Repayment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static group.lendme.loan.TestLoans.money;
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
        loan = TestLoans.openLoan(START);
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

    @Nested
    class CheckDueDate {

        private static final int DEFAULT_AFTER_DAYS = 30;

        @Test
        void activeLoanStaysActiveUpToAndOnTheDueDate() {
            loan.checkDueDate(loan.getDueDate(), DEFAULT_AFTER_DAYS);
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        }

        @Test
        void activeLoanBecomesOverdueTheDayAfterTheDueDate() {
            loan.checkDueDate(loan.getDueDate().plusDays(1), DEFAULT_AFTER_DAYS);
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.OVERDUE);
        }

        @Test
        void overdueLoanDefaultsOnlyAfterTheGracePeriod() {
            loan.markOverdue();

            loan.checkDueDate(loan.getDueDate().plusDays(DEFAULT_AFTER_DAYS), DEFAULT_AFTER_DAYS);
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.OVERDUE);

            loan.checkDueDate(loan.getDueDate().plusDays(DEFAULT_AFTER_DAYS + 1), DEFAULT_AFTER_DAYS);
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.DEFAULTED);
        }

        @Test
        void finishedLoansIgnoreTheDate() {
            pay(1100);
            loan.checkDueDate(loan.getDueDate().plusYears(1), DEFAULT_AFTER_DAYS);
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.COMPLETED);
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
        loan.recordRepayment(new Repayment(loan, money(amount), START.plusDays(10), TestLoans.receipt()));
    }

    private static void assertRefused(Runnable action, String errorCode) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(errorCode));
    }
}
