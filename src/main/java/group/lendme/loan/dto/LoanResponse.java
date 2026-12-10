package group.lendme.loan.dto;

import group.lendme.loan.Loan;
import group.lendme.loan.LoanStatus;
import group.lendme.repayment.Repayment;
import group.lendme.user.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record LoanResponse(
        UUID id,
        UUID applicationId,
        Party borrower,
        Party lender,
        BigDecimal principal,
        BigDecimal interestRatePercent,
        BigDecimal interestAmount,
        BigDecimal totalRepayable,
        BigDecimal balance,
        LocalDate dueDate,
        LoanStatus status,
        /** Oldest first. Empty in list views. */
        List<RepaymentLine> repayments
) {
    /** Only public details of a user. */
    public record Party(UUID id, String name) {
        static Party of(User u) { return new Party(u.getId(), u.getFullName()); }
    }

    public record RepaymentLine(UUID id, BigDecimal amount, LocalDate paidOn) {
        static RepaymentLine of(Repayment r) { return new RepaymentLine(r.getId(), r.getAmount(), r.getPaidOn()); }
    }

    public static LoanResponse from(Loan loan) {
        return from(loan, List.of());
    }

    public static LoanResponse from(Loan loan, List<Repayment> repayments) {
        return new LoanResponse(loan.getId(), loan.getApplication().getId(),
                Party.of(loan.getBorrower()), Party.of(loan.getLender()),
                loan.getPrincipal(), loan.getInterestRatePercent(), loan.getInterestAmount(),
                loan.getTotalRepayable(), loan.getBalance(), loan.getDueDate(), loan.getStatus(),
                repayments.stream().map(RepaymentLine::of).toList());
    }
}
