package group.lendme.loan.state;

import group.lendme.loan.LoanStatus;

/** Past the due date but still repayable. */
public final class OverdueState implements LoanState {

    @Override public LoanStatus status() { return LoanStatus.OVERDUE; }

    @Override public LoanStatus onRepayment(boolean fullyPaid) {
        return fullyPaid ? LoanStatus.COMPLETED : LoanStatus.OVERDUE;
    }

    @Override public LoanStatus onDefault() { return LoanStatus.DEFAULTED; }
}
