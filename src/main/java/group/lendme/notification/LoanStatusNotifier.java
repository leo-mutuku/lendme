package group.lendme.notification;

import group.lendme.loan.LoanStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.stream.Stream;

/**
 * Observer: emails the borrower and the lender when a loan changes status.
 * Runs after the job's transaction commits, so no email is sent for a change
 * that was rolled back. A failed email is logged and does not stop the others.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoanStatusNotifier {

    private final EmailService emailService;

    @TransactionalEventListener
    public void onLoanStatusChanged(LoanStatusChangedEvent event) {
        Stream.of(event.borrower(), event.lender())
                .filter(person -> person.email() != null)
                .forEach(person -> notify(person, event));
    }

    private void notify(LoanStatusChangedEvent.Person person, LoanStatusChangedEvent event) {
        try {
            emailService.sendLoanStatusChanged(person.email(), person.firstName(),
                    event.newStatus(), event.balance(), event.dueDate());
        } catch (RuntimeException e) {
            log.error("Could not email {} about loan {}", person.email(), event.loanId(), e);
        }
    }
}
