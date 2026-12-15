// LendMe integration authored by Wilson Mutua.
package group.lendme.payment;

/**
 * Keeps receipts honest: one receipt proves one payment, so it can be recorded only once,
 * whether as a loan disbursement or a repayment.
 * PaymentReceiptServiceImpl is the implementation.
 */
public interface PaymentReceiptService {

    /** @throws group.lendme.common.exception.ConflictException if the receipt was already recorded */
    void requireUnused(PaymentReceipt receipt);
}
