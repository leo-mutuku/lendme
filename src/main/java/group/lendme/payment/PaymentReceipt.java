package group.lendme.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.util.Objects;

/**
 * Proof of a payment made outside LendMe: how it was paid and its receipt number.
 * Value object: immutable, and it cannot exist with a receipt in the wrong format
 * (the method checks it). Stored inside Loan (disbursement) and Repayment.
 */
@Embeddable
public record PaymentReceipt(
        @Enumerated(EnumType.STRING) @Column(length = 20) PaymentMethod method,
        @Column(length = 30) String reference
) {
    public PaymentReceipt {
        Objects.requireNonNull(method, "Payment method is required");
        reference = method.normalize(reference);
    }

    public static PaymentReceipt mpesa(String reference) {
        return new PaymentReceipt(PaymentMethod.MPESA, reference);
    }

    /** e.g. "M-Pesa SLK4H7X2PQ" */
    @Override
    public String toString() {
        return method.label() + " " + reference;
    }
}
