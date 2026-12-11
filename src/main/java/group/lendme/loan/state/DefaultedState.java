package group.lendme.loan.state;

import group.lendme.loan.LoanStatus;

/** Final state: the borrower failed to repay. No overrides, so every action is refused. */
public final class DefaultedState implements LoanState {

    @Override public LoanStatus status() { return LoanStatus.DEFAULTED; }
}
