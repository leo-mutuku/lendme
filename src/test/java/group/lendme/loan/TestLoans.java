package group.lendme.loan;

import group.lendme.loan.application.LoanApplication;
import group.lendme.loan.offer.LoanOffer;
import group.lendme.loan.offer.OfferTerms;
import group.lendme.payment.PaymentMethod;
import group.lendme.payment.PaymentReceipt;
import group.lendme.user.AccountType;
import group.lendme.user.Email;
import group.lendme.user.PhoneNumber;
import group.lendme.user.User;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class TestLoans {

    private TestLoans() {}

    public static Loan openLoan(LocalDate start) {
        User lender = user("Lena", AccountType.LENDER, "+254700000001", "lena@example.com", "1111111");
        lender.markKycVerified();
        User borrower = user("Ben", AccountType.BORROWER, "+254700000002", "ben@example.com", "2222222");
        LoanOffer offer = new LoanOffer(lender, new OfferTerms("Starter loan", "For testing",
                money(100), money(5000), money(10000), money(10), 1, 12));
        LoanApplication application = new LoanApplication(offer, borrower, money(1000), 6, "School fees", start);
        Loan loan = application.approve(lender, start, receipt());
        ReflectionTestUtils.setField(loan, "id", UUID.randomUUID());
        return loan;
    }

    public static PaymentReceipt receipt() {
        return new PaymentReceipt(PaymentMethod.MPESA, "SLK4H7X2PQ");
    }

    public static BigDecimal money(int amount) {
        return BigDecimal.valueOf(amount);
    }

    private static User user(String name, AccountType type, String phone, String email, String idNumber) {
        User user = new User(name, "Test", idNumber, type, new PhoneNumber(phone), new Email(email), "hash");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
