package group.lendme.transaction;

import group.lendme.loan.Loan;
import group.lendme.loan.TestLoans;
import group.lendme.repayment.Repayment;
import group.lendme.transaction.dto.TransactionResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.UUID;

import static group.lendme.loan.TestLoans.money;
import static org.assertj.core.api.Assertions.assertThat;

/** A loan is money from lender to borrower; a repayment is money back. */
class TransactionTest {

    private static final LocalDate START = LocalDate.of(2026, 1, 10);

    private final Loan loan = TestLoans.openLoan(START);
    private final UUID borrowerId = loan.getBorrower().getId();
    private final UUID lenderId = loan.getLender().getId();

    @Test
    void disbursementGoesFromLenderToBorrower() {
        Transaction t = Transaction.disbursementOf(loan, START);

        assertThat(t.type()).isEqualTo(TransactionType.DISBURSEMENT);
        assertThat(t.amount()).isEqualByComparingTo("1000");
        assertThat(t.isIncomingFor(borrowerId)).isTrue();
        assertThat(t.isIncomingFor(lenderId)).isFalse();
    }

    @Test
    void repaymentGoesFromBorrowerToLender() {
        Repayment repayment = new Repayment(loan, money(300), START.plusDays(5), TestLoans.receipt());
        ReflectionTestUtils.setField(repayment, "id", UUID.randomUUID());

        Transaction t = Transaction.of(repayment);

        assertThat(t.type()).isEqualTo(TransactionType.REPAYMENT);
        assertThat(t.date()).isEqualTo(START.plusDays(5));
        assertThat(TransactionResponse.forUser(t, lenderId).direction()).isEqualTo(TransactionResponse.Direction.IN);
        assertThat(TransactionResponse.forUser(t, borrowerId).direction()).isEqualTo(TransactionResponse.Direction.OUT);
        assertThat(TransactionResponse.forAdmin(t).direction()).isNull();
    }
}
