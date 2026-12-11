package group.lendme.loan;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record LoanStatusChangedEvent(
        UUID loanId,
        LoanStatus newStatus,
        BigDecimal balance,
        LocalDate dueDate,
        Person borrower,
        Person lender
) {
    public record Person(String firstName, String email) {}
}
