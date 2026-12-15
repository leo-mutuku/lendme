package group.lendme.repayment;

import group.lendme.payment.PaymentReceipt;
import group.lendme.loan.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface RepaymentRepository extends JpaRepository<Repayment, UUID> {

    List<Repayment> findByLoanIdOrderByPaidOnAsc(UUID loanId);

    List<Repayment> findByLoanIn(Collection<Loan> loans);

    boolean existsByReceipt(PaymentReceipt receipt);

    /** Repayments made in a period (reports). */
    List<Repayment> findByPaidOnBetween(LocalDate from, LocalDate to);
}
