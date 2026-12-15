package group.lendme.loan.application;

import group.lendme.common.exception.BusinessRuleException;
import group.lendme.loan.Loan;
import group.lendme.loan.LoanStatus;
import group.lendme.loan.TestLoans;
import group.lendme.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Application steps: SUBMITTED -> (UNDER_REVIEW) -> APPROVED | REJECTED, or WITHDRAWN before review. */
class LoanApplicationTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 1);

    private User lender;
    private User borrower;
    private LoanApplication application;

    @BeforeEach
    void submit() {
        TestLoans.Submitted submitted = TestLoans.submittedApplication(TODAY);
        lender = submitted.lender();
        borrower = submitted.borrower();
        application = submitted.application();
    }

    @Test
    void startsSubmitted() {
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
    }

    @Test
    void lenderCanStartReview() {
        application.startReview(lender);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.UNDER_REVIEW);
    }

    @Test
    void onlyTheOffersLenderCanStartReview() {
        assertRefused(() -> application.startReview(borrower), "NOT_REVIEWER");
    }

    @Test
    void reviewCannotStartTwice() {
        application.startReview(lender);
        assertRefused(() -> application.startReview(lender), "INVALID_APPLICATION_STATE");
    }

    @Test
    void reviewIsOptionalApproveWorksFromSubmitted() {
        Loan loan = application.approve(lender, TODAY, TestLoans.receipt());
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
    }

    @Test
    void canApproveAfterReview() {
        application.startReview(lender);
        application.approve(lender, TODAY, TestLoans.receipt());
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
    }

    @Test
    void canRejectAfterReview() {
        application.startReview(lender);
        application.reject(lender, "Income too low");
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
    }

    @Test
    void borrowerCanWithdrawBeforeReview() {
        application.withdraw(borrower);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);
    }

    @Test
    void borrowerCannotWithdrawDuringReview() {
        application.startReview(lender);
        assertRefused(() -> application.withdraw(borrower), "INVALID_APPLICATION_STATE");
    }

    @Test
    void decidedApplicationsAreFinal() {
        application.reject(lender, "Income too low");
        assertRefused(() -> application.startReview(lender), "INVALID_APPLICATION_STATE");
        assertRefused(() -> application.approve(lender, TODAY, TestLoans.receipt()), "INVALID_APPLICATION_STATE");
        assertRefused(() -> application.withdraw(borrower), "INVALID_APPLICATION_STATE");
    }

    private static void assertRefused(Executable action, String errorCode) {
        assertThatThrownBy(action::execute)
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(errorCode));
    }
}
