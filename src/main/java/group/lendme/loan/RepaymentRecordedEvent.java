package group.lendme.loan;

import group.lendme.loan.LoanStatusChangedEvent.Person;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Published by LoanService.repay after a borrower pays (Observer pattern).
 * Plain values only, copied while the loan is loaded, so listeners can run after the transaction.
 *
 * @param balanceAfter what is still owed after this payment
 * @param statusAfter  COMPLETED when this payment cleared the loan
 */
public record RepaymentRecordedEvent(
        UUID loanId,
        BigDecimal amount,
        LocalDate paidOn,
        BigDecimal balanceAfter,
        LoanStatus statusAfter,
        String borrowerName,
        Person lender
) {
    public static RepaymentRecordedEvent of(Loan loan, BigDecimal amount, LocalDate paidOn) {
        String lenderEmail = loan.getLender().getEmail() == null ? null : loan.getLender().getEmail().value();
        return new RepaymentRecordedEvent(loan.getId(), amount, paidOn, loan.getBalance(), loan.getStatus(),
                loan.getBorrower().getFullName(),
                new Person(loan.getLender().getFirstName(), lenderEmail));
    }
}
