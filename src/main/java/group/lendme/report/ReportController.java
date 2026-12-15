// LendMe integration authored by Wilson Mutua.
package group.lendme.report;

import group.lendme.report.dto.PortfolioReport;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Served at /api/v1/admin/reports. /admin/** needs the ADMIN role (SecurityConfig). */
@RestController
@RequiredArgsConstructor
@Tag(name = "Admin: reports", description = "Portfolio report for a period")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/admin/reports/portfolio")
    @Operation(summary = "Portfolio report", description = "Loans started, repayments and new members between two dates.")
    public PortfolioReport portfolio(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.portfolio(from, to);
    }
}
