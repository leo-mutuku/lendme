// LendMe integration authored by Wilson Mutua.
package group.lendme.payment;

import group.lendme.common.exception.ConflictException;
import group.lendme.loan.LoanRepository;
import group.lendme.repayment.RepaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PaymentReceiptServiceImpl implements PaymentReceiptService {

    private final LoanRepository loans;
    private final RepaymentRepository repayments;

    @Override
    public void requireUnused(PaymentReceipt receipt) {
        if (loans.existsByDisbursementReceipt(receipt) || repayments.existsByReceipt(receipt)) {
            throw new ConflictException(receipt + " has already been recorded");
        }
    }
}
