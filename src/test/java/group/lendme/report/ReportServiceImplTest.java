package group.lendme.report;

import group.lendme.common.exception.BadRequestException;
import group.lendme.loan.Loan;
import group.lendme.loan.LoanProperties;
import group.lendme.loan.LoanRepository;
import group.lendme.loan.LoanStatus;
import group.lendme.loan.TestLoans;
import group.lendme.repayment.Repayment;
import group.lendme.repayment.RepaymentRepository;
import group.lendme.report.dto.PortfolioReport;
import group.lendme.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static group.lendme.loan.TestLoans.money;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportServiceImplTest {

    private static final ZoneId NAIROBI = ZoneId.of("Africa/Nairobi");

    private final LoanRepository loans = mock(LoanRepository.class);
    private final RepaymentRepository repayments = mock(RepaymentRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ReportService service = new ReportServiceImpl(loans, repayments, users,
            new LoanProperties(30, "0 5 0 * * *", NAIROBI));

    @Test
    void groupsLoansByStatusAndMoneyByMonth() {
        Loan january = startedOn(LocalDate.of(2026, 1, 15));
        Loan february = startedOn(LocalDate.of(2026, 2, 3));
        Repayment paid = new Repayment(january, money(1100), LocalDate.of(2026, 2, 20), TestLoans.receipt());
        january.recordRepayment(paid);                                   // January's loan is now COMPLETED
        when(loans.findByCreatedAtBetween(any(), any())).thenReturn(List.of(january, february));
        when(repayments.findByPaidOnBetween(any(), any())).thenReturn(List.of(paid));
        when(users.findByCreatedAtBetween(any(), any())).thenReturn(List.of());

        PortfolioReport report = service.portfolio(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 31));

        assertThat(report.totals().loans()).isEqualTo(2);
        assertThat(report.totals().lent()).isEqualByComparingTo("2000");
        assertThat(report.totals().repaid()).isEqualByComparingTo("1100");
        assertThat(report.totals().outstanding()).isEqualByComparingTo("1100");
        assertThat(report.byStatus()).filteredOn(row -> row.status() == LoanStatus.COMPLETED)
                .singleElement().satisfies(row -> assertThat(row.loans()).isEqualTo(1));
        assertThat(report.months()).extracting(PortfolioReport.MonthRow::month)
                .containsExactly(YearMonth.of(2026, 1), YearMonth.of(2026, 2), YearMonth.of(2026, 3));
        assertThat(report.months().get(1).lent()).isEqualByComparingTo("1000");     // February's loan
        assertThat(report.months().get(1).repaid()).isEqualByComparingTo("1100");   // paid in February
        assertThat(report.months().get(2).newLoans()).isZero();
    }

    @Test
    void fromMustNotBeAfterTo() {
        assertThatThrownBy(() -> service.portfolio(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1)))
                .isInstanceOf(BadRequestException.class);
    }

    /** Auditing sets createdAt in the app; set it here like the database would. */
    private static Loan startedOn(LocalDate day) {
        Loan loan = TestLoans.openLoan(day);
        ReflectionTestUtils.setField(loan, "createdAt", day.atStartOfDay(NAIROBI).plusHours(9).toInstant());
        return loan;
    }
}
