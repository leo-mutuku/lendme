package group.lendme.repayment;

import group.lendme.payment.PaymentReceipt;
import group.lendme.common.entity.BaseEntity;
import group.lendme.loan.Loan;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Entity
@Table(name = "repayments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Repayment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "paid_on", nullable = false)
    private LocalDate paidOn;

    /** How the borrower paid and the receipt; null only for repayments recorded before V17. */
    @Embedded
    @AttributeOverride(name = "method", column = @Column(name = "payment_method"))
    @AttributeOverride(name = "reference", column = @Column(name = "payment_reference"))
    private PaymentReceipt receipt;

    public Repayment(Loan loan, BigDecimal amount, LocalDate paidOn, PaymentReceipt receipt) {
        if (amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("Amount must be positive");
        this.loan = loan;
        this.amount = amount;
        this.paidOn = paidOn;
        this.receipt = java.util.Objects.requireNonNull(receipt, "A payment receipt is required");
    }
}
