// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.dashboard;

import group.lendme.dashboard.dto.AdminDashboard;
import group.lendme.dashboard.dto.BorrowerDashboard;
import group.lendme.dashboard.dto.LenderDashboard;
import group.lendme.dashboard.dto.LoanRow;
import group.lendme.loan.LoanRepository;
import group.lendme.loan.application.ApplicationStatus;
import group.lendme.loan.application.LoanApplication;
import group.lendme.loan.application.LoanApplicationRepository;
import group.lendme.loan.offer.LoanOfferRepository;
import group.lendme.loan.offer.OfferStatus;
import group.lendme.transaction.TransactionService;
import group.lendme.user.AccountType;
import group.lendme.user.MemberStatus;
import group.lendme.user.UserAdminService;
import group.lendme.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

// Single responsibility keeps dashboard assembly here and portfolio arithmetic in LoanPortfolio.
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final List<ApplicationStatus> AWAITING_DECISION =
            List.of(ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW);
    private static final int TABLE_ROWS = 5;

    private final LoanRepository loans;
    private final LoanApplicationRepository applications;
    private final LoanOfferRepository offers;
    private final UserRepository users;
    private final UserAdminService userAdminService;
    private final TransactionService transactionService;

    @Transactional(readOnly = true)
    @Override
    public BorrowerDashboard forBorrower(UUID userId) {
        LoanPortfolio borrowed = new LoanPortfolio(loans.findByBorrowerId(userId));
        BorrowerDashboard.NextRepayment next = borrowed.nextDue()
                .map(loan -> new BorrowerDashboard.NextRepayment(loan.getBalance(), loan.getDueDate(),
                        loan.getApplication().getOffer().getTitle()))
                .orElse(null);

        return new BorrowerDashboard(
                borrowed.totalPrincipal(),
                borrowed.count(),
                borrowed.outstanding(),
                next,
                borrowed.onTimeRate(),
                borrowed.repaid(),
                borrowed.percentRepaid(),
                applications.countByApplicantIdAndStatusIn(userId, AWAITING_DECISION),
                offers.countByStatus(OfferStatus.OPEN),
                borrowed.latest(TABLE_ROWS).stream().map(LoanRow::forBorrower).toList());
    }

    @Transactional(readOnly = true)
    @Override
    public LenderDashboard forLender(UUID userId) {
        LoanPortfolio lent = new LoanPortfolio(loans.findByLenderId(userId));
        List<LoanApplication> waiting = applications.findByReviewerIdAndStatusIn(userId, AWAITING_DECISION);

        return new LenderDashboard(
                lent.totalPrincipal(),
                lent.count(),
                lent.outstandingPrincipal(),
                lent.outstanding(),
                lent.overdueAmount(),
                lent.overdueCount(),
                lent.repaid(),
                lent.percentRepaid(),
                lent.borrowerCount(),
                waiting.size(),
                waiting.stream().filter(a -> a.getApplicant().isKycVerified()).count(),
                lent.latest(TABLE_ROWS).stream().map(LoanRow::forLender).toList());
    }

    @Transactional(readOnly = true)
    @Override
    public AdminDashboard forAdmin() {
        LoanPortfolio all = new LoanPortfolio(loans.findAll());
        PageRequest newestFirst = PageRequest.of(0, TABLE_ROWS, Sort.by(Sort.Direction.DESC, "createdAt"));

        return new AdminDashboard(
                users.count(),
                users.countByAccountType(AccountType.BORROWER),
                users.countByAccountType(AccountType.LENDER),
                all.totalPrincipal(),
                all.count(),
                all.outstanding(),
                all.overdueAmount(),
                all.percentOverdue(),
                userAdminService.list(MemberStatus.KYC_PENDING, null, newestFirst).content(),
                transactionService.all().stream().limit(TABLE_ROWS).toList());
    }
}
