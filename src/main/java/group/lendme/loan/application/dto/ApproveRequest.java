package group.lendme.loan.application.dto;

import group.lendme.payment.PaymentMethod;
import group.lendme.payment.PaymentReceipt;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The lender sent the money outside LendMe (e.g. M-Pesa) and records the receipt when approving. */
public record ApproveRequest(
        @NotNull PaymentMethod paymentMethod,
        @Schema(example = "SLK4H7X2PQ") @NotBlank @Size(max = 30) String paymentReference
) {
    public PaymentReceipt receipt() {
        return new PaymentReceipt(paymentMethod, paymentReference);
    }
}
