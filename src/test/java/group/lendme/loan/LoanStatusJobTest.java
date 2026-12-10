package group.lendme.loan;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/** The job only decides when to run; it hands the work to the LoanService interface. */
class LoanStatusJobTest {

    private final LoanService loanService = mock(LoanService.class);
    private final LoanStatusJob job = new LoanStatusJob(loanService,
            new LoanProperties(30, "0 5 0 * * *", ZoneId.of("Africa/Nairobi")));

    @Test
    void runPassesTheDateToTheService() {
        LocalDate day = LocalDate.of(2027, 3, 1);
        when(loanService.checkDueDates(day)).thenReturn(2);

        assertThat(job.run(day)).isEqualTo(2);
    }

    @Test
    void dailyRunUsesTodayInNairobi() {
        job.runDaily();
        verify(loanService).checkDueDates(LocalDate.now(ZoneId.of("Africa/Nairobi")));
    }
}
