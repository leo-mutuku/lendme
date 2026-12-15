package group.lendme.loan;

/** Final state: the borrower failed to repay. Overrides nothing, so every action is refused. */
class DefaultedState implements LoanState {

    @Override
    public LoanStatus status() {
        return LoanStatus.DEFAULTED;
    }
}
