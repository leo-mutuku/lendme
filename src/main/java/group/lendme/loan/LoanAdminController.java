package group.lendme.loan;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Admin-only tools for loans (ADMIN role, see SecurityConfig). */
@RestController
@RequestMapping("/admin/loans")
@RequiredArgsConstructor
@Tag(name = "Admin: loans")
public class LoanAdminController {

    private final LoanStatusJob loanStatusJob;

    public record StatusCheckResult(LocalDate date, int loansChanged) {}

    @PostMapping("/status-check")
    @Operation(summary = "Run the daily loan status check now",
            description = "Optionally for another date, e.g. to show a loan becoming overdue in a demo.")
    public StatusCheckResult runStatusCheck(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate day = date != null ? date : loanStatusJob.today();
        return new StatusCheckResult(day, loanStatusJob.run(day));
    }
}
