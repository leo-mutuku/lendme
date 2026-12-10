package group.lendme.loan;

import group.lendme.repayment.Repayment;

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
}
