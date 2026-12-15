// LendMe integration authored by Wilson Mutua.
package group.lendme.report.dto;

import group.lendme.loan.LoanStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * The admin report for a period: loans that started in it, grouped by their status today,
 * and what happened month by month.
 */
public record PortfolioReport(
        LocalDate from,
        LocalDate to,
        Totals totals,
        List<StatusRow> byStatus,
        List<MonthRow> months
) {
    public record Totals(int loans, BigDecimal lent, BigDecimal repaid, BigDecimal outstanding,
                         BigDecimal overdue, int percentRepaid, long newMembers) {}

    /** Loans of the period that are now in this status. */
    public record StatusRow(LoanStatus status, int loans, BigDecimal lent, BigDecimal outstanding) {}

    /** Money lent out and repaid in one month, and how many joined. */
    public record MonthRow(YearMonth month, int newLoans, BigDecimal lent, BigDecimal repaid, long newMembers) {}
}
