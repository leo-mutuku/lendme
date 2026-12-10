package group.lendme.loan;

/** Final state: the loan is fully repaid. Overrides nothing, so every action is refused. */
class CompletedState implements LoanState {

    @Override
    public LoanStatus status() {
        return LoanStatus.COMPLETED;
    }
}
