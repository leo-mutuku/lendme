package group.lendme.loan;

import group.lendme.loan.application.LoanApplication;
import group.lendme.loan.offer.LoanOffer;
import group.lendme.loan.offer.OfferTerms;
import group.lendme.payment.PaymentReceipt;
import group.lendme.user.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Builds real applications and loans for tests the same way the app does:
 * offer -> application -> approve. Principal 1000 + 10% flat interest = balance 1100,
 * 6-month term, so the due date is start + 6 months.
 */
public final class TestLoans {

    private TestLoans() {
    }

    /** A SUBMITTED application together with the people involved. */
    public record Submitted(User lender, User borrower, LoanApplication application) {}

    public static Submitted submittedApplication(LocalDate submittedOn) {
        User lender = user("Lena", "+254700000001", "lena@example.com", "1111111");
        lender.markKycVerified();
        User borrower = user("Ben", "+254700000002", "ben@example.com", "2222222");

        LoanOffer offer = new LoanOffer(lender, new OfferTerms("Starter loan", "For testing",
                money(100), money(5000), money(10000), money(10), 1, 12));
        LoanApplication application = new LoanApplication(offer, borrower, money(1000), 6, "School fees", submittedOn);
        return new Submitted(lender, borrower, application);
    }

    public static Loan openLoan(LocalDate start) {
        Submitted submitted = submittedApplication(start);
        Loan loan = submitted.application().approve(submitted.lender(), start, receipt());
        ReflectionTestUtils.setField(loan, "id", UUID.randomUUID());
        return loan;
    }

    /** A valid M-Pesa receipt; unit tests don't check uniqueness. */
    public static PaymentReceipt receipt() {
        return PaymentReceipt.mpesa("SLK4H7X2PQ");
    }

    public static BigDecimal money(int amount) {
        return BigDecimal.valueOf(amount);
    }

    /** Entities get their id from the database; set one here because the rules compare ids. */
    private static User user(String name, String phone, String email, String idNumber) {
        User user = new User(name, "Test", new NationalId(idNumber), AccountType.BORROWER,
                new PhoneNumber(phone), new Email(email), "hash");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
