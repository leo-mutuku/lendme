package group.lendme.payment;

import group.lendme.common.exception.ConflictException;
import group.lendme.loan.LoanRepository;
import group.lendme.repayment.RepaymentRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaymentReceiptTest {

    @Test
    void mpesaReceiptIsCleanedUp() {
        PaymentReceipt receipt = PaymentReceipt.mpesa("  slk4h7x2pq ");

        assertThat(receipt.reference()).isEqualTo("SLK4H7X2PQ");
        assertThat(receipt).hasToString("M-Pesa SLK4H7X2PQ");
    }

    @Test
    void eachMethodChecksItsOwnFormat() {
        assertThatThrownBy(() -> PaymentReceipt.mpesa("SLK4H7"))                 // too short
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("10 letters or digits");
        assertThatThrownBy(() -> PaymentReceipt.mpesa("SLK4H7X2P!"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatCode(() -> new PaymentReceipt(PaymentMethod.BANK_TRANSFER, "FT-2026-00123")).doesNotThrowAnyException();
        assertThatCode(() -> new PaymentReceipt(PaymentMethod.CASH, "R 0042")).doesNotThrowAnyException();
        assertThatThrownBy(() -> new PaymentReceipt(null, "SLK4H7X2PQ")).isInstanceOf(NullPointerException.class);
    }

    @Test
    void aReceiptCanBeRecordedOnlyOnce() {
        LoanRepository loans = mock(LoanRepository.class);
        RepaymentRepository repayments = mock(RepaymentRepository.class);
        PaymentReceiptService service = new PaymentReceiptServiceImpl(loans, repayments);
        PaymentReceipt used = PaymentReceipt.mpesa("SLK4H7X2PQ");
        when(repayments.existsByReceipt(used)).thenReturn(true);

        assertThatThrownBy(() -> service.requireUnused(used)).isInstanceOf(ConflictException.class);
        assertThatCode(() -> service.requireUnused(PaymentReceipt.mpesa("QWE4H7X2PQ"))).doesNotThrowAnyException();
    }
}
