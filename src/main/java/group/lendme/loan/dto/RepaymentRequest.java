package group.lendme.loan.dto;

import group.lendme.payment.PaymentMethod;
import group.lendme.payment.PaymentReceipt;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** The borrower paid outside LendMe (e.g. M-Pesa) and records the amount and receipt. */
public record RepaymentRequest(
        @Schema(example = "500.00")
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull PaymentMethod paymentMethod,
        @Schema(example = "SLK4H7X2PQ") @NotBlank @Size(max = 30) String paymentReference
) {
    public PaymentReceipt receipt() {
        return new PaymentReceipt(paymentMethod, paymentReference);
    }
}
