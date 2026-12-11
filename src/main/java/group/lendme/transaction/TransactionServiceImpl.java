package group.lendme.transaction;

import group.lendme.loan.Loan;
import group.lendme.loan.LoanRepository;
import group.lendme.repayment.RepaymentRepository;
import group.lendme.transaction.dto.TransactionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
public class TransactionServiceImpl implements TransactionService {

    private static final Comparator<TransactionResponse> NEWEST_FIRST =
            Comparator.comparing(TransactionResponse::date).thenComparing(TransactionResponse::type).reversed();

    private final LoanRepository loans;
    private final RepaymentRepository repayments;
    private final ZoneId zone;

    public TransactionServiceImpl(LoanRepository loans, RepaymentRepository repayments,
                                  @Value("${lendme.loans.zone:Africa/Nairobi}") String zone) {
        this.loans = loans;
        this.repayments = repayments;
        this.zone = ZoneId.of(zone);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionResponse> all() {
        List<Loan> loanList = loans.findAll();
        if (loanList.isEmpty()) {
            return List.of();
        }

        Stream<TransactionResponse> disbursements = loanList.stream()
                .map(loan -> new TransactionResponse(loan.getId(), TransactionType.DISBURSEMENT,
                        loan.getCreatedAt().atZone(zone).toLocalDate(), loan.getPrincipal(), loan.getId(),
                        loan.getLender().getFullName(), loan.getBorrower().getFullName(),
                        loan.getDisbursementReceipt(), null));
        Stream<TransactionResponse> repaid = repayments.findByLoanIn(loanList).stream()
                .map(repayment -> {
                    Loan loan = repayment.getLoan();
                    return new TransactionResponse(repayment.getId(), TransactionType.REPAYMENT,
                            repayment.getPaidOn(), repayment.getAmount(), loan.getId(),
                            loan.getBorrower().getFullName(), loan.getLender().getFullName(),
                            repayment.getReceipt(), null);
                });
        return Stream.concat(disbursements, repaid).sorted(NEWEST_FIRST).toList();
    }
}
