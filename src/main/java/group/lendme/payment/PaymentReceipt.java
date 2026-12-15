package group.lendme.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.util.Objects;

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

    @Override
    public String toString() {
        return method.label() + " " + reference;
    }
}
