// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Figures for the borrower's overview page. */
public record BorrowerDashboard(
        BigDecimal totalBorrowed,
        int loansCount,
        BigDecimal outstanding,
        NextRepayment nextRepayment,     // null when nothing is due
        int onTimeRate,
        BigDecimal repaid,
        int percentRepaid,
        long applicationsAwaitingDecision,
        long openOffers,
        List<LoanRow> loans
) {
    /** The whole balance of the loan due first (loans are repaid by their due date). */
    public record NextRepayment(BigDecimal amount, LocalDate date, String loan) {}
}
