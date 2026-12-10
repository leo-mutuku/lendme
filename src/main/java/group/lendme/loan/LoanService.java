package group.lendme.loan;

import group.lendme.loan.dto.LoanResponse;
import group.lendme.loan.dto.RepaymentRequest;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Loans after approval: view them, repay them, and move them on as dates pass.
 * Controllers and LoanStatusJob depend on this interface; LoanServiceImpl is the implementation.
 */
public interface LoanService {

    /** Loans where the user is the borrower or the lender, newest due date first. */
    List<LoanResponse> mine(UUID userId);

    /** One loan with its repayments. Only its borrower or lender can see it. */
    LoanResponse get(UUID loanId, UUID userId);

    /**
     * The borrower pays part or all of the balance. The loan's current state decides
     * whether this is allowed (ACTIVE or OVERDUE) and completes the loan when the balance reaches zero.
     * Publishes a RepaymentRecordedEvent, so the lender is emailed.
     */
    LoanResponse repay(UUID loanId, UUID borrowerId, RepaymentRequest request);

    /**
     * Moves every open loan on for the given date (ACTIVE -> OVERDUE -> DEFAULTED)
     * and publishes a LoanStatusChangedEvent for each change.
     *
     * @return how many loans changed status
     */
    int checkDueDates(LocalDate today);
}
