package group.lendme.loan;

import group.lendme.common.exception.BusinessRuleException;
import group.lendme.repayment.Repayment;

import java.time.LocalDate;

/**
 * State pattern: what a Loan may do depends on the state it is in.
 *
 * Loan forwards each action to its current state. The state either changes
 * the loan (Loan.reduceBalance, Loan.setState) or refuses the action.
 * By default every action is refused; each state overrides only what it allows.
 *
 * Package-private, like the state classes: only Loan and its states use it.
 */
interface LoanState {

    /** The value stored in loans.status for this state. */
    LoanStatus status();

    default void recordRepayment(Loan loan, Repayment repayment) {
        throw notAllowed("record a repayment on");
    }

    default void markOverdue(Loan loan) {
        throw notAllowed("mark overdue");
    }

    default void markDefaulted(Loan loan) {
        throw notAllowed("mark defaulted");
    }

    /**
     * Called every day by LoanStatusJob. Each state decides whether the date
     * moves the loan on; by default nothing happens (completed or defaulted loans).
     */
    default void checkDueDate(Loan loan, LocalDate today, int defaultAfterDays) {
    }

    private BusinessRuleException notAllowed(String action) {
        return new BusinessRuleException("INVALID_LOAN_STATE",
                "Cannot " + action + " a loan that is " + status());
    }
}
