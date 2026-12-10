package group.lendme.loan;

import group.lendme.user.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Published when LoanStatusJob moves a loan to a new status (Observer pattern):
 * the job doesn't know who reacts; listeners such as LoanStatusNotifier do.
 *
 * Holds plain values copied while the loan is loaded, so listeners that run
 * after the transaction never touch lazy-loaded entities.
 */
public record LoanStatusChangedEvent(
        UUID loanId,
        LoanStatus newStatus,
        BigDecimal balance,
        LocalDate dueDate,
        Person borrower,
        Person lender
) {
    public record Person(String firstName, String email) {}

    public static LoanStatusChangedEvent of(Loan loan) {
        return new LoanStatusChangedEvent(loan.getId(), loan.getStatus(), loan.getBalance(), loan.getDueDate(),
                new Person(loan.getBorrower().getFirstName(), emailOf(loan.getBorrower())),
                new Person(loan.getLender().getFirstName(), emailOf(loan.getLender())));
    }

    private static String emailOf(User user) {
        return user.getEmail() == null ? null : user.getEmail().value();
    }
}
