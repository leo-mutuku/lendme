package group.lendme.loan;

import group.lendme.repayment.Repayment;

import java.time.LocalDate;

/** Money is out and repayments are expected. */
class ActiveState implements LoanState {

    @Override
    public LoanStatus status() {
        return LoanStatus.ACTIVE;
    }

    @Override
    public void recordRepayment(Loan loan, Repayment repayment) {
        loan.reduceBalance(repayment.getAmount());
        if (loan.isFullyPaid()) {
            loan.setState(new CompletedState());
        }
    }

    @Override
    public void markOverdue(Loan loan) {
        loan.setState(new OverdueState());
    }

    /** The day after the due date, an unpaid active loan becomes overdue. */
    @Override
    public void checkDueDate(Loan loan, LocalDate today, int defaultAfterDays) {
        if (today.isAfter(loan.getDueDate())) {
            markOverdue(loan);
        }
    }
}
