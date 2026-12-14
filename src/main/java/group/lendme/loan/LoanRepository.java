package group.lendme.loan;

import group.lendme.payment.PaymentReceipt;
import group.lendme.user.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoanRepository extends JpaRepository<Loan, UUID> {

    Optional<Loan> findByApplicationId(UUID applicationId);

    List<Loan> findByBorrowerId(UUID borrowerId);   // "my borrowings"

    List<Loan> findByLenderId(UUID lenderId);       // "my lendings"

    @Query("select l from Loan l where l.borrower.id = :userId or l.lender.id = :userId")
    List<Loan> findAllInvolving(UUID userId);       // both

    /**
     * The loans a session sees: as BORROWER the ones borrowed, as LENDER the ones lent,
     * without a mode both. Used for "my loans" and "my transactions".
     */
    default List<Loan> findForMode(UUID userId, AccountType mode) {
        if (mode == null) {
            return findAllInvolving(userId);
        }
        return switch (mode) {
            case BORROWER -> findByBorrowerId(userId);
            case LENDER -> findByLenderId(userId);
        };
    }

    boolean existsByDisbursementReceipt(PaymentReceipt receipt);

    /** Loans that started in a period (reports). */
    List<Loan> findByCreatedAtBetween(Instant from, Instant to);

    /** Loans that still expect repayments (ACTIVE or OVERDUE), checked daily by LoanStatusJob. */
    @Query("select l from Loan l where l.status in (group.lendme.loan.LoanStatus.ACTIVE, group.lendme.loan.LoanStatus.OVERDUE)")
    List<Loan> findOpenLoans();
}
