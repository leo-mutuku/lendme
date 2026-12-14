package group.lendme.loan.application;

/**
 * Steps of a loan REQUEST. Only APPROVED produces a Loan.
 *
 *   SUBMITTED ──startReview──▶ UNDER_REVIEW
 *       │                          │
 *       ├──approve / reject────────┴──▶ APPROVED | REJECTED
 *       └──withdraw──▶ WITHDRAWN
 */
public enum ApplicationStatus {
    /** Waiting for the offer's lender. */
    SUBMITTED,
    /** The lender is looking at it; the borrower can no longer withdraw. */
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    /** Cancelled by the borrower before review. */
    WITHDRAWN;

    /** The lender may still approve or reject. Review is optional, so SUBMITTED counts too. */
    public boolean awaitsDecision() {
        return this == SUBMITTED || this == UNDER_REVIEW;
    }

    /** The borrower may cancel only before the lender starts reviewing. */
    public boolean canWithdraw() {
        return this == SUBMITTED;
    }
}
