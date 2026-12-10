package group.lendme.notification;

import group.lendme.loan.LoanStatus;
import group.lendme.loan.LoanStatusChangedEvent;
import group.lendme.loan.LoanStatusChangedEvent.Person;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class LoanStatusNotifierTest {

    private final EmailService emailService = mock(EmailService.class);
    private final LoanStatusNotifier notifier = new LoanStatusNotifier(emailService);

    private final LoanStatusChangedEvent event = new LoanStatusChangedEvent(UUID.randomUUID(), LoanStatus.OVERDUE,
            new BigDecimal("1100"), LocalDate.of(2027, 7, 1),
            new Person("Ben", "ben@example.com"), new Person("Lena", "lena@example.com"));

    @Test
    void emailsBothBorrowerAndLender() {
        notifier.onLoanStatusChanged(event);

        verify(emailService).sendLoanStatusChanged(eq("ben@example.com"), eq("Ben"), eq(LoanStatus.OVERDUE), any(), any());
        verify(emailService).sendLoanStatusChanged(eq("lena@example.com"), eq("Lena"), eq(LoanStatus.OVERDUE), any(), any());
    }

    @Test
    void aFailedEmailDoesNotStopTheOtherOne() {
        doThrow(new RuntimeException("SMTP down"))
                .when(emailService).sendLoanStatusChanged(eq("ben@example.com"), any(), any(), any(), any());

        notifier.onLoanStatusChanged(event);

        verify(emailService).sendLoanStatusChanged(eq("lena@example.com"), any(), any(), any(), any());
    }
}
