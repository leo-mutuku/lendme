// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.dashboard;

import group.lendme.loan.Loan;
import group.lendme.loan.LoanStatus;
import group.lendme.loan.TestLoans;
import group.lendme.repayment.Repayment;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static group.lendme.loan.TestLoans.money;
import static org.assertj.core.api.Assertions.assertThat;

/** Each test loan: principal 1000 + 10% interest = 1100 to repay, due 6 months after start. */
class LoanPortfolioTest {

    private static final LocalDate START = LocalDate.of(2026, 1, 1);

    @Test
    void emptyPortfolioHasNothingOwedAndAPerfectRecord() {
        LoanPortfolio none = new LoanPortfolio(List.of());

        assertThat(none.totalPrincipal()).isEqualByComparingTo("0");
        assertThat(none.percentRepaid()).isZero();
        assertThat(none.onTimeRate()).isEqualTo(100);
        assertThat(none.nextDue()).isEmpty();
        assertThat(none.standing()).isEmpty();
    }

    @Test
    void addsUpWhatWasLentRepaidAndStillOwed() {
        // Encapsulation lets the loan update its balance and status through domain operations.
        Loan partlyRepaid = TestLoans.openLoan(START);
        partlyRepaid.recordRepayment(new Repayment(partlyRepaid, money(550), START.plusDays(10), TestLoans.receipt()));
        Loan overdue = TestLoans.openLoan(START.plusMonths(1));
        overdue.markOverdue();
        Loan completed = TestLoans.openLoan(START.minusMonths(1));
        completed.recordRepayment(new Repayment(completed, money(1100), START, TestLoans.receipt()));

        LoanPortfolio portfolio = new LoanPortfolio(List.of(partlyRepaid, overdue, completed));

        assertThat(portfolio.count()).isEqualTo(3);
        assertThat(portfolio.totalPrincipal()).isEqualByComparingTo("3000");
        assertThat(portfolio.outstanding()).isEqualByComparingTo("1650");          // 550 + 1100, completed excluded
        assertThat(portfolio.outstandingPrincipal()).isEqualByComparingTo("1500"); // 500 + 1000
        assertThat(portfolio.overdueAmount()).isEqualByComparingTo("1100");
        assertThat(portfolio.overdueCount()).isEqualTo(1);
        assertThat(portfolio.repaid()).isEqualByComparingTo("1650");               // 550 + 1100
        assertThat(portfolio.percentRepaid()).isEqualTo(50);                       // 1650 of 3300
        assertThat(portfolio.percentOverdue()).isEqualTo(67);                      // 1100 of 1650
        assertThat(portfolio.onTimeRate()).isEqualTo(67);                          // 2 of 3 never late
        assertThat(portfolio.nextDue()).contains(partlyRepaid);                    // earliest open due date
        assertThat(portfolio.standing()).contains(LoanStatus.OVERDUE);             // the most serious status
    }
}
