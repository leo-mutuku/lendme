// LendMe integration authored by Wilson Mutua.
package group.lendme.demo;

import group.lendme.loan.Loan;
import group.lendme.loan.LoanProperties;
import group.lendme.loan.LoanRepository;
import group.lendme.loan.application.LoanApplication;
import group.lendme.loan.application.LoanApplicationRepository;
import group.lendme.loan.offer.LoanOffer;
import group.lendme.loan.offer.LoanOfferRepository;
import group.lendme.loan.offer.OfferTerms;
import group.lendme.payment.PaymentMethod;
import group.lendme.payment.PaymentReceipt;
import group.lendme.repayment.Repayment;
import group.lendme.repayment.RepaymentRepository;
import group.lendme.user.AccountType;
import group.lendme.user.Email;
import group.lendme.user.NationalId;
import group.lendme.user.PhoneNumber;
import group.lendme.user.Role;
import group.lendme.user.User;
import group.lendme.user.UserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Demo data for presentations and testing: an admin, a lender with two offers and a borrower
 * with three loans (completed, active, overdue) plus one request waiting for review.
 *
 * Runs once at start-up, only when lendme.demo.seed=true (DEMO_SEED), and does nothing if the
 * demo admin already exists. Everything is built through the domain objects, so the same rules
 * apply as in the app; only created_at is moved back afterwards so the history has real dates.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "lendme.demo.seed", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    static final String ADMIN = "admin@lendme.com";
    static final String LENDER = "lender@lendme.com";
    static final String BORROWER = "borrower@lendme.com";

    private final UserRepository users;
    private final LoanOfferRepository offers;
    private final LoanApplicationRepository applications;
    private final LoanRepository loans;
    private final RepaymentRepository repayments;
    private final PasswordEncoder passwordEncoder;
    private final LoanProperties loanProps;
    private final EntityManager entityManager;
    private final JdbcTemplate jdbc;

    @Value("${lendme.demo.password:}")
    private String password;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.findByEmail(new Email(ADMIN)).isPresent()) {
            log.info("Demo data already present; nothing to seed");
            return;
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("DEMO_SEED is true but DEMO_PASSWORD is not set");
        }
        LocalDate today = LocalDate.now(loanProps.zone());

        // ---- accounts ----
        User admin = account("Amina", "Admin", "39000001", AccountType.BORROWER, "+254711000901", ADMIN);
        admin.grantRole(Role.ADMIN);
        User lender = account("Grace", "Wanjiku", "39000002", AccountType.LENDER, "+254711000902", LENDER);
        User borrower = account("Brian", "Otieno", "39000003", AccountType.BORROWER, "+254711000903", BORROWER);
        users.saveAll(List.of(admin, lender, borrower));

        // ---- the lender's two offers ----
        LoanOffer quickCash = offers.save(new LoanOffer(lender, new OfferTerms("Quick cash",
                "Short loans for urgent needs, repaid within 3 months.",
                money(1_000), money(20_000), money(100_000), money(10), 1, 3)));
        LoanOffer businessBoost = offers.save(new LoanOffer(lender, new OfferTerms("Business boost",
                "Working capital for small businesses.",
                money(10_000), money(50_000), money(200_000), money(15), 3, 12)));

        // ---- the borrower's three loans ----
        // 1. Repaid in full (COMPLETED).
        Loan completed = loan(quickCash, borrower, lender, 5_000, 1, "School fees",
                today.minusMonths(4), "SH81KD2P0A");
        repay(completed, 3_000, today.minusMonths(4).plusDays(14), PaymentReceipt.mpesa("SH95TX1Y2D"));
        repay(completed, 2_500, today.minusMonths(4).plusDays(27), PaymentReceipt.mpesa("SH28UV6W4E"));

        // 2. Six-month business loan, paying monthly (ACTIVE).
        Loan active = loan(businessBoost, borrower, lender, 30_000, 6, "Stock for my shop",
                today.minusMonths(2), "SJ20LM4Q7B");
        repay(active, 5_750, today.minusMonths(1), PaymentReceipt.mpesa("SL05AB9C1F"));
        repay(active, 5_750, today.minusDays(3),
                new PaymentReceipt(PaymentMethod.BANK_TRANSFER, "FT26338ABC12"));

        // 3. Due three weeks ago and only partly repaid (OVERDUE).
        Loan overdue = loan(quickCash, borrower, lender, 8_000, 2, "Medical bill",
                today.minusMonths(2).minusDays(21), "SK11NP8R3C");
        repay(overdue, 2_000, today.minusMonths(1).minusDays(21), PaymentReceipt.mpesa("SM05DE3G7H"));

        for (Loan l : List.of(completed, active, overdue)) {
            l.checkDueDate(today, loanProps.defaultAfterDays());   // same rule as the nightly job
        }

        // ---- a request still waiting for the lender ----
        LoanApplication waiting = applications.save(new LoanApplication(businessBoost, borrower, money(15_000), 6,
                "Second fridge for the shop", today.minusDays(1)));

        entityManager.flush();
        backdate("users", admin.getId(), today.minusMonths(5));
        backdate("users", lender.getId(), today.minusMonths(5));
        backdate("users", borrower.getId(), today.minusMonths(5));
        backdate("loan_offers", quickCash.getId(), today.minusMonths(5));
        backdate("loan_offers", businessBoost.getId(), today.minusMonths(5));
        backdate("loan_applications", waiting.getId(), today.minusDays(1));
        log.info("Demo data seeded: {}, {}, {} with 2 offers, 3 loans and 1 waiting request", ADMIN, LENDER, BORROWER);
    }

    private User account(String first, String last, String id, AccountType type, String phone, String email) {
        User user = new User(first, last, new NationalId(id), type, new PhoneNumber(phone), new Email(email),
                passwordEncoder.encode(password));
        user.markEmailVerified();
        user.markKycVerified();
        return user;
    }

    /** Apply, review and approve, exactly as the borrower and lender would in the app. */
    private Loan loan(LoanOffer offer, User borrower, User lender, int amount, int months, String purpose,
                      LocalDate start, String disbursementReceipt) {
        LoanApplication application = applications.save(new LoanApplication(offer, borrower, money(amount), months,
                purpose, start.minusDays(2)));
        application.startReview(lender);
        Loan loan = loans.save(application.approve(lender, start, PaymentReceipt.mpesa(disbursementReceipt)));
        entityManager.flush();
        backdate("loan_applications", application.getId(), start.minusDays(2));
        backdate("loans", loan.getId(), start);
        return loan;
    }

    private void repay(Loan loan, int amount, LocalDate paidOn, PaymentReceipt receipt) {
        Repayment repayment = new Repayment(loan, money(amount), paidOn, receipt);
        loan.recordRepayment(repayment);
        repayments.save(repayment);
    }

    /** Auditing stamps created_at with "now"; move it to the day it would really have happened. */
    private void backdate(String table, UUID id, LocalDate day) {
        jdbc.update("UPDATE " + table + " SET created_at = ? WHERE id = ?",
                Timestamp.from(day.atTime(10, 0).atZone(loanProps.zone()).toInstant()), id);
    }

    private static BigDecimal money(int amount) {
        return BigDecimal.valueOf(amount);
    }
}
