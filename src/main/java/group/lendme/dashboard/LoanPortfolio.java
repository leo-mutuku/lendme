// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.dashboard;

import group.lendme.loan.Loan;
import group.lendme.loan.LoanStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * A group of loans that can answer questions about itself: how much was lent,
 * how much is still owed, how much is overdue. The dashboards only decide which
 * loans go in (a borrower's, a lender's, or all of them).
 *
 * Loans are repaid in one amount by the due date (flat interest), so "what is due next"
 * is the balance of the open loan with the earliest due date.
 */
public final class LoanPortfolio {

    private final List<Loan> loans;

    public LoanPortfolio(List<Loan> loans) {
        // Encapsulation fixes portfolio membership even if the caller edits the original list.
        this.loans = List.copyOf(loans);
    }

    public int count() {
        return loans.size();
    }

    /** Money paid out: the sum of the principals. */
    public BigDecimal totalPrincipal() {
        return sum(loans, Loan::getPrincipal);
    }

    /** Still to be repaid (principal + interest) on ACTIVE and OVERDUE loans. */
    public BigDecimal outstanding() {
        return sum(open(), Loan::getBalance);
    }

    /** The principal part of what is outstanding: each balance times its loan's principal share. */
    public BigDecimal outstandingPrincipal() {
        return open().stream()
                .map(loan -> loan.getBalance().multiply(loan.getPrincipal())
                        .divide(loan.getTotalRepayable(), 2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal overdueAmount() {
        return sum(withStatus(LoanStatus.OVERDUE), Loan::getBalance);
    }

    public int overdueCount() {
        return withStatus(LoanStatus.OVERDUE).size();
    }

    /** Everything repaid so far, on every loan. */
    public BigDecimal repaid() {
        return sum(loans, Loan::getTotalRepayable).subtract(sum(loans, Loan::getBalance));
    }

    /** Repaid as a whole percentage of everything that has to be repaid. */
    public int percentRepaid() {
        return percent(repaid(), sum(loans, Loan::getTotalRepayable));
    }

    /** Overdue as a whole percentage of what is outstanding. */
    public int percentOverdue() {
        return percent(overdueAmount(), outstanding());
    }

    /** Share of loans that never went overdue or defaulted (100 when there are none). */
    public int onTimeRate() {
        if (loans.isEmpty()) return 100;
        long late = loans.stream()
                .filter(loan -> loan.getStatus() == LoanStatus.OVERDUE || loan.getStatus() == LoanStatus.DEFAULTED)
                .count();
        return (int) Math.round(100.0 * (loans.size() - late) / loans.size());
    }

    /** The open loan that is due first. */
    public Optional<Loan> nextDue() {
        return open().stream().min(Comparator.comparing(Loan::getDueDate));
    }

    /**
     * The most serious status among the loans: DEFAULTED, then OVERDUE, then ACTIVE,
     * then COMPLETED (everything repaid). Empty when there are no loans.
     */
    public Optional<LoanStatus> standing() {
        return Stream.of(LoanStatus.DEFAULTED, LoanStatus.OVERDUE, LoanStatus.ACTIVE, LoanStatus.COMPLETED)
                .filter(status -> !withStatus(status).isEmpty())
                .findFirst();
    }

    /** How many different borrowers these loans went to. */
    public long borrowerCount() {
        return loans.stream().map(loan -> loan.getBorrower().getId()).distinct().count();
    }

    /** The most recent loans first (by due date), at most {@code limit}. */
    public List<Loan> latest(int limit) {
        return loans.stream().sorted(Comparator.comparing(Loan::getDueDate).reversed()).limit(limit).toList();
    }

    private List<Loan> open() {
        return filter(loan -> loan.getStatus().isOpen());
    }

    private List<Loan> withStatus(LoanStatus status) {
        return filter(loan -> loan.getStatus() == status);
    }

    private List<Loan> filter(Predicate<Loan> rule) {
        return loans.stream().filter(rule).toList();
    }

    private static BigDecimal sum(List<Loan> list, Function<Loan, BigDecimal> amount) {
        return list.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static int percent(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) return 0;
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 0, RoundingMode.HALF_UP).intValue();
    }
}
