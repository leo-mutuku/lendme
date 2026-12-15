package group.lendme.loan.application;

import group.lendme.loan.application.dto.ApproveRequest;
import group.lendme.common.dto.PageResponse;
import group.lendme.loan.application.dto.ApplicationResponse;
import group.lendme.loan.application.dto.ApplyRequest;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/**
 * Borrowers apply to lender offers; the offer's lender approves (creating a Loan) or rejects.
 */
public interface LoanApplicationService {

    ApplicationResponse apply(UUID borrowerId, ApplyRequest req);

    ApplicationResponse withdraw(UUID applicationId, UUID borrowerId);

    PageResponse<ApplicationResponse> mine(UUID borrowerId, ApplicationStatus status, Pageable pageable);

    PageResponse<ApplicationResponse> received(UUID lenderId, ApplicationStatus status, UUID offerId,
                                               Pageable pageable);

    /** Creates the loan and takes the amount out of the offer's pool. */
    /** The offer's lender marks the application UNDER_REVIEW; the borrower can no longer withdraw. */
    ApplicationResponse startReview(UUID applicationId, UUID lenderId);

    /** The lender has sent the money (e.g. by M-Pesa) and records its receipt; the loan starts today. */
    ApplicationResponse approve(UUID applicationId, UUID lenderId, ApproveRequest req);

    ApplicationResponse reject(UUID applicationId, UUID lenderId, String reason);

    ApplicationResponse get(UUID applicationId, UUID userId);
}
