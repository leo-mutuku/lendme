// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.dashboard.dto;

import group.lendme.transaction.dto.TransactionResponse;
import group.lendme.user.dto.MemberResponse;

import java.math.BigDecimal;
import java.util.List;

/** Figures for the admin overview page. */
public record AdminDashboard(
        long members,
        long borrowers,
        long lenders,
        BigDecimal totalDisbursed,
        int loansCount,
        BigDecimal outstanding,
        BigDecimal overdueAmount,
        int overdueRate,
        List<MemberResponse> awaitingVerification,
        List<TransactionResponse> latestTransactions
) {}
