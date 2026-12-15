package group.lendme.transaction;

import group.lendme.loan.Loan;
import group.lendme.loan.LoanProperties;
import group.lendme.loan.LoanRepository;
import group.lendme.repayment.RepaymentRepository;
import group.lendme.transaction.dto.TransactionResponse;
import group.lendme.user.AccountType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    /** Newest first; on the same day the repayment is listed above the disbursement. */
    private static final Comparator<Transaction> NEWEST_FIRST =
            Comparator.comparing(Transaction::date).thenComparing(Transaction::type).reversed();

    private final LoanRepository loans;
    private final RepaymentRepository repayments;
    private final LoanProperties props;

    @Transactional(readOnly = true)
    @Override
    public List<TransactionResponse> mine(UUID userId, AccountType mode) {
        return transactionsOf(loans.findForMode(userId, mode))
                .map(t -> TransactionResponse.forUser(t, userId))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public List<TransactionResponse> all() {
        return transactionsOf(loans.findAll())
                .map(TransactionResponse::forAdmin)
                .toList();
    }

    private Stream<Transaction> transactionsOf(List<Loan> loanList) {
        if (loanList.isEmpty()) {
            return Stream.empty();
        }
        Stream<Transaction> disbursements = loanList.stream()
                .map(loan -> Transaction.disbursementOf(loan, startDate(loan)));
        Stream<Transaction> repaid = repayments.findByLoanIn(loanList).stream()
                .map(Transaction::of);
        return Stream.concat(disbursements, repaid).sorted(NEWEST_FIRST);
    }

    /** A loan starts the day it is created (approval day), in the platform's time zone. */
    private LocalDate startDate(Loan loan) {
        return loan.getCreatedAt().atZone(props.zone()).toLocalDate();
    }
}
