// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.notification;

import group.lendme.loan.LoanStatus;
import group.lendme.loan.LoanStatusChangedEvent;
import group.lendme.loan.LoanStatusChangedEvent.Person;
import group.lendme.loan.RepaymentRecordedEvent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class LoanNotifierTest {

    // Dependency inversion lets these tests observe the notices through the EmailService contract.
    private final EmailService emailService = mock(EmailService.class);
    private final LoanNotifier notifier = new LoanNotifier(emailService);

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

    @Test
    void repaymentEmailsOnlyTheLender() {
        notifier.onRepaymentRecorded(new RepaymentRecordedEvent(UUID.randomUUID(), new BigDecimal("300"),
                LocalDate.of(2027, 2, 1), "M-Pesa SLK4H7X2PQ", new BigDecimal("800"), LoanStatus.ACTIVE,
                "Ben Test", new Person("Lena", "lena@example.com")));

        verify(emailService).sendRepaymentReceived("lena@example.com", "Lena", "Ben Test",
                new BigDecimal("300"), "M-Pesa SLK4H7X2PQ", new BigDecimal("800"), LoanStatus.ACTIVE);
        verifyNoMoreInteractions(emailService);
    }
}
