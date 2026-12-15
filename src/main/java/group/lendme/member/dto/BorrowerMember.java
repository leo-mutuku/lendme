// LendMe integration authored by Wilson Mutua.
package group.lendme.member.dto;

import group.lendme.dashboard.LoanPortfolio;
import group.lendme.loan.LoanStatus;
import group.lendme.loan.application.LoanApplication;
import group.lendme.user.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * A member as one lender sees them: someone who borrowed from this lender or sent a
 * request to one of their offers. Only what happened with this lender is counted.
 *
 * @param requestsAwaiting requests still waiting for this lender's decision
 * @param standing         the most serious status of their loans with this lender; null if none yet
 */
public record BorrowerMember(
        UUID id,
        String firstName,
        String lastName,
        boolean kycVerified,
        int requestsCount,
        long requestsAwaiting,
        LocalDate lastRequestOn,
        int loansCount,
        BigDecimal totalLent,
        BigDecimal outstanding,
        BigDecimal repaid,
        int percentRepaid,
        int onTimeRate,
        LoanStatus standing
) {
    public static BorrowerMember of(User member, List<LoanApplication> requests, LoanPortfolio loans) {
        return new BorrowerMember(
                member.getId(),
                member.getFirstName(),
                member.getLastName(),
                member.isKycVerified(),
                requests.size(),
                requests.stream().filter(r -> r.getStatus().awaitsDecision()).count(),
                requests.stream().map(LoanApplication::getSubmittedOn).max(Comparator.naturalOrder()).orElse(null),
                loans.count(),
                loans.totalPrincipal(),
                loans.outstanding(),
                loans.repaid(),
                loans.percentRepaid(),
                loans.onTimeRate(),
                loans.standing().orElse(null));
    }
}
