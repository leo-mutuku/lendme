package group.lendme.loan;

import group.lendme.payment.PaymentReceipt;
import group.lendme.common.entity.BaseEntity;
import group.lendme.common.exception.BusinessRuleException;
import group.lendme.loan.application.ApplicationStatus;
import group.lendme.loan.application.LoanApplication;
import group.lendme.repayment.Repayment;
import group.lendme.user.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A real debt. It only exists once a LoanApplication has been approved:
 * the constructor is private and open() refuses anything not APPROVED.
 *
 * State pattern: Loan forwards recordRepayment, markOverdue and markDefaulted
 * to its current LoanState, which decides whether the action is allowed and
 * what the next state is. Only Loan and its states (same package) can call
 * setState and reduceBalance, so no other code can change the balance or status.
 *
 * Borrower and lender are positions a User takes on THIS loan.
 * The same User can be the borrower on one loan and the lender on another.
 */
@Getter
@Entity
@Table(name = "loans")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Loan extends BaseEntity {

    /** The request this loan came from. One application produces at most one loan. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private LoanApplication application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "borrower_id", nullable = false)
    private User borrower;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lender_id", nullable = false)
    private User lender;

    @Column(name = "principal", nullable = false, precision = 19, scale = 2)
    private BigDecimal principal;

    /** Flat interest agreed on the application, in percent. */
    @Column(name = "interest_rate_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal interestRatePercent;

    @Column(name = "interest_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal interestAmount;

    /** What is still owed: starts at principal + interestAmount. */
    @Column(name = "balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    /** How the lender sent the principal and the receipt; null only for loans made before V17. */
    @Embedded
    @AttributeOverride(name = "method", column = @Column(name = "disbursement_method"))
    @AttributeOverride(name = "reference", column = @Column(name = "disbursement_reference"))
    private PaymentReceipt disbursementReceipt;

    /** Stored in the database. Always matches state.status(). */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LoanStatus status;

    /** The current state object (not stored; rebuilt from status after loading). */
    @Transient
    @Getter(AccessLevel.NONE)
    private LoanState state;

    /** Private: use open(). Self-lending, canLend and amount were checked by the application. */
    private Loan(LoanApplication application, User lender, LocalDate startDate, PaymentReceipt disbursementReceipt) {
        this.application = application;
        this.borrower = application.getApplicant();
        this.lender = lender;
        this.principal = application.getRequestedAmount();
        this.interestRatePercent = application.getInterestRatePercent();
        this.interestAmount = application.getInterestAmount();
        this.balance = principal.add(interestAmount);   // nothing repaid yet
        this.dueDate = startDate.plusMonths(application.getTermMonths());
        this.disbursementReceipt = java.util.Objects.requireNonNull(disbursementReceipt,
                "The receipt of the money sent to the borrower is required");
        setState(new ActiveState());   // a loan starts active - the request steps are done
    }

    /**
     * The only way to create a Loan. Called by LoanApplication.approve().
     * Public because it lives in another package, so it checks the rules itself;
     * the UNIQUE(application_id) constraint stops a second loan per application.
     */
    public static Loan open(LoanApplication application, User lender, LocalDate startDate,
                            PaymentReceipt disbursementReceipt) {
        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw new BusinessRuleException("APPLICATION_NOT_APPROVED",
                    "Only an approved application can become a loan");
        }
        if (application.getReviewer() == null
                || !application.getReviewer().getId().equals(lender.getId())) {
            throw new BusinessRuleException("NOT_REVIEWER", "Only the approving lender can fund this loan");
        }
        return new Loan(application, lender, startDate, disbursementReceipt);
    }

    // ---------- actions: forwarded to the current state ----------

    public void recordRepayment(Repayment repayment) {
        state.recordRepayment(this, repayment);
    }

    public void markOverdue() {
        state.markOverdue(this);
    }

    public void markDefaulted() {
        state.markDefaulted(this);
    }

    /** Lets the current state react to the date (see LoanStatusJob). */
    public void checkDueDate(LocalDate today, int defaultAfterDays) {
        state.checkDueDate(this, today, defaultAfterDays);
    }

    // ---------- used by the states only (package-private) ----------

    void setState(LoanState newState) {
        this.state = newState;
        this.status = newState.status();
    }

    void reduceBalance(BigDecimal amount) {
        if (amount.compareTo(balance) > 0) {
            throw new BusinessRuleException("OVERPAYMENT", "Repayment exceeds outstanding balance");
        }
        this.balance = balance.subtract(amount);
    }

    /** JPA loads only the status column; rebuild the matching state object. */
    @PostLoad
    private void restoreState() {
        this.state = status.toState();
    }

    // ---------- queries ----------

    public boolean isFullyPaid() {
        return balance.signum() == 0;
    }

    public BigDecimal getTotalRepayable() {
        return principal.add(interestAmount);
    }

    // ---------- position checks (replace "roles" for loan actions) ----------

    public boolean isBorrower(UUID userId) { return borrower.getId().equals(userId); }

    public boolean isLender(UUID userId)   { return lender.getId().equals(userId); }

    public boolean involves(UUID userId)   { return isBorrower(userId) || isLender(userId); }
}
