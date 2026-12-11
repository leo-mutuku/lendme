// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.notification;

import group.lendme.auth.otp.OtpPurpose;
import group.lendme.loan.LoanStatus;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

/**
 * The emails LendMe sends to users.
 * Abstraction lets callers request a notice without knowing how it is composed or delivered.
 */
public interface EmailService {

    /** A one-time code; the purpose decides the subject and wording. */
    void sendOtp(String to, String firstName, OtpPurpose purpose, String code, Duration ttl);

    /** Security notice after a password change. */
    void sendPasswordChanged(String to, String firstName);

    /** An admin verified the member's identity; they can now lend. */
    void sendKycVerified(String to, String firstName);

    /** Tells a borrower whether the lender approved or rejected their application. */
    void sendApplicationDecision(String to, String firstName, String offerTitle,
                                 boolean approved, String details);

    /** A loan the user is part of (as borrower or lender) moved to a new status, e.g. OVERDUE. */
    void sendLoanStatusChanged(String to, String firstName, LoanStatus status, BigDecimal balance, LocalDate dueDate);

    /** Tells the lender a borrower paid; says so when the payment cleared the loan. */
    void sendRepaymentReceived(String to, String firstName, String borrowerName, BigDecimal amount, String receipt,
                               BigDecimal balanceAfter, LoanStatus statusAfter);
}
