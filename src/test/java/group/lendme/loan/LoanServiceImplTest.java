package group.lendme.loan;

import group.lendme.payment.PaymentMethod;
import group.lendme.payment.PaymentReceiptService;
import group.lendme.common.exception.BusinessRuleException;
import group.lendme.common.exception.ForbiddenException;
import group.lendme.common.exception.ResourceNotFoundException;
import group.lendme.loan.dto.LoanResponse;
import group.lendme.loan.dto.RepaymentRequest;
import group.lendme.repayment.Repayment;
import group.lendme.repayment.RepaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** LoanServiceImpl with real loans; the repositories and the event publisher are mocks. */
class LoanServiceImplTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 1);

    private final LoanRepository loans = mock(LoanRepository.class);
    private final RepaymentRepository repayments = mock(RepaymentRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final PaymentReceiptService paymentReceipts = mock(PaymentReceiptService.class);
    private final LoanService loanService = new LoanServiceImpl(loans, repayments, events,
            new LoanProperties(30, "0 5 0 * * *", ZoneId.of("Africa/Nairobi")), paymentReceipts);

    private Loan loan;
    private UUID borrowerId;
    private UUID lenderId;

    @BeforeEach
    void setUp() {
        loan = TestLoans.openLoan(START);
        borrowerId = loan.getBorrower().getId();
        lenderId = loan.getLender().getId();
        when(loans.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(loans.findOpenLoans()).thenReturn(List.of(loan));
    }

    @Nested
    class Repay {

        @Test
        void borrowerRepaysAndTheRepaymentIsSaved() {
            LoanResponse response = loanService.repay(loan.getId(), borrowerId, paid(new BigDecimal("400")));

            assertThat(response.balance()).isEqualByComparingTo("700");
            ArgumentCaptor<Repayment> saved = ArgumentCaptor.forClass(Repayment.class);
            verify(repayments).save(saved.capture());
            assertThat(saved.getValue().getAmount()).isEqualByComparingTo("400");

            ArgumentCaptor<RepaymentRecordedEvent> event = ArgumentCaptor.forClass(RepaymentRecordedEvent.class);
            verify(events).publishEvent(event.capture());
            assertThat(event.getValue().balanceAfter()).isEqualByComparingTo("700");
            assertThat(event.getValue().lender().email()).isEqualTo("lena@example.com");
        }

        @Test
        void fullRepaymentCompletesTheLoan() {
            LoanResponse response = loanService.repay(loan.getId(), borrowerId, paid(new BigDecimal("1100")));
            assertThat(response.status()).isEqualTo(LoanStatus.COMPLETED);
        }

        @Test
        void lenderCannotRepay() {
            assertThatThrownBy(() -> loanService.repay(loan.getId(), lenderId, paid(BigDecimal.TEN)))
                    .isInstanceOf(ForbiddenException.class);
            verify(repayments, never()).save(any());
        }

        @Test
        void defaultedLoanRefusesRepaymentAndNothingIsSaved() {
            loan.markOverdue();
            loan.markDefaulted();
            assertThatThrownBy(() -> loanService.repay(loan.getId(), borrowerId, paid(BigDecimal.TEN)))
                    .isInstanceOf(BusinessRuleException.class);
            verify(repayments, never()).save(any());
            verifyNoInteractions(events);
        }
    }

    @Test
    void strangersCannotSeeTheLoan() {
        assertThatThrownBy(() -> loanService.get(loan.getId(), UUID.randomUUID()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Nested
    class CheckDueDates {

        @Test
        void nothingChangesBeforeTheDueDate() {
            assertThat(loanService.checkDueDates(loan.getDueDate())).isZero();
            assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
            verifyNoInteractions(events);
        }

        @Test
        void marksOverdueTheDayAfterAndPublishesAnEvent() {
            assertThat(loanService.checkDueDates(loan.getDueDate().plusDays(1))).isEqualTo(1);

            assertThat(loan.getStatus()).isEqualTo(LoanStatus.OVERDUE);
            ArgumentCaptor<LoanStatusChangedEvent> event = ArgumentCaptor.forClass(LoanStatusChangedEvent.class);
            verify(events).publishEvent(event.capture());
            assertThat(event.getValue().newStatus()).isEqualTo(LoanStatus.OVERDUE);
            assertThat(event.getValue().borrower().email()).isEqualTo("ben@example.com");
            assertThat(event.getValue().lender().email()).isEqualTo("lena@example.com");
        }

        @Test
        void runningTwiceOnTheSameDayChangesNothingTheSecondTime() {
            LocalDate dayAfterDue = loan.getDueDate().plusDays(1);
            loanService.checkDueDates(dayAfterDue);

            assertThat(loanService.checkDueDates(dayAfterDue)).isZero();
            verify(events, times(1)).publishEvent(any(LoanStatusChangedEvent.class));
        }

        @Test
        void defaultsAfterThirtyDaysOverdue() {
            loanService.checkDueDates(loan.getDueDate().plusDays(1));
            loanService.checkDueDates(loan.getDueDate().plusDays(31));

            assertThat(loan.getStatus()).isEqualTo(LoanStatus.DEFAULTED);
            verify(events, times(2)).publishEvent(any(LoanStatusChangedEvent.class));
        }
    }

    /** Paid by M-Pesa with a valid receipt. */
    private static RepaymentRequest paid(BigDecimal amount) {
        return new RepaymentRequest(amount, PaymentMethod.MPESA, "slk4h7x2pq");
    }
}
