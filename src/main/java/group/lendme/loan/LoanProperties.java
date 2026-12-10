package group.lendme.loan;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

/**
 * Loan settings from application.yaml (lendme.loans.*).
 *
 * @param defaultAfterDays  days an overdue loan may stay unpaid before it is DEFAULTED
 * @param statusJobCron     when LoanStatusJob runs (Spring cron: sec min hour day month weekday)
 * @param zone              time zone used for the cron and for "today"
 */
@Validated
@ConfigurationProperties(prefix = "lendme.loans")
public record LoanProperties(
        @Min(0) int defaultAfterDays,
        @NotBlank String statusJobCron,
        ZoneId zone
) {}
