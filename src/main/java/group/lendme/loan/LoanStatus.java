package group.lendme.loan;

/**
 * The state of a loan as stored in loans.status. The behaviour of each status
 * lives in its LoanState class; toState() connects the two when a loan is loaded.
 * Request steps (submitted, approved, rejected) are in ApplicationStatus.
 */
public enum LoanStatus {
    ACTIVE,
    OVERDUE,
    COMPLETED,
    DEFAULTED;

    /** Repayments are still expected. */
    public boolean isOpen() {
        return this == ACTIVE || this == OVERDUE;
    }

    LoanState toState() {
        return switch (this) {
            case ACTIVE -> new ActiveState();
            case OVERDUE -> new OverdueState();
            case COMPLETED -> new CompletedState();
            case DEFAULTED -> new DefaultedState();
        };
    }
}
