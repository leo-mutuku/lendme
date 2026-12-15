// LendMe integration authored by Wilson Mutua.
package group.lendme.report;

import group.lendme.common.exception.BadRequestException;
import group.lendme.dashboard.LoanPortfolio;
import group.lendme.loan.Loan;
import group.lendme.loan.LoanProperties;
import group.lendme.loan.LoanRepository;
import group.lendme.loan.LoanStatus;
import group.lendme.repayment.Repayment;
import group.lendme.repayment.RepaymentRepository;
import group.lendme.report.dto.PortfolioReport;
import group.lendme.user.User;
import group.lendme.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final LoanRepository loans;
    private final RepaymentRepository repayments;
    private final UserRepository users;
    private final LoanProperties props;

    @Transactional(readOnly = true)
    @Override
    public PortfolioReport portfolio(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BadRequestException("'from' must not be after 'to'");
        }
        List<Loan> started = loans.findByCreatedAtBetween(startOf(from), startOf(to.plusDays(1)));
        List<Repayment> repaid = repayments.findByPaidOnBetween(from, to);
        List<User> joined = users.findByCreatedAtBetween(startOf(from), startOf(to.plusDays(1)));

        LoanPortfolio portfolio = new LoanPortfolio(started);
        PortfolioReport.Totals totals = new PortfolioReport.Totals(
                portfolio.count(), portfolio.totalPrincipal(), sum(repaid), portfolio.outstanding(),
                portfolio.overdueAmount(), portfolio.percentRepaid(), joined.size());

        return new PortfolioReport(from, to, totals, byStatus(started), byMonth(from, to, started, repaid, joined));
    }

    /** One row per loan status, using LoanPortfolio for the figures. */
    private List<PortfolioReport.StatusRow> byStatus(List<Loan> started) {
        return Arrays.stream(LoanStatus.values())
                .map(status -> {
                    LoanPortfolio inStatus = new LoanPortfolio(
                            started.stream().filter(loan -> loan.getStatus() == status).toList());
                    return new PortfolioReport.StatusRow(status, inStatus.count(),
                            inStatus.totalPrincipal(), inStatus.outstanding());
                })
                .toList();
    }

    /** One row per calendar month in the period, oldest first. */
    private List<PortfolioReport.MonthRow> byMonth(LocalDate from, LocalDate to, List<Loan> started,
                                                   List<Repayment> repaid, List<User> joined) {
        List<PortfolioReport.MonthRow> rows = new ArrayList<>();
        for (YearMonth month = YearMonth.from(from); !month.isAfter(YearMonth.from(to)); month = month.plusMonths(1)) {
            YearMonth m = month;
            List<Loan> loansInMonth = started.stream().filter(loan -> m.equals(monthOf(loan.getCreatedAt()))).toList();
            rows.add(new PortfolioReport.MonthRow(
                    m,
                    loansInMonth.size(),
                    new LoanPortfolio(loansInMonth).totalPrincipal(),
                    sum(repaid.stream().filter(inMonth(m)).toList()),
                    joined.stream().filter(user -> m.equals(monthOf(user.getCreatedAt()))).count()));
        }
        return rows;
    }

    private static Predicate<Repayment> inMonth(YearMonth month) {
        return repayment -> month.equals(YearMonth.from(repayment.getPaidOn()));
    }

    private static BigDecimal sum(List<Repayment> list) {
        return list.stream().map(Repayment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Instant startOf(LocalDate day) {
        return day.atStartOfDay(props.zone()).toInstant();
    }

    private YearMonth monthOf(Instant instant) {
        return YearMonth.from(instant.atZone(props.zone()));
    }
}
