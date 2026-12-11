package group.lendme.loan;

import group.lendme.loan.LoanStatusChangedEvent.Person;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RepaymentRecordedEvent(
        UUID loanId,
        BigDecimal amount,
        LocalDate paidOn,
        String receipt,
        BigDecimal balanceAfter,
        LoanStatus statusAfter,
        String borrowerName,
        Person lender
) {}
