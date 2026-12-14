package group.lendme.loan;

import group.lendme.payment.PaymentReceiptService;
import group.lendme.payment.PaymentReceipt;
import group.lendme.common.exception.ForbiddenException;
import group.lendme.common.exception.ResourceNotFoundException;
import group.lendme.loan.dto.LoanResponse;
import group.lendme.loan.dto.RepaymentRequest;
import group.lendme.repayment.Repayment;
import group.lendme.repayment.RepaymentRepository;
import group.lendme.user.AccountType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoanServiceImpl implements LoanService {

    private final LoanRepository loans;
    private final RepaymentRepository repayments;
    private final ApplicationEventPublisher events;
    private final LoanProperties props;
    private final PaymentReceiptService paymentReceipts;

    @Transactional(readOnly = true)
    @Override
    public List<LoanResponse> mine(UUID userId, AccountType mode) {
        return loans.findForMode(userId, mode).stream()
                .sorted(Comparator.comparing(Loan::getDueDate).reversed())
                .map(LoanResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public LoanResponse get(UUID loanId, UUID userId) {
        Loan loan = findVisibleTo(loanId, userId);
        return LoanResponse.from(loan, repayments.findByLoanIdOrderByPaidOnAsc(loanId));
    }

    @Transactional
    @Override
    public LoanResponse repay(UUID loanId, UUID borrowerId, RepaymentRequest request) {
        Loan loan = findVisibleTo(loanId, borrowerId);
        if (!loan.isBorrower(borrowerId)) {
            throw new ForbiddenException("NOT_BORROWER", "Only the borrower can repay this loan");
        }
        PaymentReceipt receipt = request.receipt();       // checks the receipt's format
        paymentReceipts.requireUnused(receipt);
        Repayment repayment = new Repayment(loan, request.amount(), LocalDate.now(props.zone()), receipt);
        loan.recordRepayment(repayment);       // the state refuses if the loan is completed or defaulted
        repayments.save(repayment);
        events.publishEvent(RepaymentRecordedEvent.of(loan, repayment));
        return LoanResponse.from(loan, repayments.findByLoanIdOrderByPaidOnAsc(loanId));
    }

    @Transactional
    @Override
    public int checkDueDates(LocalDate today) {
        int changed = 0;
        for (Loan loan : loans.findOpenLoans()) {
            LoanStatus before = loan.getStatus();
            loan.checkDueDate(today, props.defaultAfterDays());
            if (loan.getStatus() != before) {
                events.publishEvent(LoanStatusChangedEvent.of(loan));
                changed++;
            }
        }
        log.info("Loan status check for {}: {} loan(s) changed status", today, changed);
        return changed;
    }

    /** Someone who is not on the loan gets 404, so they can't tell whether it exists. */
    private Loan findVisibleTo(UUID loanId, UUID userId) {
        Loan loan = loans.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", loanId));
        if (!loan.involves(userId)) {
            throw new ResourceNotFoundException("Loan", loanId);
        }
        return loan;
    }
}
