// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.dashboard.dto;

import group.lendme.loan.Loan;
import group.lendme.loan.LoanStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** One line of the "your loans" table on a dashboard. */
public record LoanRow(
        UUID id,
        String offerTitle,
        String counterparty,      // the lender for a borrower, the borrower for a lender
        BigDecimal principal,
        BigDecimal balance,
        LocalDate dueDate,
        LoanStatus status
) {
    // Abstraction lets callers choose a viewpoint without looking up the other party.
    public static LoanRow forBorrower(Loan loan) {
        return of(loan, loan.getLender().getFullName());
    }

    public static LoanRow forLender(Loan loan) {
        return of(loan, loan.getBorrower().getFullName());
    }

    private static LoanRow of(Loan loan, String counterparty) {
        return new LoanRow(loan.getId(), loan.getApplication().getOffer().getTitle(), counterparty,
                loan.getPrincipal(), loan.getBalance(), loan.getDueDate(), loan.getStatus());
    }
}
