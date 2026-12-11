// Authored by Wilson Mutua (reconstruction and added comments).
package group.lendme.notification;

import group.lendme.auth.otp.OtpPurpose;
import group.lendme.loan.LoanStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** EmailServiceImpl only depends on the EmailSender interface, so a mock can stand in for SMTP. */
class EmailServiceImplTest {

    private final EmailSender sender = mock(EmailSender.class);
    private final EmailService emailService = new EmailServiceImpl(sender);

    @Test
    void otpEmailUsesThePurposeSubjectAndContainsTheCode() {
        emailService.sendOtp("jane@example.com", "Jane", OtpPurpose.LOGIN, "123456", Duration.ofMinutes(10));

        verify(sender).send(eq("jane@example.com"), eq("Your LendMe login code"), contains("123456"));
    }

    @Test
    void repaymentEmailSaysWhenTheLoanIsFullyRepaid() {
        emailService.sendRepaymentReceived("lena@example.com", "Lena", "Ben Test",
                new BigDecimal("1100"), "M-Pesa SLK4H7X2PQ", BigDecimal.ZERO, LoanStatus.COMPLETED);

        verify(sender).send(eq("lena@example.com"), eq("Repayment received from Ben Test"), contains("fully repaid"));
    }
}
