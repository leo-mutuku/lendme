package group.lendme.loan;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * «scheduled» Moves open loans along as dates pass (see the class diagram):
 * ACTIVE past its due date becomes OVERDUE, and OVERDUE still unpaid
 * lendme.loans.default-after-days later becomes DEFAULTED.
 *
 * The job does not decide anything itself: each loan's current state does
 * (LoanState.checkDueDate). Running it twice on the same day changes nothing.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoanStatusJob {

    private final LoanRepository loans;
    private final ApplicationEventPublisher events;
    private final LoanProperties props;

    /** Every day at the time set in lendme.loans.status-job-cron. */
    @Scheduled(cron = "${lendme.loans.status-job-cron}", zone = "${lendme.loans.zone}")
    @Transactional
    public void runDaily() {
        run(today());
    }

    /** Today's date in the configured time zone (lendme.loans.zone). */
    public LocalDate today() {
        return LocalDate.now(props.zone());
    }

    /**
     * Checks every open loan against the given date.
     * Public so an admin (and tests) can run it for any date.
     *
     * @return how many loans changed status
     */
    @Transactional
    public int run(LocalDate today) {
        int changed = 0;
        for (Loan loan : loans.findOpenLoans()) {
            LoanStatus before = loan.getStatus();
            loan.checkDueDate(today, props.defaultAfterDays());
            if (loan.getStatus() != before) {
                events.publishEvent(LoanStatusChangedEvent.of(loan));
                changed++;
            }
        }
        log.info("LoanStatusJob for {}: {} loan(s) changed status", today, changed);
        return changed;
    }
}
