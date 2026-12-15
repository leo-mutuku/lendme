package group.lendme.loan;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * «scheduled» Moves open loans along as dates pass (see the class diagram):
 * ACTIVE past its due date becomes OVERDUE, and OVERDUE still unpaid
 * lendme.loans.default-after-days later becomes DEFAULTED.
 *
 * Only says WHEN; the work is in LoanService.checkDueDates, and each loan's
 * state decides what the date means for it.
 */
@Component
@RequiredArgsConstructor
public class LoanStatusJob {

    private final LoanService loanService;
    private final LoanProperties props;

    /** Every day at the time set in lendme.loans.status-job-cron. */
    @Scheduled(cron = "${lendme.loans.status-job-cron}", zone = "${lendme.loans.zone}")
    public void runDaily() {
        run(today());
    }

    /** @return how many loans changed status */
    public int run(LocalDate today) {
        return loanService.checkDueDates(today);
    }

    /** Today's date in the configured time zone (lendme.loans.zone). */
    public LocalDate today() {
        return LocalDate.now(props.zone());
    }
}
