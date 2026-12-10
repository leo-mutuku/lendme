package group.lendme.loan;

import group.lendme.repayment.Repayment;

/** Past the due date but still repayable. */
class OverdueState implements LoanState {

    @Override
    public LoanStatus status() {
        return LoanStatus.OVERDUE;
    }

    @Override
    public void recordRepayment(Loan loan, Repayment repayment) {
        loan.reduceBalance(repayment.getAmount());
        if (loan.isFullyPaid()) {
            loan.setState(new CompletedState());
        }
    }

    @Override
    public void markDefaulted(Loan loan) {
        loan.setState(new DefaultedState());
    }
}
