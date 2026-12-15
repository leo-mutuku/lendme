package group.lendme.repayment;

import group.lendme.loan.Loan;
import group.lendme.payment.PaymentReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface RepaymentRepository extends JpaRepository<Repayment, UUID> {

    List<Repayment> findByLoanIdOrderByPaidOnAsc(UUID loanId);

    List<Repayment> findByLoanIn(Collection<Loan> loans);

    boolean existsByReceipt(PaymentReceipt receipt);

    List<Repayment> findByPaidOnBetween(LocalDate from, LocalDate to);
}
