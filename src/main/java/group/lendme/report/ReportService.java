// LendMe integration authored by Wilson Mutua.
package group.lendme.report;

import group.lendme.report.dto.PortfolioReport;

import java.time.LocalDate;

/**
 * Admin reports. ReportController depends on this interface; ReportServiceImpl is the implementation.
 */
public interface ReportService {

    /** Loans, repayments and new members between two dates (both included). */
    PortfolioReport portfolio(LocalDate from, LocalDate to);
}
