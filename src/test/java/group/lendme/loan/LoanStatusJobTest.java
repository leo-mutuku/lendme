package group.lendme.loan;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** LoanStatusJob with real loans, a mocked repository and a mocked event publisher. */
class LoanStatusJobTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 1);

    private final LoanRepository loans = mock(LoanRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final LoanStatusJob job = new LoanStatusJob(loans, events,
            new LoanProperties(30, "0 5 0 * * *", ZoneId.of("Africa/Nairobi")));

    private Loan loan;

    @BeforeEach
    void setUp() {
        loan = TestLoans.openLoan(START);
        when(loans.findOpenLoans()).thenReturn(List.of(loan));
    }

    @Test
    void nothingChangesBeforeTheDueDate() {
        assertThat(job.run(loan.getDueDate())).isZero();
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        verifyNoInteractions(events);
    }

    @Test
    void marksOverdueTheDayAfterAndPublishesAnEvent() {
        assertThat(job.run(loan.getDueDate().plusDays(1))).isEqualTo(1);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.OVERDUE);
        ArgumentCaptor<LoanStatusChangedEvent> event = ArgumentCaptor.forClass(LoanStatusChangedEvent.class);
        verify(events).publishEvent(event.capture());
        assertThat(event.getValue().newStatus()).isEqualTo(LoanStatus.OVERDUE);
        assertThat(event.getValue().borrower().email()).isEqualTo("ben@example.com");
        assertThat(event.getValue().lender().email()).isEqualTo("lena@example.com");
    }

    @Test
    void runningTwiceOnTheSameDayChangesNothingTheSecondTime() {
        LocalDate dayAfterDue = loan.getDueDate().plusDays(1);
        job.run(dayAfterDue);

        assertThat(job.run(dayAfterDue)).isZero();
        verify(events, times(1)).publishEvent(any(LoanStatusChangedEvent.class));
    }

    @Test
    void defaultsAfterThirtyDaysOverdue() {
        job.run(loan.getDueDate().plusDays(1));
        job.run(loan.getDueDate().plusDays(31));

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.DEFAULTED);
        verify(events, times(2)).publishEvent(any(LoanStatusChangedEvent.class));
    }
}
