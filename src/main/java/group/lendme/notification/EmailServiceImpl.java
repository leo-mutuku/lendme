// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.notification;

import group.lendme.auth.otp.OtpPurpose;
import group.lendme.loan.LoanStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

/**
 * Writes the text of each email and hands it to an EmailSender.
 * It does not know whether the email goes out by SMTP or to the log:
 * that depends on which EmailSender Spring injects.
 * Single responsibility keeps message wording separate from delivery.
 */
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    // Dependency inversion keeps message composition independent of the delivery channel.
    private final EmailSender sender;

    @Override
    public void sendOtp(String to, String firstName, OtpPurpose purpose, String code, Duration ttl) {
        String body = """
                Hi %s,

                Your LendMe code to %s is: %s

                It expires in %d minutes. If you did not request this, you can ignore this email.
                """.formatted(firstName, purpose.action(), code, ttl.toMinutes());

        sender.send(to, purpose.emailSubject(), body);
    }

    @Override
    public void sendPasswordChanged(String to, String firstName) {
        sender.send(to, "Your LendMe password was changed", """
                Hi %s,

                The password for your LendMe account was just changed and you were signed out
                on your other devices.

                If this wasn't you, reset your password right away using "Forgot password".
                """.formatted(firstName));
    }

    @Override
    public void sendKycVerified(String to, String firstName) {
        sender.send(to, "Your LendMe identity is verified", """
                Hi %s,

                Good news: we have verified your identity. You can now lend on LendMe.
                Turn on "Lend" under Profile & settings, then switch to lender mode to publish an offer.
                """.formatted(firstName));
    }

    @Override
    public void sendApplicationDecision(String to, String firstName, String offerTitle,
                                        boolean approved, String details) {
        String subject = approved ? "Your LendMe loan application was approved"
                                  : "Your LendMe loan application was not approved";
        sender.send(to, subject, """
                Hi %s,

                Your application to "%s" was %s.

                %s
                """.formatted(firstName, offerTitle, approved ? "approved" : "not approved", details));
    }

    @Override
    public void sendLoanStatusChanged(String to, String firstName, LoanStatus status,
                                      BigDecimal balance, LocalDate dueDate) {
        String statusText = status.name().toLowerCase();
        sender.send(to, "Your LendMe loan is now " + statusText, """
                Hi %s,

                The loan that was due on %s is now %s.
                Outstanding balance: KES %s.

                Log in to LendMe to see the details.
                """.formatted(firstName, dueDate, statusText, balance.toPlainString()));
    }

    @Override
    public void sendRepaymentReceived(String to, String firstName, String borrowerName, BigDecimal amount, String receipt,
                                      BigDecimal balanceAfter, LoanStatus statusAfter) {
        String outcome = statusAfter == LoanStatus.COMPLETED
                ? "The loan is now fully repaid."
                : "Outstanding balance: KES " + balanceAfter.toPlainString() + ".";
        sender.send(to, "Repayment received from " + borrowerName, """
                Hi %s,

                %s repaid KES %s on a loan you funded (%s).
                %s

                Log in to LendMe to see the details.
                """.formatted(firstName, borrowerName, amount.toPlainString(), receipt, outcome));
    }
}
