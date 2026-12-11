// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

/** Figures for the lender's overview page. */
public record LenderDashboard(
        BigDecimal totalLent,
        int loansCount,
        BigDecimal outstandingPrincipal,
        BigDecimal expectedRepayments,
        BigDecimal overdueAmount,
        int overdueCount,
        BigDecimal repaid,
        int percentRepaid,
        long membersHelped,
        long requestsAwaiting,
        long requestsFromVerifiedMembers,
        List<LoanRow> loans
) {}
