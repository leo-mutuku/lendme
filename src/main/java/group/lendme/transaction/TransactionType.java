package group.lendme.transaction;

/** The two ways money moves on LendMe (simulated: there is no payment gateway). */
public enum TransactionType {
    /** Lender to borrower, when an application is approved and the loan starts. */
    DISBURSEMENT,
    /** Borrower to lender, paying back part or all of a loan. */
    REPAYMENT
}
