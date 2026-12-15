// LendMe integration authored by Wilson Mutua.
package group.lendme.transaction;

import group.lendme.payment.PaymentReceipt;
import group.lendme.loan.Loan;
import group.lendme.repayment.Repayment;
import group.lendme.user.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * One movement of money between two members. Not stored on its own: it is a read-only
 * view over what is stored (a Loan is a disbursement, a Repayment is a repayment).
 * Payments are simulated; no money really moves.
 *
 * Immutable (record). Built only through the two factory methods.
 */
public record Transaction(UUID id, TransactionType type, LocalDate date, BigDecimal amount,
                          Loan loan, User from, User to, PaymentReceipt receipt) {

    public Transaction {
        Objects.requireNonNull(id);
        Objects.requireNonNull(type);
        Objects.requireNonNull(amount);
    }

    /** The principal paid out by the lender to the borrower when the loan started. */
    public static Transaction disbursementOf(Loan loan, LocalDate startDate) {
        return new Transaction(loan.getId(), TransactionType.DISBURSEMENT, startDate, loan.getPrincipal(),
                loan, loan.getLender(), loan.getBorrower(), loan.getDisbursementReceipt());
    }

    /** A repayment from the borrower to the lender. */
    public static Transaction of(Repayment repayment) {
        Loan loan = repayment.getLoan();
        return new Transaction(repayment.getId(), TransactionType.REPAYMENT, repayment.getPaidOn(),
                repayment.getAmount(), loan, loan.getBorrower(), loan.getLender(), repayment.getReceipt());
    }

    /** Did this money come in to the user? (Otherwise it went out.) */
    public boolean isIncomingFor(UUID userId) {
        return to.getId().equals(userId);
    }
}
