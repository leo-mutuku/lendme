package group.lendme.loan.state;

import group.lendme.loan.LoanStatus;

/** Final state: the loan is fully repaid. No overrides, so every action is refused. */
public final class CompletedState implements LoanState {

    @Override public LoanStatus status() { return LoanStatus.COMPLETED; }
}
