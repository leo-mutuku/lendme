// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.notification;

import group.lendme.loan.LoanStatusChangedEvent;
import group.lendme.loan.LoanStatusChangedEvent.Person;
import group.lendme.loan.RepaymentRecordedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.stream.Stream;

/**
 * Observer: emails people about things that happen to their loans.
 * Listeners run after the transaction commits, so nothing is sent for a change
 * that was rolled back. A failed email is logged and never undoes the change.
 * Single responsibility keeps recipient selection here and message composition in EmailService.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoanNotifier {

    private final EmailService emailService;

    /** Status changed by the daily check (e.g. OVERDUE): tell the borrower and the lender. */
    @TransactionalEventListener
    public void onLoanStatusChanged(LoanStatusChangedEvent event) {
        Stream.of(event.borrower(), event.lender())
                .filter(person -> person.email() != null)
                .forEach(person -> send(person, event.loanId(), () -> emailService.sendLoanStatusChanged(
                        person.email(), person.firstName(), event.newStatus(), event.balance(), event.dueDate())));
    }

    /** A borrower paid: tell the lender. */
    @TransactionalEventListener
    public void onRepaymentRecorded(RepaymentRecordedEvent event) {
        Person lender = event.lender();
        if (lender.email() != null) {
            send(lender, event.loanId(), () -> emailService.sendRepaymentReceived(lender.email(), lender.firstName(),
                    event.borrowerName(), event.amount(), event.receipt(), event.balanceAfter(), event.statusAfter()));
        }
    }

    private void send(Person person, Object loanId, Runnable email) {
        try {
            email.run();
        } catch (RuntimeException e) {
            log.error("Could not email {} about loan {}", person.email(), loanId, e);
        }
    }
}
